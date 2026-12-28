package com.university.room.reservation.ai.knowledge;

import com.university.room.reservation.ai.dto.AiTokenUsage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class KnowledgeService {

    private final KnowledgeDocuments documents;
    private final KnowledgeIndex index;
    private final EmbeddingModel embeddingModel;
    private final int topK;

    KnowledgeService(KnowledgeDocuments documents, KnowledgeIndex index, EmbeddingModel embeddingModel,
                     @Value("${app.knowledge.top-k}") int topK) {
        this.documents = documents;
        this.index = index;
        this.embeddingModel = embeddingModel;
        this.topK = topK;
    }

    public int importGuides() {
        List<KnowledgeChunk> chunks = documents.load();
        List<float[]> embeddings;
        try {
            embeddings = embeddingModel.embed(chunks.stream().map(KnowledgeChunk::textWithHeading).toList());
        } catch (RuntimeException exception) {
            throw embeddingsUnavailable(exception);
        }
        try {
            index.replaceAll(chunks, embeddings);
        } catch (DataAccessException exception) {
            throw indexUnavailable(exception);
        }
        return chunks.size();
    }

    public List<KnowledgeMatch> search(String question) {
        return search(question, null, topK).matches();
    }

    private SearchResult search(String question, String conversationId, int limit) {
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A question is required for knowledge search");
        }

        EmbeddingResponse response;
        try {
            response = embeddingModel.embedForResponse(List.of(question));
        } catch (RuntimeException exception) {
            throw embeddingsUnavailable(exception);
        }
        var usage = AiTokenUsage.from(response.getMetadata().getUsage());
        if (usage != null) {
            log.info("AI tokens operation=search-embedding conversationId={} inputTokens={} totalTokens={}",
                    conversationId, usage.inputTokens(), usage.totalTokens());
        }
        float[] embedding = response.getResult().getOutput();
        List<KnowledgeMatch> matches;
        try {
            matches = index.search(embedding, limit);
        } catch (DataAccessException exception) {
            throw indexUnavailable(exception);
        }
        log.info("Retrieved knowledge sections: {}", matches.stream()
                .map(match -> match.chunk().sourceLabel()).toList());
        return new SearchResult(matches, usage);
    }

    public KnowledgeContext context(KnowledgeMode mode, String question, String conversationId) {
        return context(mode, question, conversationId, topK);
    }

    public KnowledgeContext evaluationContext(KnowledgeMode mode, String question, String conversationId) {
        return context(mode, question, conversationId, Math.max(20, topK));
    }

    private KnowledgeContext context(KnowledgeMode mode, String question, String conversationId, int limit) {
        SearchResult searchResult = mode == KnowledgeMode.RAG ? search(question, conversationId, limit) : null;
        List<KnowledgeChunk> chunks = switch (mode) {
            case NONE -> List.of();
            case FULL_CONTEXT -> documents.load();
            case RAG -> searchResult.matches().stream().limit(topK).map(KnowledgeMatch::chunk).toList();
        };
        if (mode == KnowledgeMode.RAG && chunks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Import the knowledge guides before using RAG");
        }
        String text = chunks.stream()
                .map(chunk -> "Source: " + chunk.sourceLabel() + "\n" + chunk.content())
                .collect(Collectors.joining("\n\n"));
        List<String> sources = chunks.stream().map(KnowledgeChunk::sourceLabel).toList();
        return new KnowledgeContext(text, sources, searchResult == null ? null : searchResult.usage(),
                searchResult == null ? List.of() : searchResult.matches());
    }

    public record KnowledgeContext(String text, List<String> sources, AiTokenUsage embeddingUsage,
                                   List<KnowledgeMatch> rankedMatches) {
    }

    private record SearchResult(List<KnowledgeMatch> matches, AiTokenUsage usage) {
    }

    private ResponseStatusException embeddingsUnavailable(RuntimeException exception) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Knowledge embeddings are unavailable",
                exception);
    }

    private ResponseStatusException indexUnavailable(DataAccessException exception) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Knowledge database is unavailable",
                exception);
    }
}

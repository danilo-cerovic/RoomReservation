package com.university.room.reservation.ai.knowledge;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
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
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A question is required for knowledge search");
        }

        float[] embedding;
        try {
            embedding = embeddingModel.embed(question);
        } catch (RuntimeException exception) {
            throw embeddingsUnavailable(exception);
        }
        List<KnowledgeMatch> matches;
        try {
            matches = index.search(embedding, topK);
        } catch (DataAccessException exception) {
            throw indexUnavailable(exception);
        }
        log.info("Retrieved knowledge sections: {}", matches.stream()
                .map(match -> match.chunk().sourceLabel()).toList());
        return matches;
    }

    public String context(KnowledgeMode mode, String question) {
        List<KnowledgeChunk> chunks = switch (mode) {
            case NONE -> List.of();
            case FULL_CONTEXT -> documents.load();
            case RAG -> search(question).stream().map(KnowledgeMatch::chunk).toList();
        };
        if (mode == KnowledgeMode.RAG && chunks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Import the knowledge guides before using RAG");
        }
        return chunks.stream()
                .map(chunk -> "Source: " + chunk.sourceLabel() + "\n" + chunk.content())
                .collect(Collectors.joining("\n\n"));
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

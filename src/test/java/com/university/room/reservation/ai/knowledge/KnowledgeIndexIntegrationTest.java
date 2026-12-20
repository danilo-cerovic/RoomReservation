package com.university.room.reservation.ai.knowledge;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.dao.DataAccessException;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KnowledgeIndexIntegrationTest {

    @Test
    void importsGuidesAndRetrievesClosestSectionWithoutCallingOpenAi() {
        try (GenericContainer<?> postgres = new GenericContainer<>("pgvector/pgvector:0.8.2-pg16")
                .withEnv("POSTGRES_DB", "room_knowledge")
                .withEnv("POSTGRES_USER", "knowledge")
                .withEnv("POSTGRES_PASSWORD", "knowledge")
                .withCopyFileToContainer(MountableFile.forHostPath("docker/knowledge-init.sql"),
                        "/docker-entrypoint-initdb.d/01-knowledge.sql")
                .withExposedPorts(5432)
                .waitingFor(Wait.forLogMessage(".*database system is ready to accept connections.*\\n", 2))) {
            postgres.start();
            String url = "jdbc:postgresql://%s:%s/room_knowledge"
                    .formatted(postgres.getHost(), postgres.getMappedPort(5432));
            KnowledgeIndex index = new KnowledgeIndex(url, "knowledge", "knowledge");
            EmbeddingModel embeddings = mock(EmbeddingModel.class);
            String question = "Da li je rezervacija odobrena posle potvrde?";
            when(embeddings.embedForResponse(List.of(question)))
                    .thenReturn(new EmbeddingResponse(List.of(new Embedding(vector(0), 0))));
            when(embeddings.embed(anyList())).thenAnswer(invocation -> {
                List<String> sections = invocation.getArgument(0);
                return sections.stream()
                        .map(section -> vector(section.startsWith("Potvrda i odobrenje\n") ? 0 : 1))
                        .toList();
            });

            KnowledgeDocuments documents = new KnowledgeDocuments(".");
            KnowledgeService service = new KnowledgeService(documents, index, embeddings, 1);
            KnowledgeChunk obsolete = new KnowledgeChunk("old.md", 1, "Stari odeljak", "Stari tekst");
            index.replaceAll(List.of(obsolete), List.of(vector(0)));

            assertThat(service.importGuides()).isEqualTo(documents.load().size());
            assertThat(service.search(question)).singleElement().satisfies(match -> {
                assertThat(match.chunk().sourceFile()).isEqualTo("kako-koristiti-ai-chat.md");
                assertThat(match.chunk().heading()).isEqualTo("Potvrda i odobrenje");
                assertThat(match.chunk().content()).contains("PENDING", "APPROVED");
                assertThat(match.similarity()).isEqualTo(1.0);
            });

            assertThatThrownBy(() -> index.replaceAll(List.of(obsolete), List.of(new float[]{1})))
                    .isInstanceOf(DataAccessException.class);
            assertThat(service.context(KnowledgeMode.RAG, question, "rag-test").text()).contains("Potvrda i odobrenje");
            assertThat(service.context(KnowledgeMode.FULL_CONTEXT, question, "full-context-test").text())
                    .contains("Potvrda i odobrenje", "Kada prethodne rezervacije utiču na izbor");
            assertThat(service.context(KnowledgeMode.NONE, question, "no-context-test").text()).isEmpty();
        }
    }

    private float[] vector(int nonZeroIndex) {
        float[] vector = new float[1536];
        vector[nonZeroIndex] = 1;
        return vector;
    }
}

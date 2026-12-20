package com.university.room.reservation.ai.knowledge;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Repository
class KnowledgeIndex {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    KnowledgeIndex(@Value("${app.knowledge.jdbc-url}") String url,
                   @Value("${app.knowledge.username}") String username,
                   @Value("${app.knowledge.password}") String password) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, username, password);
        jdbc = new JdbcTemplate(dataSource);
        transaction = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    void replaceAll(List<KnowledgeChunk> chunks, List<float[]> embeddings) {
        if (chunks.size() != embeddings.size()) {
            throw new IllegalArgumentException("Each chunk must have one embedding");
        }

        List<Object[]> rows = new ArrayList<>();
        for (int index = 0; index < chunks.size(); index++) {
            KnowledgeChunk chunk = chunks.get(index);
            rows.add(new Object[]{chunk.sourceFile(), chunk.sectionNumber(), chunk.heading(), chunk.content(),
                    Arrays.toString(embeddings.get(index))});
        }

        transaction.executeWithoutResult(status -> {
            jdbc.execute("LOCK TABLE knowledge_chunk IN SHARE ROW EXCLUSIVE MODE");
            jdbc.update("DELETE FROM knowledge_chunk");
            jdbc.batchUpdate("""
                    INSERT INTO knowledge_chunk (source_file, section_number, heading, content, embedding)
                    VALUES (?, ?, ?, ?, CAST(? AS vector))
                    """, rows);
        });
    }

    List<KnowledgeMatch> search(float[] embedding, int limit) {
        return jdbc.query("""
                SELECT source_file, section_number, heading, content,
                       1 - (embedding <=> CAST(? AS vector)) AS similarity
                FROM knowledge_chunk
                ORDER BY similarity DESC, source_file, section_number
                LIMIT ?
                """, (result, row) -> new KnowledgeMatch(
                new KnowledgeChunk(result.getString("source_file"), result.getInt("section_number"),
                        result.getString("heading"), result.getString("content")),
                result.getDouble("similarity")
        ), Arrays.toString(embedding), limit);
    }
}

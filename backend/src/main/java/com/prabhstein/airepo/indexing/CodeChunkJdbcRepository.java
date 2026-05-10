package com.prabhstein.airepo.indexing;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prabhstein.airepo.search.SearchResult;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class CodeChunkJdbcRepository {
    private final JdbcClient jdbc;
    private final ObjectMapper objectMapper;

    public CodeChunkJdbcRepository(JdbcClient jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public void deleteByRepositoryId(UUID repositoryId) {
        jdbc.sql("DELETE FROM code_chunks WHERE repository_id = :repositoryId")
                .param("repositoryId", repositoryId)
                .update();
    }

    public void save(CodeChunk chunk, double[] embedding) {
        jdbc.sql("""
                        INSERT INTO code_chunks(id, repository_id, file_path, language, start_line, end_line,
                                                content, content_hash, metadata, embedding)
                        VALUES (:id, :repositoryId, :filePath, :language, :startLine, :endLine,
                                :content, :contentHash, CAST(:metadata AS jsonb), CAST(:embedding AS vector))
                        ON CONFLICT (repository_id, file_path, content_hash) DO NOTHING
                        """)
                .param("id", chunk.id())
                .param("repositoryId", chunk.repositoryId())
                .param("filePath", chunk.filePath())
                .param("language", chunk.language())
                .param("startLine", chunk.startLine())
                .param("endLine", chunk.endLine())
                .param("content", chunk.content())
                .param("contentHash", chunk.contentHash())
                .param("metadata", toJson(chunk.metadata()))
                .param("embedding", vectorLiteral(embedding))
                .update();
    }

    public long countByRepositoryId(UUID repositoryId) {
        return jdbc.sql("SELECT count(*) FROM code_chunks WHERE repository_id = :repositoryId")
                .param("repositoryId", repositoryId)
                .query(Long.class)
                .single();
    }

    public List<SearchResult> search(UUID repositoryId, double[] queryEmbedding, int topK) {
        return jdbc.sql("""
                        SELECT id, file_path, language, start_line, end_line, content,
                               1 - (embedding <=> CAST(:embedding AS vector)) AS score
                        FROM code_chunks
                        WHERE repository_id = :repositoryId AND embedding IS NOT NULL
                        ORDER BY embedding <=> CAST(:embedding AS vector)
                        LIMIT :topK
                        """)
                .param("repositoryId", repositoryId)
                .param("embedding", vectorLiteral(queryEmbedding))
                .param("topK", topK)
                .query(this::mapSearchResult)
                .list();
    }

    private SearchResult mapSearchResult(ResultSet rs, int rowNum) throws SQLException {
        return new SearchResult(
                rs.getObject("id", UUID.class),
                rs.getString("file_path"),
                rs.getString("language"),
                rs.getInt("start_line"),
                rs.getInt("end_line"),
                rs.getString("content"),
                rs.getDouble("score"));
    }

    private String toJson(Map<String, Object> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Invalid chunk metadata", ex);
        }
    }

    private String vectorLiteral(double[] vector) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(vector[i]);
        }
        return builder.append(']').toString();
    }
}

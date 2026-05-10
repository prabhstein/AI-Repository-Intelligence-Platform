package com.prabhstein.airepo.repo;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class RepositoryJdbcRepository {
    private final JdbcClient jdbc;

    public RepositoryJdbcRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public RepositoryRecord insert(UUID id, String name, String remoteUrl, String localPath) {
        return jdbc.sql("""
                        INSERT INTO repositories(id, name, remote_url, local_path, status)
                        VALUES (:id, :name, :remoteUrl, :localPath, :status)
                        RETURNING *
                        """)
                .param("id", id)
                .param("name", name)
                .param("remoteUrl", remoteUrl)
                .param("localPath", localPath)
                .param("status", RepositoryStatus.CREATED.name())
                .query(this::map)
                .single();
    }

    public List<RepositoryRecord> findAll() {
        return jdbc.sql("SELECT * FROM repositories ORDER BY created_at DESC")
                .query(this::map)
                .list();
    }

    public Optional<RepositoryRecord> findById(UUID id) {
        return jdbc.sql("SELECT * FROM repositories WHERE id = :id")
                .param("id", id)
                .query(this::map)
                .optional();
    }

    public void markStatus(UUID id, RepositoryStatus status, String error) {
        jdbc.sql("""
                        UPDATE repositories
                        SET status = :status, indexing_error = :error, updated_at = now()
                        WHERE id = :id
                        """)
                .param("id", id)
                .param("status", status.name())
                .param("error", error)
                .update();
    }

    public void markIndexingStarted(UUID id) {
        jdbc.sql("""
                        UPDATE repositories
                        SET status = :status, indexing_started_at = now(), indexing_finished_at = NULL,
                            indexing_error = NULL, updated_at = now()
                        WHERE id = :id
                        """)
                .param("id", id)
                .param("status", RepositoryStatus.INDEXING.name())
                .update();
    }

    public void markIndexed(UUID id, long bytes, long chunks) {
        jdbc.sql("""
                        UPDATE repositories
                        SET status = :status, last_indexed_at = now(), indexing_finished_at = now(),
                            repository_bytes = :bytes, chunk_count = :chunks, updated_at = now()
                        WHERE id = :id
                        """)
                .param("id", id)
                .param("status", RepositoryStatus.INDEXED.name())
                .param("bytes", bytes)
                .param("chunks", chunks)
                .update();
    }

    private RepositoryRecord map(ResultSet rs, int rowNum) throws SQLException {
        return new RepositoryRecord(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                rs.getString("remote_url"),
                rs.getString("default_branch"),
                rs.getString("local_path"),
                RepositoryStatus.valueOf(rs.getString("status")),
                instant(rs, "last_indexed_at"),
                instant(rs, "indexing_started_at"),
                instant(rs, "indexing_finished_at"),
                rs.getString("indexing_error"),
                rs.getLong("repository_bytes"),
                rs.getLong("chunk_count"),
                instant(rs, "created_at"),
                instant(rs, "updated_at"));
    }

    private Instant instant(ResultSet rs, String column) throws SQLException {
        var timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}

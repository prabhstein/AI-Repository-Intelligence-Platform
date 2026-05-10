package com.prabhstein.airepo.indexing;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ArchitectureAnalyzer {
    private static final Pattern CLASS_NAME = Pattern.compile("\\b(class|interface|record)\\s+(\\w+)");
    private static final Pattern REQUEST_MAPPING = Pattern.compile("@(GetMapping|PostMapping|PutMapping|DeleteMapping|PatchMapping|RequestMapping)(\\(([^)]*)\\))?");
    private static final Pattern CONSTRUCTOR_DEP = Pattern.compile("(\\w+Service|\\w+Repository|\\w+Client)\\s+\\w+");

    private final JdbcClient jdbc;
    private final ObjectMapper objectMapper;

    public ArchitectureAnalyzer(JdbcClient jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public void inspect(UUID repositoryId, SourceFile file, String content) {
        if (!"java".equals(file.language())) {
            return;
        }
        String componentType = componentType(content);
        if (componentType == null) {
            return;
        }
        String className = className(content);
        Map<String, Object> metadata = switch (componentType) {
            case "controller" -> Map.of("endpoints", endpoints(content));
            case "service" -> Map.of("dependencies", dependencies(content));
            default -> Map.of();
        };
        save(new ArchitectureComponent(UUID.randomUUID(), repositoryId, file.relativePath(), componentType, className, metadata));
    }

    public List<ArchitectureComponent> findByRepository(UUID repositoryId) {
        return jdbc.sql("SELECT * FROM architecture_components WHERE repository_id = :repositoryId ORDER BY component_type, name")
                .param("repositoryId", repositoryId)
                .query(this::map)
                .list();
    }

    public void deleteByRepository(UUID repositoryId) {
        jdbc.sql("DELETE FROM architecture_components WHERE repository_id = :repositoryId")
                .param("repositoryId", repositoryId)
                .update();
    }

    private void save(ArchitectureComponent component) {
        jdbc.sql("""
                        INSERT INTO architecture_components(id, repository_id, file_path, component_type, name, metadata)
                        VALUES (:id, :repositoryId, :filePath, :componentType, :name, CAST(:metadata AS jsonb))
                        """)
                .param("id", component.id())
                .param("repositoryId", component.repositoryId())
                .param("filePath", component.filePath())
                .param("componentType", component.componentType())
                .param("name", component.name())
                .param("metadata", toJson(component.metadata()))
                .update();
    }

    private ArchitectureComponent map(ResultSet rs, int rowNum) throws SQLException {
        return new ArchitectureComponent(
                rs.getObject("id", UUID.class),
                rs.getObject("repository_id", UUID.class),
                rs.getString("file_path"),
                rs.getString("component_type"),
                rs.getString("name"),
                fromJson(rs.getString("metadata")));
    }

    private String componentType(String content) {
        if (content.contains("@RestController") || content.contains("@Controller")) {
            return "controller";
        }
        if (content.contains("@Service")) {
            return "service";
        }
        if (content.contains("@Repository")) {
            return "repository";
        }
        return null;
    }

    private String className(String content) {
        Matcher matcher = CLASS_NAME.matcher(content);
        return matcher.find() ? matcher.group(2) : "Unknown";
    }

    private List<Map<String, String>> endpoints(String content) {
        List<Map<String, String>> endpoints = new ArrayList<>();
        Matcher matcher = REQUEST_MAPPING.matcher(content);
        while (matcher.find()) {
            String annotation = matcher.group(1);
            String path = matcher.group(3) == null ? "" : matcher.group(3).replace("\"", "");
            endpoints.add(Map.of("method", httpMethod(annotation), "mapping", path));
        }
        return endpoints;
    }

    private String httpMethod(String annotation) {
        return switch (annotation) {
            case "GetMapping" -> "GET";
            case "PostMapping" -> "POST";
            case "PutMapping" -> "PUT";
            case "DeleteMapping" -> "DELETE";
            case "PatchMapping" -> "PATCH";
            default -> "ANY";
        };
    }

    private List<String> dependencies(String content) {
        Matcher matcher = CONSTRUCTOR_DEP.matcher(content);
        List<String> dependencies = new ArrayList<>();
        while (matcher.find()) {
            dependencies.add(matcher.group(1));
        }
        return dependencies.stream().distinct().toList();
    }

    private String toJson(Map<String, Object> metadata) {
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Invalid architecture metadata", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fromJson(String json) {
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (JsonProcessingException ex) {
            return Map.of();
        }
    }
}

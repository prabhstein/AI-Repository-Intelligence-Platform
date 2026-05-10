package com.prabhstein.airepo.qa;

import com.prabhstein.airepo.embedding.EmbeddingClient;
import com.prabhstein.airepo.qa.dto.QuestionResponse;
import com.prabhstein.airepo.search.SearchResult;
import com.prabhstein.airepo.search.SearchService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class QuestionAnsweringService {
    private final SearchService searchService;
    private final EmbeddingClient embeddingClient;

    public QuestionAnsweringService(SearchService searchService, EmbeddingClient embeddingClient) {
        this.searchService = searchService;
        this.embeddingClient = embeddingClient;
    }

    public QuestionResponse answer(UUID repositoryId, String question) {
        List<SearchResult> citations = searchService.search(repositoryId, question, 8);
        String prompt = groundedPrompt(question, citations);
        String answer = embeddingClient.complete(prompt);
        return new QuestionResponse(answer, citations);
    }

    private String groundedPrompt(String question, List<SearchResult> citations) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("""
                Answer the repository question using only the context below.
                Requirements:
                - If the context is insufficient, say what is missing.
                - Cite every concrete claim with file path and line range.
                - Do not invent classes, endpoints, dependencies, or behavior.

                Question:
                """).append(question).append("\n\nContext:\n");
        for (int i = 0; i < citations.size(); i++) {
            SearchResult result = citations.get(i);
            prompt.append("\n[")
                    .append(i + 1)
                    .append("] ")
                    .append(result.filePath())
                    .append(":")
                    .append(result.startLine())
                    .append("-")
                    .append(result.endLine())
                    .append("\n")
                    .append(result.content())
                    .append("\n");
        }
        return prompt.toString();
    }
}

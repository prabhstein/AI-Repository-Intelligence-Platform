package com.prabhstein.airepo.qa.dto;

import com.prabhstein.airepo.search.SearchResult;

import java.util.List;

public record QuestionResponse(String answer, List<SearchResult> citations) {
}

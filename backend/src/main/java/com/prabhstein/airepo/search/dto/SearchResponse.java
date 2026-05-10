package com.prabhstein.airepo.search.dto;

import com.prabhstein.airepo.search.SearchResult;

import java.util.List;

public record SearchResponse(List<SearchResult> results) {
}

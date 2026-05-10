package com.prabhstein.airepo.search;

import com.prabhstein.airepo.search.dto.SearchRequest;
import com.prabhstein.airepo.search.dto.SearchResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SearchController {
    private final SearchService searchService;

    SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/search")
    SearchResponse search(@Valid @RequestBody SearchRequest request) {
        return new SearchResponse(searchService.search(request.repositoryId(), request.query(), request.effectiveTopK()));
    }
}

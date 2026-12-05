package com.nexus.search.controller;

import com.nexus.common.response.ApiResponse;
import com.nexus.search.dto.SemanticSearchDto;
import com.nexus.search.service.SemanticSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
@Tag(name = "Semantic Search", description = "Vector similarity search over indexed document chunks")
public class SemanticSearchController {

    private final SemanticSearchService semanticSearchService;

    public SemanticSearchController(SemanticSearchService semanticSearchService) {
        this.semanticSearchService = semanticSearchService;
    }

    @PostMapping("/semantic")
    @Operation(summary = "Run semantic similarity search across authorized knowledge bases")
    public ResponseEntity<ApiResponse<List<SemanticSearchDto.ResultItem>>> semanticSearch(
            @Valid @RequestBody SemanticSearchDto.Request request
    ) {
        List<SemanticSearchDto.ResultItem> results = semanticSearchService.search(request);
        return ResponseEntity.ok(ApiResponse.ok(results));
    }
}

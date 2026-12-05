package com.nexus.knowledgebase.controller;

import com.nexus.common.response.ApiResponse;
import com.nexus.knowledgebase.dto.KnowledgeBaseDto;
import com.nexus.knowledgebase.service.KnowledgeBaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/knowledge-bases")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Knowledge Bases", description = "Knowledge base management endpoints")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @GetMapping
    @Operation(summary = "List knowledge bases")
    public ResponseEntity<ApiResponse<List<KnowledgeBaseDto.Response>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(knowledgeBaseService.list()));
    }

    @PostMapping
    @Operation(summary = "Create a knowledge base")
    public ResponseEntity<ApiResponse<KnowledgeBaseDto.Response>> create(
            @Valid @RequestBody KnowledgeBaseDto.CreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(knowledgeBaseService.create(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get knowledge base by ID")
    public ResponseEntity<ApiResponse<KnowledgeBaseDto.Response>> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(knowledgeBaseService.getById(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a knowledge base")
    public ResponseEntity<ApiResponse<KnowledgeBaseDto.Response>> update(
            @PathVariable UUID id,
            @Valid @RequestBody KnowledgeBaseDto.UpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(knowledgeBaseService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Archive a knowledge base")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        knowledgeBaseService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

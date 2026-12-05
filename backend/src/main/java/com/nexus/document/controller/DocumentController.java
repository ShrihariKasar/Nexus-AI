package com.nexus.document.controller;

import com.nexus.common.response.ApiResponse;
import com.nexus.common.response.PagedResponse;
import com.nexus.document.dto.DocumentDto;
import com.nexus.document.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.InputStreamResource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Documents", description = "Document upload, ingestion status, download, and management endpoints")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and queue a document for ingestion", description = "Validates file format, stores binary in MinIO, persists metadata, and queues async processing.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "202", description = "Document accepted for processing"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid file or unsupported type"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authentication required"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied to knowledge base"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Duplicate document checksum in knowledge base")
    })
    public ResponseEntity<ApiResponse<DocumentDto.Response>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("knowledgeBaseId") UUID knowledgeBaseId
    ) {
        DocumentDto.Response response = documentService.upload(file, knowledgeBaseId);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(response));
    }

    @GetMapping
    @Operation(summary = "List documents", description = "Returns paginated documents accessible to the authenticated user.")
    public ResponseEntity<ApiResponse<PagedResponse<DocumentDto.Response>>> list(
            @RequestParam(required = false) UUID knowledgeBaseId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(documentService.list(knowledgeBaseId, status, search, pageable)));
    }

    @GetMapping("/{documentId}")
    @Operation(summary = "Get document metadata")
    public ResponseEntity<ApiResponse<DocumentDto.Response>> getById(@PathVariable UUID documentId) {
        return ResponseEntity.ok(ApiResponse.ok(documentService.getById(documentId)));
    }

    @GetMapping("/{documentId}/status")
    @Operation(summary = "Get document processing status")
    public ResponseEntity<ApiResponse<DocumentDto.StatusResponse>> getStatus(@PathVariable UUID documentId) {
        return ResponseEntity.ok(ApiResponse.ok(documentService.getStatus(documentId)));
    }

    @PostMapping("/{documentId}/retry")
    @Operation(summary = "Retry failed document processing")
    public ResponseEntity<ApiResponse<DocumentDto.Response>> retry(@PathVariable UUID documentId) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok(documentService.retry(documentId)));
    }

    @GetMapping("/{documentId}/download")
    @Operation(summary = "Download original document file")
    public ResponseEntity<InputStreamResource> download(@PathVariable UUID documentId) {
        DocumentDto.DownloadPayload payload = documentService.download(documentId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(payload.filename(), StandardCharsets.UTF_8)
                        .build()
        );
        headers.setContentType(MediaType.parseMediaType(payload.contentType()));
        headers.setContentLength(payload.fileSize());

        return ResponseEntity.ok()
                .headers(headers)
                .body(new InputStreamResource(payload.contentStream()));
    }

    @DeleteMapping("/{documentId}")
    @Operation(summary = "Delete a document and its chunks")
    public ResponseEntity<Void> delete(@PathVariable UUID documentId) {
        documentService.delete(documentId);
        return ResponseEntity.noContent().build();
    }
}

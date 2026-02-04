package com.itqgroup.documentservice.controller;

import com.itqgroup.documentservice.dto.*;
import com.itqgroup.documentservice.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping
    public ResponseEntity<DocumentResponse> createDocument(@RequestBody CreateDocumentRequest request) {
        return ResponseEntity.ok(documentService.createDocument(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentResponse> getDocument(@PathVariable Long id) {
        return ResponseEntity.ok(documentService.getDocument(id));
    }

    @PostMapping("/batch")
    public ResponseEntity<List<DocumentResponse>> getDocumentsBatch(@RequestBody List<Long> ids) {
        return ResponseEntity.ok(documentService.getDocumentsBatch(ids));
    }

    @PostMapping("/submit")
    public ResponseEntity<List<BatchResponse>> submitDocuments(
            @RequestBody SubmitRequest request) {
        return ResponseEntity.ok(documentService.submitDocuments(
                request.getDocumentIds(),
                request.getInitiator()
        ));
    }

    @PostMapping("/approve")
    public ResponseEntity<List<BatchResponse>> approveDocuments(
            @RequestBody ApproveRequest request) {
        return ResponseEntity.ok(documentService.approveDocuments(
                request.getDocumentIds(),
                request.getInitiator()
        ));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<DocumentResponse>> searchDocuments(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(documentService.searchDocuments(
                status, author, fromDate, toDate, page, size
        ));
    }

    @PostMapping("/test-concurrent")
    public ResponseEntity<String> testConcurrentApprove(
            @RequestParam Long documentId,
            @RequestParam(defaultValue = "5") int threads,
            @RequestParam(defaultValue = "3") int attempts) {

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();
        AtomicInteger errorCount = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                for (int j = 0; j < attempts; j++) {
                    try {
                        List<BatchResponse> results = documentService.approveDocuments(
                                List.of(documentId),
                                "TEST-" + Thread.currentThread().getId()
                        );

                        BatchResponse result = results.get(0);
                        if ("SUCCESS".equals(result.getStatus())) {
                            successCount.incrementAndGet();
                        } else if ("CONFLICT".equals(result.getStatus())) {
                            conflictCount.incrementAndGet();
                        } else {
                            errorCount.incrementAndGet();
                        }
                    } catch (Exception e) {
                        errorCount.incrementAndGet();
                    }
                }
            });
        }

        executor.shutdown();
        try {
            executor.awaitTermination(1, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        String result = String.format(
                "Concurrent test completed. Success: %d, Conflict: %d, Error: %d",
                successCount.get(), conflictCount.get(), errorCount.get()
        );

        return ResponseEntity.ok(result);
    }
}
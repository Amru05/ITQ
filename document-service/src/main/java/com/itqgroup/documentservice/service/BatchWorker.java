package com.itqgroup.documentservice.service;

import com.itqgroup.documentservice.model.Document;
import com.itqgroup.documentservice.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class BatchWorker {

    private final DocumentService documentService;
    private final DocumentRepository documentRepository;

    @Value("${app.batch.size:100}")
    private int batchSize;

    @Transactional
    public void processDraftDocuments() {
        Pageable pageable = PageRequest.of(0, batchSize);
        List<Document> draftDocuments = documentRepository.findDraftDocuments(pageable);

        if (!draftDocuments.isEmpty()) {
            log.info("Processing {} draft documents", draftDocuments.size());

            List<Long> ids = draftDocuments.stream()
                    .map(Document::getId)
                    .toList();

            documentService.submitDocuments(ids, "SYSTEM");
            log.info("Submitted {} documents to SUBMITTED status", draftDocuments.size());
        }
    }

    @Transactional
    public void processSubmittedDocuments() {
        Pageable pageable = PageRequest.of(0, batchSize);
        List<Document> submittedDocuments = documentRepository.findSubmittedDocuments(pageable);

        if (!submittedDocuments.isEmpty()) {
            log.info("Processing {} submitted documents", submittedDocuments.size());

            List<Long> ids = submittedDocuments.stream()
                    .map(Document::getId)
                    .toList();

            documentService.approveDocuments(ids, "SYSTEM");
            log.info("Approved {} documents to APPROVED status", submittedDocuments.size());
        }
    }
}
package com.itqgroup.documentservice.service;

import com.itqgroup.documentservice.dto.*;
import com.itqgroup.documentservice.model.*;
import com.itqgroup.documentservice.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final BatchWorker batchWorker;

    @Transactional
    public DocumentResponse createDocument(CreateDocumentRequest request) {
        Document document = new Document();
        document.setDocumentNumber("DOC-" + UUID.randomUUID().toString().substring(0, 8));
        document.setTitle(request.getTitle());
        document.setAuthor(request.getAuthor());
        document.setStatus(DocumentStatus.DRAFT);

        Document savedDocument = documentRepository.save(document);

        // Добавляем запись в историю
        DocumentHistory history = new DocumentHistory();
        history.setDocument(savedDocument);
        history.setActionBy(request.getInitiator());
        history.setAction("CREATE");
        history.setFromStatus(null);
        history.setToStatus(DocumentStatus.DRAFT.name());
        savedDocument.getHistory().add(history);

        log.info("Created document: {}", savedDocument.getId());

        return mapToResponse(savedDocument);
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(Long id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
        return mapToResponse(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getDocumentsBatch(List<Long> ids) {
        return documentRepository.findAllById(ids).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<BatchResponse> submitDocuments(List<Long> ids, String initiator) {
        List<BatchResponse> results = new ArrayList<>();

        for (Long id : ids) {
            try {
                Document document = documentRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Document not found"));

                if (document.getStatus() != DocumentStatus.DRAFT) {
                    results.add(new BatchResponse(id, "CONFLICT", "Invalid status"));
                    continue;
                }

                document.setStatus(DocumentStatus.SUBMITTED);
                document.setUpdatedAt(LocalDateTime.now());

                DocumentHistory history = new DocumentHistory();
                history.setDocument(document);
                history.setActionBy(initiator);
                history.setAction("SUBMIT");
                history.setFromStatus(DocumentStatus.DRAFT.name());
                history.setToStatus(DocumentStatus.SUBMITTED.name());
                document.getHistory().add(history);

                documentRepository.save(document);
                results.add(new BatchResponse(id, "SUCCESS", null));

            } catch (Exception e) {
                results.add(new BatchResponse(id, "ERROR", e.getMessage()));
            }
        }

        return results;
    }

    @Transactional
    public List<BatchResponse> approveDocuments(List<Long> ids, String initiator) {
        List<BatchResponse> results = new ArrayList<>();

        for (Long id : ids) {
            try {
                Document document = documentRepository.findById(id)
                        .orElseThrow(() -> new RuntimeException("Document not found"));

                if (document.getStatus() != DocumentStatus.SUBMITTED) {
                    results.add(new BatchResponse(id, "CONFLICT", "Invalid status"));
                    continue;
                }

                // Создаем запись в реестре
                createRegistryEntry(document, initiator);

                document.setStatus(DocumentStatus.APPROVED);
                document.setUpdatedAt(LocalDateTime.now());

                DocumentHistory history = new DocumentHistory();
                history.setDocument(document);
                history.setActionBy(initiator);
                history.setAction("APPROVE");
                history.setFromStatus(DocumentStatus.SUBMITTED.name());
                history.setToStatus(DocumentStatus.APPROVED.name());
                document.getHistory().add(history);

                documentRepository.save(document);
                results.add(new BatchResponse(id, "SUCCESS", null));

            } catch (Exception e) {
                results.add(new BatchResponse(id, "REGISTRY_ERROR", e.getMessage()));
            }
        }

        return results;
    }

    @Transactional(readOnly = true)
    public Page<DocumentResponse> searchDocuments(String status, String author,
                                                  LocalDateTime fromDate,
                                                  LocalDateTime toDate,
                                                  int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Document> documents;

        if (status != null) {
            documents = documentRepository.findByStatus(DocumentStatus.valueOf(status), pageable);
        } else if (author != null) {
            documents = documentRepository.findByAuthor(author, pageable);
        } else if (fromDate != null && toDate != null) {
            documents = documentRepository.findByCreatedAtBetween(fromDate, toDate, pageable);
        } else {
            documents = documentRepository.findAll(pageable);
        }

        return documents.map(this::mapToResponse);
    }

    private void createRegistryEntry(Document document, String initiator) {
        // Имитируем создание записи в реестре
        // В реальном проекте здесь был бы вызов другого сервиса или БД
        log.info("Creating registry entry for document {} by {}",
                document.getId(), initiator);

        // Имитация случайной ошибки для тестирования
        if (Math.random() < 0.1) {
            throw new RuntimeException("Failed to create registry entry");
        }
    }

    private DocumentResponse mapToResponse(Document document) {
        DocumentResponse response = new DocumentResponse();
        response.setId(document.getId());
        response.setDocumentNumber(document.getDocumentNumber());
        response.setTitle(document.getTitle());
        response.setAuthor(document.getAuthor());
        response.setStatus(document.getStatus());
        response.setCreatedAt(document.getCreatedAt());
        response.setUpdatedAt(document.getUpdatedAt());

        if (document.getHistory() != null) {
            response.setHistory(document.getHistory().stream()
                    .map(h -> {
                        DocumentResponse.HistoryEntry he = new DocumentResponse.HistoryEntry();
                        he.setActionBy(h.getActionBy());
                        he.setAction(h.getAction());
                        he.setComment(h.getComment());
                        he.setActionTime(h.getActionTime());
                        he.setFromStatus(h.getFromStatus());
                        he.setToStatus(h.getToStatus());
                        return he;
                    })
                    .toList());
        }

        return response;
    }

    @Scheduled(fixedDelay = 30000) // Каждые 30 секунд
    public void processDraftDocuments() {
        batchWorker.processDraftDocuments();
    }

    @Scheduled(fixedDelay = 30000) // Каждые 30 секунд
    public void processSubmittedDocuments() {
        batchWorker.processSubmittedDocuments();
    }
}
package com.itqgroup.documentservice.repository;

import com.itqgroup.documentservice.model.Document;
import com.itqgroup.documentservice.model.DocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    Page<Document> findByStatus(DocumentStatus status, Pageable pageable);

    Page<Document> findByAuthor(String author, Pageable pageable);

    @Query("SELECT d FROM Document d WHERE d.createdAt BETWEEN :startDate AND :endDate")
    Page<Document> findByCreatedAtBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    List<Document> findByStatus(DocumentStatus status);

    @Query("SELECT d FROM Document d WHERE d.status = 'DRAFT' ORDER BY d.createdAt ASC")
    List<Document> findDraftDocuments(Pageable pageable);

    @Query("SELECT d FROM Document d WHERE d.status = 'SUBMITTED' ORDER BY d.createdAt ASC")
    List<Document> findSubmittedDocuments(Pageable pageable);
}
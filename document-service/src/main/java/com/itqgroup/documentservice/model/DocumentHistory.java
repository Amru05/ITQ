package com.itqgroup.documentservice.model;

import javax.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "document_history")
public class DocumentHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Column(nullable = false)
    private String actionBy;

    @Column(nullable = false)
    private String action;

    private String comment;

    @CreationTimestamp
    @Column(nullable = false)
    private LocalDateTime actionTime;

    private String fromStatus;
    private String toStatus;
}
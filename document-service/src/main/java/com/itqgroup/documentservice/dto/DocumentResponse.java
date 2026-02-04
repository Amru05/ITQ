package com.itqgroup.documentservice.dto;

import com.itqgroup.documentservice.model.DocumentStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DocumentResponse {
    private Long id;
    private String documentNumber;
    private String title;
    private String author;
    private DocumentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<HistoryEntry> history;

    @Data
    public static class HistoryEntry {
        private String actionBy;
        private String action;
        private String comment;
        private LocalDateTime actionTime;
        private String fromStatus;
        private String toStatus;
    }
}
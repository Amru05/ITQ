package com.itqgroup.documentservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class BatchResponse {
    private Long documentId;
    private String status;
    private String message;
}
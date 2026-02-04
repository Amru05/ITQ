package com.itqgroup.documentservice.dto;

import lombok.Data;

@Data
public class CreateDocumentRequest {
    private String title;
    private String author;
    private String initiator;
}
package com.itqgroup.documentservice.dto;

import lombok.Data;

import java.util.List;

@Data
public class ApproveRequest {
    private List<Long> documentIds;
    private String initiator;
    private String comment;
}
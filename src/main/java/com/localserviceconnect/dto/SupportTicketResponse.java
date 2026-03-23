package com.localserviceconnect.dto;

import java.time.LocalDateTime;

public record SupportTicketResponse(
        Long id,
        String reporterName,
        String reporterEmail,
        String reporterRole,
        String subject,
        String category,
        String priority,
        Long relatedRequestId,
        String message,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

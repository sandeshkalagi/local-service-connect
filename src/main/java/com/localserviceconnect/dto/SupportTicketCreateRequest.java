package com.localserviceconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportTicketCreateRequest(
        @NotBlank @Size(max = 120) String subject,
        @NotBlank @Size(max = 40) String category,
        @NotBlank @Size(max = 20) String priority,
        Long relatedRequestId,
        @NotBlank @Size(max = 2000) String message
) {
}

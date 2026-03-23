package com.localserviceconnect.dto;

import jakarta.validation.constraints.NotBlank;

public record AdminProviderReviewRequest(
        @NotBlank String decision,
        String reviewNotes
) {
}

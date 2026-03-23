package com.localserviceconnect.dto;

import java.time.LocalDateTime;

public record ProviderVerificationResponse(
        String status,
        String businessName,
        String governmentId,
        String serviceProof,
        String providerBio,
        Integer experienceYears,
        String reviewNotes,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt
) {
}

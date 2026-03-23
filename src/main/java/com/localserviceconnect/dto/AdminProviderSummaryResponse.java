package com.localserviceconnect.dto;

import java.time.LocalDateTime;

public record AdminProviderSummaryResponse(
        Long userId,
        String name,
        String email,
        String phoneNumber,
        String serviceCategoryName,
        String city,
        String state,
        String workLocation,
        Double serviceRadiusKm,
        Boolean isAvailable,
        String verificationStatus,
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

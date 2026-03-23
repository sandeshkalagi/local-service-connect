package com.localserviceconnect.dto;

public record ProviderProfileResponse(
        String workLocation,
        Double workLatitude,
        Double workLongitude,
        Double serviceRadiusKm,
        Boolean isAvailable,
        String verificationStatus,
        String verificationReviewNotes
) {
}

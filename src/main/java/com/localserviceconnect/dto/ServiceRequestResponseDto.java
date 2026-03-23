package com.localserviceconnect.dto;

import java.time.LocalDateTime;

public record ServiceRequestResponseDto(
        Long id,
        Long customerId,
        String customerName,
        Long providerId,
        String providerName,
        String categoryName,
        String description,
        String location,
        String publicLocation,
        Double latitude,
        Double longitude,
        Double distanceKm,
        String completionOtp,
        String status,
        LocalDateTime createdAt
) {
}


package com.localserviceconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProviderProfileRequest(
        @NotBlank String workLocation,
        @NotNull Double workLatitude,
        @NotNull Double workLongitude,
        @NotNull Double serviceRadiusKm,
        Boolean isAvailable
) {
}


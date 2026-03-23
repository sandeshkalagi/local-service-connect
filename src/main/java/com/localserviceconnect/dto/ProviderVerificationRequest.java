package com.localserviceconnect.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ProviderVerificationRequest(
        @NotBlank String businessName,
        @NotBlank String governmentId,
        @NotBlank String serviceProof,
        String providerBio,
        @Min(0) @Max(60) Integer experienceYears
) {
}

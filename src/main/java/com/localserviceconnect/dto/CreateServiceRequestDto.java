package com.localserviceconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateServiceRequestDto(
        @NotNull Long categoryId,
        @NotBlank String description,
        @NotBlank String location,
        @NotBlank String publicLocation,
        @NotNull Double latitude,
        @NotNull Double longitude
) {
}

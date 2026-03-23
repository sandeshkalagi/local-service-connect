package com.localserviceconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserProfileUpdateRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 20) @Pattern(regexp = "^[0-9+()\\-\\s]{7,20}$", message = "Phone number format is invalid.")
        String phoneNumber,
        @Size(max = 20) String gender,
        @Size(max = 255) String addressLine,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Size(max = 20) String postalCode,
        @Size(max = 100) String country
) {
}

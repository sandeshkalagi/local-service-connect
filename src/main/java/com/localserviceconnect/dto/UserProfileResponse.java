package com.localserviceconnect.dto;

public record UserProfileResponse(
        Long userId,
        String role,
        String name,
        String email,
        String phoneNumber,
        String gender,
        String addressLine,
        String city,
        String state,
        String postalCode,
        String country,
        String serviceCategoryName,
        String providerVerificationStatus
) {
}

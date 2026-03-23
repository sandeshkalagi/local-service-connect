package com.localserviceconnect.service;

import com.localserviceconnect.dto.ProviderProfileRequest;
import com.localserviceconnect.dto.ProviderProfileResponse;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class ProviderProfileService {

    private final UserRepository userRepository;

    public ProviderProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public ProviderProfileResponse getProfile(String userEmail) {
        User provider = loadProvider(userEmail);
        return map(provider);
    }

    public ProviderProfileResponse updateProfile(String userEmail, ProviderProfileRequest request) {
        User provider = loadProvider(userEmail);
        provider.setWorkLocation(request.workLocation());
        provider.setWorkLatitude(request.workLatitude());
        provider.setWorkLongitude(request.workLongitude());
        provider.setServiceRadiusKm(request.serviceRadiusKm());
        if (request.isAvailable() != null) {
            provider.setIsAvailable(request.isAvailable());
        }
        return map(userRepository.save(provider));
    }



    private User loadProvider(String userEmail) {
        User provider = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (provider.getRole() != Role.PROVIDER) {
            throw new IllegalArgumentException("Only providers can manage provider profile.");
        }

        return provider;
    }

    private ProviderProfileResponse map(User provider) {
        return new ProviderProfileResponse(
                provider.getWorkLocation(),
                provider.getWorkLatitude(),
                provider.getWorkLongitude(),
                provider.getServiceRadiusKm(),
                provider.getIsAvailable(),
                provider.getProviderVerificationStatus(),
                provider.getProviderVerificationReviewNotes()
        );
    }
}

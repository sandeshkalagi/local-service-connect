package com.localserviceconnect.service;

import com.localserviceconnect.dto.ProviderVerificationRequest;
import com.localserviceconnect.dto.ProviderVerificationResponse;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.UserRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class ProviderVerificationService {

    public static final String STATUS_NOT_SUBMITTED = "NOT_SUBMITTED";
    public static final String STATUS_PENDING_APPROVAL = "PENDING_APPROVAL";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";

    private final UserRepository userRepository;

    public ProviderVerificationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public ProviderVerificationResponse getMyVerification(String userEmail) {
        User provider = loadProvider(userEmail);
        ensureDefaults(provider);
        return map(provider);
    }

    public ProviderVerificationResponse submitVerification(String userEmail, ProviderVerificationRequest request) {
        User provider = loadProvider(userEmail);
        ensureDefaults(provider);

        provider.setProviderBusinessName(request.businessName().trim());
        provider.setProviderGovernmentId(request.governmentId().trim());
        provider.setProviderServiceProof(request.serviceProof().trim());
        provider.setProviderBio(trimToNull(request.providerBio()));
        provider.setProviderExperienceYears(request.experienceYears());
        provider.setProviderVerificationStatus(STATUS_PENDING_APPROVAL);
        provider.setProviderVerificationReviewNotes(null);
        provider.setProviderVerificationSubmittedAt(LocalDateTime.now());
        provider.setProviderVerificationReviewedAt(null);

        return map(userRepository.save(provider));
    }

    public boolean isApprovedProvider(User provider) {
        ensureDefaults(provider);
        return STATUS_APPROVED.equals(provider.getProviderVerificationStatus());
    }

    public String getStatus(User provider) {
        ensureDefaults(provider);
        return provider.getProviderVerificationStatus();
    }

    private User loadProvider(String userEmail) {
        User provider = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (provider.getRole() != Role.PROVIDER) {
            throw new IllegalArgumentException("Only providers can manage verification.");
        }

        return provider;
    }

    private void ensureDefaults(User provider) {
        if (provider.getProviderVerificationStatus() == null || provider.getProviderVerificationStatus().isBlank()) {
            provider.setProviderVerificationStatus(STATUS_NOT_SUBMITTED);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ProviderVerificationResponse map(User provider) {
        return new ProviderVerificationResponse(
                provider.getProviderVerificationStatus(),
                provider.getProviderBusinessName(),
                provider.getProviderGovernmentId(),
                provider.getProviderServiceProof(),
                provider.getProviderBio(),
                provider.getProviderExperienceYears(),
                provider.getProviderVerificationReviewNotes(),
                provider.getProviderVerificationSubmittedAt(),
                provider.getProviderVerificationReviewedAt()
        );
    }
}

package com.localserviceconnect.service;

import com.localserviceconnect.dto.AdminProviderReviewRequest;
import com.localserviceconnect.dto.AdminProviderSummaryResponse;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class AdminProviderService {

    private final UserRepository userRepository;

    public AdminProviderService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<AdminProviderSummaryResponse> getProviderApplications(String adminEmail) {
        loadAdmin(adminEmail);
        return userRepository.findByRoleOrderByIdAsc(Role.PROVIDER)
                .stream()
                .map(this::map)
                .toList();
    }

    public AdminProviderSummaryResponse reviewProvider(String adminEmail, Long providerId, AdminProviderReviewRequest request) {
        loadAdmin(adminEmail);
        User provider = userRepository.findById(providerId)
                .orElseThrow(() -> new IllegalArgumentException("Provider not found."));

        if (provider.getRole() != Role.PROVIDER) {
            throw new IllegalArgumentException("Selected user is not a provider.");
        }

        String decision = normalizeDecision(request.decision());
        provider.setProviderVerificationStatus(decision);

        provider.setProviderVerificationReviewNotes(trimToNull(request.reviewNotes()));
        provider.setProviderVerificationReviewedAt(LocalDateTime.now());
        if (ProviderVerificationService.STATUS_APPROVED.equals(decision)
                && provider.getProviderVerificationSubmittedAt() == null) {
            provider.setProviderVerificationSubmittedAt(LocalDateTime.now());
        }

        return map(userRepository.save(provider));
    }

    private User loadAdmin(String email) {
        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Admin not found."));

        if (admin.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Only admin can review providers.");
        }
        return admin;
    }

    private String normalizeDecision(String raw) {
        String value = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        if (!ProviderVerificationService.STATUS_APPROVED.equals(value)
                && !ProviderVerificationService.STATUS_REJECTED.equals(value)) {
            throw new IllegalArgumentException("Decision must be APPROVED or REJECTED.");
        }
        return value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private AdminProviderSummaryResponse map(User provider) {
        return new AdminProviderSummaryResponse(
                provider.getId(),
                provider.getName(),
                provider.getEmail(),
                provider.getPhoneNumber(),
                provider.getServiceCategory() != null ? provider.getServiceCategory().getName() : null,
                provider.getCity(),
                provider.getState(),
                provider.getWorkLocation(),
                provider.getServiceRadiusKm(),
                provider.getIsAvailable(),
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

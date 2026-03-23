package com.localserviceconnect.service;

import com.localserviceconnect.dto.UserProfileResponse;
import com.localserviceconnect.dto.UserProfileUpdateRequest;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.repository.UserRepository;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class UserProfileService {

    private static final Set<String> ALLOWED_GENDERS = Set.of("MALE", "FEMALE", "OTHER", "PREFER_NOT_TO_SAY");

    private final UserRepository userRepository;

    public UserProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserProfileResponse getMyProfile(String userEmail) {
        User user = loadUser(userEmail);
        return map(user);
    }

    public UserProfileResponse updateMyProfile(String userEmail, UserProfileUpdateRequest request) {
        User user = loadUser(userEmail);

        user.setName(request.name().trim());
        user.setPhoneNumber(trimToNull(request.phoneNumber()));
        user.setGender(normalizeGender(request.gender()));
        user.setAddressLine(trimToNull(request.addressLine()));
        user.setCity(trimToNull(request.city()));
        user.setState(trimToNull(request.state()));
        user.setPostalCode(trimToNull(request.postalCode()));
        user.setCountry(trimToNull(request.country()));

        return map(userRepository.save(user));
    }

    private User loadUser(String userEmail) {
        return userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
    }

    private String normalizeGender(String gender) {
        String normalized = trimToNull(gender);
        if (normalized == null) {
            return null;
        }

        String upper = normalized.toUpperCase(Locale.ROOT).replace(" ", "_");
        if (!ALLOWED_GENDERS.contains(upper)) {
            throw new IllegalArgumentException("Gender must be Male, Female, Other, or Prefer not to say.");
        }
        return upper;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private UserProfileResponse map(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getRole().name(),
                user.getName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getGender(),
                user.getAddressLine(),
                user.getCity(),
                user.getState(),
                user.getPostalCode(),
                user.getCountry(),
                user.getServiceCategory() != null ? user.getServiceCategory().getName() : null,
                user.getProviderVerificationStatus()
        );
    }
}

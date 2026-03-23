package com.localserviceconnect.auth;

import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.ServiceCategoryRepository;
import com.localserviceconnect.repository.UserRepository;
import com.localserviceconnect.security.JwtService;
import com.localserviceconnect.service.ProviderVerificationService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final ProviderVerificationService providerVerificationService;

    public AuthService(UserRepository userRepository,
                       ServiceCategoryRepository serviceCategoryRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       ProviderVerificationService providerVerificationService) {
        this.userRepository = userRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.providerVerificationService = providerVerificationService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new IllegalArgumentException("Email is already registered.");
        }

        if (request.role() == Role.ADMIN) {
            throw new IllegalArgumentException("Admin accounts cannot be registered from public signup.");
        }

        User user = new User();
        user.setName(request.name());
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setServiceCategory(resolveCategory(request.role(), request.serviceCategoryId()));
        if (request.role() == Role.PROVIDER) {
            user.setProviderVerificationStatus(ProviderVerificationService.STATUS_NOT_SUBMITTED);
        } else {
            user.setProviderVerificationStatus(ProviderVerificationService.STATUS_APPROVED);
        }

        User savedUser = userRepository.save(user);
        String token = jwtService.generateToken(savedUser);

        return new AuthResponse(
                token,
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole().name()
        );
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (user.getRole() != request.role()) {
            throw new IllegalArgumentException("Selected login type does not match this account.");
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name()
        );
    }

    private ServiceCategory resolveCategory(Role role, Long categoryId) {
        if (role == Role.CUSTOMER) {
            return null;
        }

        if (categoryId == null) {
            throw new IllegalArgumentException("Provider must select a service category.");
        }

        return serviceCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Selected service category does not exist."));
    }
}

package com.localserviceconnect.config;

import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@DependsOn("databaseSchemaInitializer")
public class AdminBootstrapConfig {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.bootstrap.email:admin@localserviceconnect.com}")
    private String adminEmail;

    @Value("${app.admin.bootstrap.password:Admin@12345}")
    private String adminPassword;

    @Value("${app.admin.bootstrap.name:Platform Admin}")
    private String adminName;

    public AdminBootstrapConfig(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void createAdminIfMissing() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }

        userRepository.findByEmail(adminEmail.trim()).orElseGet(() -> {
            User admin = new User();
            admin.setName(adminName == null || adminName.isBlank() ? "Platform Admin" : adminName.trim());
            admin.setEmail(adminEmail.trim());
            admin.setPassword(passwordEncoder.encode(adminPassword.trim()));
            admin.setRole(Role.ADMIN);
            admin.setIsAvailable(false);
            admin.setProviderVerificationStatus(ProviderVerificationDefaults.APPROVED);
            return userRepository.save(admin);
        });
    }

    public static final class ProviderVerificationDefaults {
        public static final String APPROVED = "APPROVED";

        private ProviderVerificationDefaults() {
        }
    }
}

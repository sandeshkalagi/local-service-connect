package com.localserviceconnect.config;

import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseSchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void ensureEnumColumns() {
        executeSafe("ALTER TABLE users MODIFY COLUMN role ENUM('CUSTOMER','PROVIDER','ADMIN') NOT NULL");
        executeSafe("ALTER TABLE service_requests MODIFY COLUMN status ENUM('REQUESTED','ACCEPTED','IN_PROGRESS','AWAITING_CONFIRMATION','COMPLETED','CANCELLED') NOT NULL");
    }

    private void executeSafe(String sql) {
        try {
            jdbcTemplate.execute(sql);
        } catch (Exception ignored) {
            // Safe best-effort schema alignment for local MySQL environments.
        }
    }
}

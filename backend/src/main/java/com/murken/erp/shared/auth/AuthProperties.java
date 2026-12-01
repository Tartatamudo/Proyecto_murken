package com.murken.erp.shared.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "murken.auth")
public record AuthProperties(
        boolean enabled,
        String username,
        String password
) {
    public AuthProperties {
        if (username == null || username.isBlank()) {
            username = "admin";
        }
        if (password == null || password.isBlank()) {
            password = "murken2026";
        }
    }
}

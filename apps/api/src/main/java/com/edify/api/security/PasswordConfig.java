package com.edify.api.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordConfig {

    /**
     * BCrypt strength. 10 is the library default; 12 is recommended for production.
     * Tunable via {@code APP_PASSWORD_STRENGTH} so existing test data hashed at lower
     * strength still verifies (BCrypt is forward-compatible across costs).
     */
    @Bean
    PasswordEncoder passwordEncoder(@Value("${app.password.strength:12}") int strength) {
        int safeStrength = Math.max(10, Math.min(strength, 14));
        return new BCryptPasswordEncoder(safeStrength);
    }
}

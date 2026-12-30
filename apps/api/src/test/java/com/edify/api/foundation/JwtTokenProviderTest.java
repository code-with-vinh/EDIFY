package com.edify.api.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.edify.api.common.RoleCode;
import com.edify.api.security.CurrentUser;
import com.edify.api.security.JwtProperties;
import com.edify.api.security.JwtTokenProvider;

class JwtTokenProviderTest {

    @Test
    void createsAndParsesCurrentUserClaims() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("test-secret-that-is-long-enough-for-hmac");
        JwtTokenProvider provider = new JwtTokenProvider(properties);
        UUID userId = UUID.randomUUID();

        String token = provider.createToken(userId, "student@example.com", Set.of(RoleCode.STUDENT));
        CurrentUser currentUser = provider.parse(token);

        assertThat(currentUser.id()).isEqualTo(userId);
        assertThat(currentUser.email()).isEqualTo("student@example.com");
        assertThat(currentUser.roles()).containsExactlyInAnyOrder(RoleCode.STUDENT);
    }
}

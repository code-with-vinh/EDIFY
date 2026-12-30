package com.edify.api.friendship;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FriendshipServiceTest {

    @Autowired
    private FriendshipService friendshipService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void testSendFriendRequestWithUUIDMismatch() {
        // Generate A and B where Java compares B < A, but PostgreSQL compares B > A.
        // A = 00000000-0000-0000-0000-000000000000
        // B = 80000000-0000-0000-0000-000000000000
        UUID uuidA = UUID.fromString("00000000-0000-0000-0000-000000000000");
        UUID uuidB = UUID.fromString("80000000-0000-0000-0000-000000000000");

        // Insert users using native SQL to avoid JPA merge/unsaved value issues with manual UUIDs.
        // Explicitly set all non-nullable columns.
        entityManager.createNativeQuery(
                "INSERT INTO users (id, email, username, password_hash, role, status, email_verified, failed_login_attempts, created_at, updated_at, auth_provider) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, now(), now(), ?)")
                .setParameter(1, uuidA)
                .setParameter(2, "a@example.com")
                .setParameter(3, "usera")
                .setParameter(4, "password")
                .setParameter(5, "STUDENT")
                .setParameter(6, "ACTIVE")
                .setParameter(7, false)
                .setParameter(8, 0)
                .setParameter(9, "LOCAL")
                .executeUpdate();

        entityManager.createNativeQuery(
                "INSERT INTO users (id, email, username, password_hash, role, status, email_verified, failed_login_attempts, created_at, updated_at, auth_provider) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, now(), now(), ?)")
                .setParameter(1, uuidB)
                .setParameter(2, "b@example.com")
                .setParameter(3, "userb")
                .setParameter(4, "password")
                .setParameter(5, "STUDENT")
                .setParameter(6, "ACTIVE")
                .setParameter(7, false)
                .setParameter(8, 0)
                .setParameter(9, "LOCAL")
                .executeUpdate();

        // Sending request. This should not throw any DB constraints violation or DataIntegrityViolationException.
        // If the bug exists, this will throw DataIntegrityViolationException (mapped to 409 conflict).
        var response = friendshipService.sendRequest(uuidB, uuidA);
        assertNotNull(response);
    }
}

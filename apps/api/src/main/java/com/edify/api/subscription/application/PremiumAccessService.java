package com.edify.api.subscription.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.edify.api.common.AccessLabel;

@Service
public class PremiumAccessService {

    private final JdbcTemplate jdbcTemplate;

    public PremiumAccessService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean hasActivePremium(UUID userId) {
        if (userId == null) {
            return false;
        }

        Instant now = Instant.now();
        return Boolean.TRUE.equals(jdbcTemplate.query("""
                SELECT current_period_end
                FROM user_subscriptions
                WHERE user_id = ?
                  AND status = 'ACTIVE'
                  AND current_period_end IS NOT NULL
                """,
                ps -> {
                    ps.setObject(1, userId);
                },
                rs -> {
                    while (rs.next()) {
                        Instant currentPeriodEnd = rs.getTimestamp(1).toInstant();
                        if (currentPeriodEnd.isAfter(now)) {
                            return true;
                        }
                    }
                    return false;
                }));
    }

    public boolean canAccess(UUID userId, AccessLabel accessLabel) {
        return accessLabel == AccessLabel.FREE || hasActivePremium(userId);
    }
}

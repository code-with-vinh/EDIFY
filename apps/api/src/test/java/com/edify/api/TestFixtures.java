package com.edify.api;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.subscription.domain.SubscriptionPlan;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

public final class TestFixtures {

    private TestFixtures() {
    }

    public static Role role(RoleRepository roleRepository, RoleCode roleCode) {
        return roleRepository.findByCode(roleCode)
                .orElseGet(() -> roleRepository.save(new Role(roleCode, roleCode.name())));
    }

    public static User user(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            RoleCode roleCode,
            String suffix) {
        Role role = role(roleRepository, roleCode);
        return userRepository.save(new User(
                roleCode.name().toLowerCase() + "-" + suffix + "@example.com",
                roleCode.name().toLowerCase() + "-" + suffix,
                passwordEncoder.encode("password123"),
                role));
    }

    public static String token(JwtTokenProvider tokenProvider, User user, RoleCode roleCode) {
        return tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(roleCode));
    }

    public static SubscriptionPlan plan(
            SubscriptionPlanRepository planRepository,
            String code,
            int durationDays,
            String priceAmount) {
        SubscriptionPlan plan = instantiate(SubscriptionPlan.class);
        ReflectionTestUtils.setField(plan, "code", code);
        ReflectionTestUtils.setField(plan, "name", code + " Plan");
        ReflectionTestUtils.setField(plan, "durationDays", durationDays);
        ReflectionTestUtils.setField(plan, "priceAmount", new BigDecimal(priceAmount));
        ReflectionTestUtils.setField(plan, "currency", "VND");
        ReflectionTestUtils.setField(plan, "benefits", List.of("Premium content"));
        ReflectionTestUtils.setField(plan, "active", true);
        ReflectionTestUtils.setField(plan, "sortOrder", 1);
        return planRepository.save(plan);
    }

    private static <T> T instantiate(Class<T> type) {
        try {
            Constructor<T> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to instantiate " + type.getSimpleName(), exception);
        }
    }
}

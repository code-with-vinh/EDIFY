package com.edify.api.user;

import java.util.Set;
import java.util.stream.Collectors;

import com.edify.api.common.RoleCode;

public record UserProfileResponse(
        String id,
        String email,
        String username,
        String avatarUrl,
        Set<RoleCode> roles,
        boolean emailVerified
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getUsername(),
                user.getAvatarUrl(),
                user.getRoles().stream().map(Role::getCode).collect(Collectors.toUnmodifiableSet()),
                user.isEmailVerified());
    }
}

package com.edify.api.security;

import java.util.Set;
import java.util.UUID;

import com.edify.api.common.RoleCode;

public record CurrentUser(
        UUID id,
        String email,
        Set<RoleCode> roles
) {
    public boolean hasRole(RoleCode role) {
        return roles != null && roles.contains(role);
    }
}

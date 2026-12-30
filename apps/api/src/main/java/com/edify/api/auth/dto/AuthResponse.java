package com.edify.api.auth.dto;

import com.edify.api.user.UserProfileResponse;

public record AuthResponse(
        String token,
        UserProfileResponse user
) {
}

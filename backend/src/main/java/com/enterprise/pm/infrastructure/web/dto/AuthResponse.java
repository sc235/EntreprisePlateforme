package com.enterprise.pm.infrastructure.web.dto;

import com.enterprise.pm.core.domain.Role;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    String email,
    Role role,
    String firstName,
    String lastName
) {}

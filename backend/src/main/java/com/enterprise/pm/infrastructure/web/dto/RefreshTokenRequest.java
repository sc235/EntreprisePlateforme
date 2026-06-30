package com.enterprise.pm.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
    @NotBlank(message = "Le token de rafraîchissement est obligatoire")
    String refreshToken
) {}

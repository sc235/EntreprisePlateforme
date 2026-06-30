package com.enterprise.pm.infrastructure.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AuthRequest(
    @NotBlank(message = "L'adresse email est obligatoire")
    @Email(message = "L'adresse email doit être valide")
    String email,

    @NotBlank(message = "Le mot de passe est obligatoire")
    String password
) {}

package com.enterprise.pm.infrastructure.web.dto;

import com.enterprise.pm.core.domain.ProjectMemberRole;
import jakarta.validation.constraints.NotNull;

public record ProjectMemberAddRequest(
    @NotNull(message = "L'ID de l'utilisateur est obligatoire")
    Long userId,

    @NotNull(message = "Le rôle de membre de projet est obligatoire")
    ProjectMemberRole role
) {}

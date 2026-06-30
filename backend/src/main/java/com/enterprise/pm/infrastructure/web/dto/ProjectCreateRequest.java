package com.enterprise.pm.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ProjectCreateRequest(
    @NotBlank(message = "Le nom du projet est obligatoire")
    String name,

    String description,

    @NotNull(message = "La date de début est obligatoire")
    LocalDate startDate,

    @NotNull(message = "La date de fin est obligatoire")
    LocalDate endDate,

    Long managerId
) {}

package com.enterprise.pm.core.service.dto;

import com.enterprise.pm.core.domain.TaskPriority;
import com.enterprise.pm.core.domain.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TaskCreateRequest(
    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255, message = "Le titre ne doit pas dépasser 255 caractères")
    String title,

    String description,

    @NotNull(message = "La date de début est obligatoire")
    LocalDate startDate,

    @NotNull(message = "La date de fin est obligatoire")
    LocalDate endDate,

    @NotNull(message = "La priorité est obligatoire")
    TaskPriority priority,

    TaskStatus status,

    @NotNull(message = "L'estimation des heures est obligatoire")
    @PositiveOrZero(message = "L'estimation des heures doit être supérieure ou égale à zéro")
    Integer estimatedHours,

    Long assigneeId,

    Long parentTaskId
) {}

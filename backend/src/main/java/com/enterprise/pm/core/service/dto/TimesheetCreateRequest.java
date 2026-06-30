package com.enterprise.pm.core.service.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TimesheetCreateRequest(
    @NotNull(message = "La date de saisie est obligatoire")
    LocalDate date,

    @NotNull(message = "Le nombre d'heures travaillées est obligatoire")
    @DecimalMin(value = "0.01", message = "Les heures saisies doivent être supérieures à zéro")
    @DecimalMax(value = "24.00", message = "Les heures saisies ne peuvent pas dépasser 24.00 heures par jour")
    BigDecimal hoursWorked,

    @NotBlank(message = "La description du travail accompli est obligatoire")
    String description
) {}

package com.enterprise.pm.core.service.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;

public record TimesheetResponse(
    Long id,
    Long taskId,
    String taskTitle,
    Long userId,
    String userName,
    String userEmail,
    LocalDate date,
    BigDecimal hoursWorked,
    String description,
    ZonedDateTime createdAt
) {}

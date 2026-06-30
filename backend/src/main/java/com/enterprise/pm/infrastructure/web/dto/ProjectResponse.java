package com.enterprise.pm.infrastructure.web.dto;

import com.enterprise.pm.core.domain.ProjectStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProjectResponse(
    Long id,
    String name,
    String description,
    LocalDate startDate,
    LocalDate endDate,
    ProjectStatus status,
    Double progressRate,
    String managerEmail,
    String managerName,
    LocalDateTime createdAt
) {}

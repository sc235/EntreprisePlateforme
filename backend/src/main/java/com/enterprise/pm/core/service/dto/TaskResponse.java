package com.enterprise.pm.core.service.dto;

import com.enterprise.pm.core.domain.TaskPriority;
import com.enterprise.pm.core.domain.TaskStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TaskResponse(
    Long id,
    String title,
    String description,
    LocalDate startDate,
    LocalDate endDate,
    TaskPriority priority,
    TaskStatus status,
    Integer estimatedHours,
    BigDecimal actualHours,
    Long projectId,
    Long assigneeId,
    String assigneeName,
    String assigneeEmail,
    Long parentTaskId,
    String parentTaskTitle,
    int subTasksCount
) {}

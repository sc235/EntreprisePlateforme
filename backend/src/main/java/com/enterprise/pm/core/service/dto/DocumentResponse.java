package com.enterprise.pm.core.service.dto;

import java.time.ZonedDateTime;

public record DocumentResponse(
    Long id,
    String name,
    String currentStorageKey,
    Integer currentVersion,
    Long projectId,
    Long uploadedById,
    String uploadedByName,
    ZonedDateTime createdAt,
    ZonedDateTime updatedAt
) {}

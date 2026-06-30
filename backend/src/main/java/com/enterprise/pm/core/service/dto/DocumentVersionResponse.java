package com.enterprise.pm.core.service.dto;

import java.time.ZonedDateTime;

public record DocumentVersionResponse(
    Long id,
    Integer versionNumber,
    String storageKey,
    Long size,
    Long uploadedById,
    String uploadedByName,
    ZonedDateTime uploadedAt
) {}

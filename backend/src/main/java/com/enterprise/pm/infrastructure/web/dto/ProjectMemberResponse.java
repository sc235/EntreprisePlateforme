package com.enterprise.pm.infrastructure.web.dto;

import com.enterprise.pm.core.domain.ProjectMemberRole;
import java.time.LocalDateTime;

public record ProjectMemberResponse(
    Long memberId,
    Long userId,
    String email,
    String firstName,
    String lastName,
    ProjectMemberRole role,
    LocalDateTime joinedAt
) {}

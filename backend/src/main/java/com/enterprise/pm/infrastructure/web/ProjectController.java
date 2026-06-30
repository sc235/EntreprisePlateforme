package com.enterprise.pm.infrastructure.web;

import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.service.ProjectService;
import com.enterprise.pm.infrastructure.web.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(
            @Valid @RequestBody ProjectCreateRequest request,
            @AuthenticationPrincipal User user
    ) {
        // Only Admins, Directors, and Project Managers can create projects
        if (user.getRole() == com.enterprise.pm.core.domain.Role.EMPLOYEE || 
            user.getRole() == com.enterprise.pm.core.domain.Role.CLIENT) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.createProject(request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getProjects(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(projectService.getProjectsForUser(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProjectById(
            @PathVariable Long id,
            @AuthenticationPrincipal User user
    ) {
        return ResponseEntity.ok(projectService.getProjectById(id, user));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<ProjectMemberResponse> addMember(
            @PathVariable Long id,
            @Valid @RequestBody ProjectMemberAddRequest request,
            @AuthenticationPrincipal User user
    ) {
        // Only Admins, Directors, and the project manager can add members.
        // The ProjectService getProjectById(id, user) check ensures the user has access.
        ProjectResponse project = projectService.getProjectById(id, user);
        
        if (user.getRole() != com.enterprise.pm.core.domain.Role.ADMIN && 
            user.getRole() != com.enterprise.pm.core.domain.Role.DIRECTOR &&
            !project.managerEmail().equals(user.getEmail())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.addMemberToProject(id, request));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<List<ProjectMemberResponse>> getMembers(
            @PathVariable Long id,
            @AuthenticationPrincipal User user
    ) {
        return ResponseEntity.ok(projectService.getProjectMembers(id, user));
    }
}

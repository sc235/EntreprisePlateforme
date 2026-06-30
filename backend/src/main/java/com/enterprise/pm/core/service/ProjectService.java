package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.exception.ResourceNotFoundException;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.ProjectRepository;
import com.enterprise.pm.core.repository.UserRepository;
import com.enterprise.pm.infrastructure.web.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    @Transactional
    public ProjectResponse createProject(ProjectCreateRequest request) {
        // Resolve project manager
        User manager = null;
        if (request.managerId() != null) {
            manager = userRepository.findById(request.managerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Manager non trouvé avec l'ID: " + request.managerId()));
        }

        // Build and save project
        Project project = Project.builder()
                .name(request.name())
                .description(request.description())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .status(ProjectStatus.PLANNED)
                .manager(manager)
                .build();

        Project savedProject = projectRepository.save(project);

        // Automatically assign the manager as a project member with LEAD role
        if (manager != null) {
            ProjectMember leadMember = ProjectMember.builder()
                    .project(savedProject)
                    .user(manager)
                    .role(ProjectMemberRole.LEAD)
                    .build();
            projectMemberRepository.save(leadMember);
        }

        return mapToProjectResponse(savedProject);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsForUser(User user) {
        List<Project> projects;
        
        // Admins and Directors see all projects
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DIRECTOR) {
            projects = projectRepository.findAllWithManager();
        } else {
            // Managers and team members only see projects they belong to
            projects = projectRepository.findAllByUserIdOrManagerId(user.getId());
        }

        return projects.stream()
                .map(this::mapToProjectResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId, User user) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet non trouvé avec l'ID: " + projectId));

        // Check authorizations: Admin/Director can view anything
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.DIRECTOR) {
            boolean isManager = project.getManager() != null && project.getManager().getId().equals(user.getId());
            boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, user.getId());

            if (!isManager && !isMember) {
                throw new AccessDeniedException("Vous n'êtes pas autorisé à consulter ce projet");
            }
        }

        return mapToProjectResponse(project);
    }

    @Transactional
    public ProjectMemberResponse addMemberToProject(Long projectId, ProjectMemberAddRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet non trouvé avec l'ID: " + projectId));

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé avec l'ID: " + request.userId()));

        // Check if user is already a member
        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, request.userId())) {
            throw new IllegalArgumentException("Cet utilisateur fait déjà partie des membres de ce projet");
        }

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(user)
                .role(request.role())
                .build();

        ProjectMember savedMember = projectMemberRepository.save(member);
        return mapToProjectMemberResponse(savedMember);
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> getProjectMembers(Long projectId, User user) {
        // Access check
        getProjectById(projectId, user);

        return projectMemberRepository.findAllByProjectId(projectId).stream()
                .map(this::mapToProjectMemberResponse)
                .collect(Collectors.toList());
    }

    // Manual mapping methods for robustness and clean compile
    private ProjectResponse mapToProjectResponse(Project project) {
        String managerEmail = project.getManager() != null ? project.getManager().getEmail() : "N/A";
        String managerName = project.getManager() != null ? 
                project.getManager().getFirstName() + " " + project.getManager().getLastName() : "Non assigné";

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStartDate(),
                project.getEndDate(),
                project.getStatus(),
                project.getProgressRate(),
                managerEmail,
                managerName,
                project.getCreatedAt()
        );
    }

    private ProjectMemberResponse mapToProjectMemberResponse(ProjectMember member) {
        return new ProjectMemberResponse(
                member.getId(),
                member.getUser().getId(),
                member.getUser().getEmail(),
                member.getUser().getFirstName(),
                member.getUser().getLastName(),
                member.getRole(),
                member.getJoinedAt()
        );
    }
}

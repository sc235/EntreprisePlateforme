package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.ProjectRepository;
import com.enterprise.pm.core.repository.TaskRepository;
import com.enterprise.pm.core.repository.UserRepository;
import com.enterprise.pm.core.service.dto.TaskCreateRequest;
import com.enterprise.pm.core.service.dto.TaskResponse;
import com.enterprise.pm.core.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Transactional
    public TaskResponse createTask(Long projectId, TaskCreateRequest request, User currentUser) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet non trouvé"));

        // Check permission (Admin, Director or project manager)
        verifyProjectManagerOrAdmin(project, currentUser);

        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }

        User assignee = null;
        if (request.assigneeId() != null) {
            assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assigné non trouvé"));

            // Verify assignee is a project member
            boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(projectId, request.assigneeId());
            boolean isManager = project.getManager() != null && project.getManager().getId().equals(request.assigneeId());
            if (!isMember && !isManager) {
                throw new IllegalArgumentException("L'assigné doit être membre de l'équipe du projet");
            }
        }

        Task parentTask = null;
        if (request.parentTaskId() != null) {
            parentTask = taskRepository.findById(request.parentTaskId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tâche parente non trouvée"));
            if (!parentTask.getProject().getId().equals(projectId)) {
                throw new IllegalArgumentException("La tâche parente doit appartenir au même projet");
            }
        }

        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .priority(request.priority())
                .status(request.status() != null ? request.status() : TaskStatus.TODO)
                .estimatedHours(request.estimatedHours())
                .actualHours(BigDecimal.ZERO)
                .project(project)
                .assignee(assignee)
                .parentTask(parentTask)
                .build();

        Task savedTask = taskRepository.save(task);
        recalculateProjectProgress(projectId);

        return mapToResponse(savedTask);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getProjectTasks(Long projectId, User currentUser) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet non trouvé"));

        // Verify user belongs to the project or is admin
        verifyProjectAccess(project, currentUser);

        return taskRepository.findByProjectIdWithAssigneeAndParent(projectId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId, User currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche non trouvée"));

        verifyProjectAccess(task.getProject(), currentUser);

        return mapToResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, TaskCreateRequest request, User currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche non trouvée"));

        Project project = task.getProject();
        verifyProjectManagerOrAdmin(project, currentUser);

        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("La date de fin ne peut pas être antérieure à la date de début");
        }

        User assignee = null;
        if (request.assigneeId() != null) {
            assignee = userRepository.findById(request.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Assigné non trouvé"));

            boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), request.assigneeId());
            boolean isManager = project.getManager() != null && project.getManager().getId().equals(request.assigneeId());
            if (!isMember && !isManager) {
                throw new IllegalArgumentException("L'assigné doit être membre de l'équipe du projet");
            }
        }

        Task parentTask = null;
        if (request.parentTaskId() != null) {
            if (request.parentTaskId().equals(taskId)) {
                throw new IllegalArgumentException("Une tâche ne peut pas être sa propre parente");
            }
            parentTask = taskRepository.findById(request.parentTaskId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tâche parente non trouvée"));
            if (!parentTask.getProject().getId().equals(project.getId())) {
                throw new IllegalArgumentException("La tâche parente doit appartenir au même projet");
            }
        }

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStartDate(request.startDate());
        task.setEndDate(request.endDate());
        task.setPriority(request.priority());
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        task.setEstimatedHours(request.estimatedHours());
        task.setAssignee(assignee);
        task.setParentTask(parentTask);

        Task updatedTask = taskRepository.save(task);
        recalculateProjectProgress(project.getId());

        return mapToResponse(updatedTask);
    }

    @Transactional
    public void deleteTask(Long taskId, User currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche non trouvée"));

        Project project = task.getProject();
        verifyProjectManagerOrAdmin(project, currentUser);

        taskRepository.delete(task);
        recalculateProjectProgress(project.getId());
    }

    private void recalculateProjectProgress(Long projectId) {
        Project project = projectRepository.findById(projectId).orElse(null);
        if (project == null) return;

        List<Task> tasks = taskRepository.findByProjectIdWithAssigneeAndParent(projectId);
        if (tasks.isEmpty()) {
            project.setProgressRate(0.0);
        } else {
            long doneCount = tasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
            double progress = ((double) doneCount / tasks.size()) * 100.0;
            // Round to 2 decimals
            progress = Math.round(progress * 100.0) / 100.0;
            project.setProgressRate(progress);
        }
        projectRepository.save(project);
    }

    private void verifyProjectManagerOrAdmin(Project project, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DIRECTOR) {
            return;
        }
        if (project.getManager() != null && project.getManager().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException("Droits insuffisants pour gérer les tâches de ce projet");
    }

    private void verifyProjectAccess(Project project, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DIRECTOR) {
            return;
        }
        if (project.getManager() != null && project.getManager().getId().equals(user.getId())) {
            return;
        }
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId());
        if (!isMember) {
            throw new AccessDeniedException("Accès refusé aux tâches de ce projet");
        }
    }

    private TaskResponse mapToResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStartDate(),
                task.getEndDate(),
                task.getPriority(),
                task.getStatus(),
                task.getEstimatedHours(),
                task.getActualHours(),
                task.getProject().getId(),
                task.getAssignee() != null ? task.getAssignee().getId() : null,
                task.getAssignee() != null ? task.getAssignee().getFirstName() + " " + task.getAssignee().getLastName() : null,
                task.getAssignee() != null ? task.getAssignee().getEmail() : null,
                task.getParentTask() != null ? task.getParentTask().getId() : null,
                task.getParentTask() != null ? task.getParentTask().getTitle() : null,
                task.getSubTasks() != null ? task.getSubTasks().size() : 0
        );
    }
}

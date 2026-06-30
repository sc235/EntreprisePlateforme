package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.TaskRepository;
import com.enterprise.pm.core.repository.TimesheetRepository;
import com.enterprise.pm.core.service.dto.TimesheetCreateRequest;
import com.enterprise.pm.core.service.dto.TimesheetResponse;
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
public class TimesheetService {

    private final TimesheetRepository timesheetRepository;
    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Transactional
    public TimesheetResponse logTime(Long taskId, TimesheetCreateRequest request, User currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche non trouvée"));

        Project project = task.getProject();

        // Verify authorization: Admin, Director, Project Manager or Assignee of the task
        verifyCanLogTime(task, currentUser);

        Timesheet timesheet = Timesheet.builder()
                .task(task)
                .user(currentUser)
                .date(request.date())
                .hoursWorked(request.hoursWorked())
                .description(request.description())
                .build();

        Timesheet savedTimesheet = timesheetRepository.save(timesheet);

        // Update actual hours on task and propagate to parents
        addHoursToTaskAndParents(task, request.hoursWorked());

        return mapToResponse(savedTimesheet);
    }

    @Transactional(readOnly = true)
    public List<TimesheetResponse> getTaskTimesheets(Long taskId, User currentUser) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche non trouvée"));

        // Verify access to project
        verifyProjectAccess(task.getProject(), currentUser);

        return timesheetRepository.findByTaskIdWithUser(taskId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<TimesheetResponse> getUserTimesheets(Long userId, User currentUser) {
        // Only owner of the timesheet or Admin/Director can read user-specific list
        if (!currentUser.getId().equals(userId) && currentUser.getRole() != Role.ADMIN && currentUser.getRole() != Role.DIRECTOR) {
            throw new AccessDeniedException("Accès refusé aux feuilles de temps de cet utilisateur");
        }

        return timesheetRepository.findByUserIdWithTask(userId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void addHoursToTaskAndParents(Task task, BigDecimal hours) {
        task.setActualHours(task.getActualHours().add(hours));
        taskRepository.save(task);

        // Propagate recursively up the parent tree
        Task parent = task.getParentTask();
        while (parent != null) {
            parent.setActualHours(parent.getActualHours().add(hours));
            taskRepository.save(parent);
            parent = parent.getParentTask();
        }
    }

    private void verifyCanLogTime(Task task, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DIRECTOR) {
            return;
        }
        Project project = task.getProject();
        if (project.getManager() != null && project.getManager().getId().equals(user.getId())) {
            return;
        }
        if (task.getAssignee() != null && task.getAssignee().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException("Seul le collaborateur assigné ou le chef de projet peut saisir des heures");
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
            throw new AccessDeniedException("Accès refusé au projet");
        }
    }

    private TimesheetResponse mapToResponse(Timesheet timesheet) {
        return new TimesheetResponse(
                timesheet.getId(),
                timesheet.getTask().getId(),
                timesheet.getTask().getTitle(),
                timesheet.getUser().getId(),
                timesheet.getUser().getFirstName() + " " + timesheet.getUser().getLastName(),
                timesheet.getUser().getEmail(),
                timesheet.getDate(),
                timesheet.getHoursWorked(),
                timesheet.getDescription(),
                timesheet.getCreatedAt()
        );
    }
}

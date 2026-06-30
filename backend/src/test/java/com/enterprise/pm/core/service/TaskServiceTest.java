package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.ProjectRepository;
import com.enterprise.pm.core.repository.TaskRepository;
import com.enterprise.pm.core.repository.UserRepository;
import com.enterprise.pm.core.service.dto.TaskCreateRequest;
import com.enterprise.pm.core.service.dto.TaskResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @InjectMocks
    private TaskService taskService;

    private User manager;
    private User employee;
    private Project project;
    private TaskCreateRequest request;

    @BeforeEach
    void setUp() {
        manager = User.builder()
                .id(1L)
                .email("manager@enterprise.com")
                .role(Role.PROJECT_MANAGER)
                .build();

        employee = User.builder()
                .id(2L)
                .email("employee@enterprise.com")
                .role(Role.EMPLOYEE)
                .build();

        project = Project.builder()
                .id(10L)
                .name("Projet Test")
                .manager(manager)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusMonths(3))
                .progressRate(0.0)
                .build();

        request = new TaskCreateRequest(
                "Tâche 1",
                "Description 1",
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(5),
                TaskPriority.HIGH,
                TaskStatus.TODO,
                10,
                2L,
                null
        );
    }

    @Test
    void createTask_Success() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(employee));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(true);
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(100L);
            return task;
        });

        TaskResponse response = taskService.createTask(10L, request, manager);

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals("Tâche 1", response.title());
        assertEquals(2L, response.assigneeId());
        verify(taskRepository, times(1)).save(any(Task.class));
    }

    @Test
    void createTask_DateInvalid_ThrowsException() {
        TaskCreateRequest invalidRequest = new TaskCreateRequest(
                "Tâche Invalid",
                "Desc",
                LocalDate.now().plusDays(5),
                LocalDate.now().plusDays(1), // End before start
                TaskPriority.MEDIUM,
                TaskStatus.TODO,
                5,
                null,
                null
        );

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThrows(IllegalArgumentException.class, () ->
                taskService.createTask(10L, invalidRequest, manager)
        );
    }

    @Test
    void createTask_AssigneeNotMember_ThrowsException() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(employee));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () ->
                taskService.createTask(10L, request, manager)
        );
    }

    @Test
    void getProjectTasks_AccessDenied() {
        User outsider = User.builder()
                .id(99L)
                .email("outsider@enterprise.com")
                .role(Role.EMPLOYEE)
                .build();

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 99L)).thenReturn(false);

        assertThrows(AccessDeniedException.class, () ->
                taskService.getProjectTasks(10L, outsider)
        );
    }

    @Test
    void recalculateProjectProgress_OnStatusChange() {
        Task task = Task.builder()
                .id(100L)
                .title("Tâche 1")
                .status(TaskStatus.DONE)
                .project(project)
                .build();

        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(taskRepository.findByProjectIdWithAssigneeAndParent(10L))
                .thenReturn(List.of(task));
        when(taskRepository.save(any(Task.class))).thenReturn(task);

        TaskCreateRequest updateRequest = new TaskCreateRequest(
                "Tâche 1 Modifier",
                "Desc",
                LocalDate.now(),
                LocalDate.now().plusDays(2),
                TaskPriority.MEDIUM,
                TaskStatus.DONE,
                5,
                null,
                null
        );

        taskService.updateTask(100L, updateRequest, manager);

        verify(projectRepository, times(1)).save(any(Project.class));
        assertEquals(100.0, project.getProgressRate());
    }
}

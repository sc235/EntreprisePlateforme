package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.TaskRepository;
import com.enterprise.pm.core.repository.TimesheetRepository;
import com.enterprise.pm.core.service.dto.TimesheetCreateRequest;
import com.enterprise.pm.core.service.dto.TimesheetResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimesheetServiceTest {

    @Mock
    private TimesheetRepository timesheetRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @InjectMocks
    private TimesheetService timesheetService;

    private User employee;
    private User manager;
    private Project project;
    private Task task;
    private Task parentTask;
    private TimesheetCreateRequest request;

    @BeforeEach
    void setUp() {
        employee = User.builder()
                .id(2L)
                .email("employee@enterprise.com")
                .role(Role.EMPLOYEE)
                .build();

        manager = User.builder()
                .id(1L)
                .email("manager@enterprise.com")
                .role(Role.PROJECT_MANAGER)
                .build();

        project = Project.builder()
                .id(10L)
                .name("Projet Alpha")
                .manager(manager)
                .build();

        parentTask = Task.builder()
                .id(99L)
                .title("Tâche Parentee")
                .actualHours(BigDecimal.ZERO)
                .project(project)
                .build();

        task = Task.builder()
                .id(100L)
                .title("Tâche Fille")
                .actualHours(BigDecimal.ZERO)
                .project(project)
                .assignee(employee)
                .parentTask(parentTask)
                .build();

        request = new TimesheetCreateRequest(
                LocalDate.now(),
                new BigDecimal("4.50"),
                "Travail accompli pour la sous-tâche"
        );
    }

    @Test
    void logTime_Success_AndPropagatesToParent() {
        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));
        when(timesheetRepository.save(any(Timesheet.class))).thenAnswer(invocation -> {
            Timesheet t = invocation.getArgument(0);
            t.setId(500L);
            return t;
        });

        TimesheetResponse response = timesheetService.logTime(100L, request, employee);

        assertNotNull(response);
        assertEquals(500L, response.id());
        assertEquals(new BigDecimal("4.50"), response.hoursWorked());

        // Verify task and parentTask hours were incremented
        assertEquals(new BigDecimal("4.50"), task.getActualHours());
        assertEquals(new BigDecimal("4.50"), parentTask.getActualHours());

        verify(taskRepository, times(2)).save(any(Task.class));
        verify(timesheetRepository, times(1)).save(any(Timesheet.class));
    }

    @Test
    void logTime_UnauthorizedUser_ThrowsException() {
        User outsider = User.builder()
                .id(99L)
                .email("outsider@enterprise.com")
                .role(Role.EMPLOYEE)
                .build();

        when(taskRepository.findById(100L)).thenReturn(Optional.of(task));

        assertThrows(AccessDeniedException.class, () ->
                timesheetService.logTime(100L, request, outsider)
        );
    }
}

package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.ProjectRepository;
import com.enterprise.pm.core.repository.UserRepository;
import com.enterprise.pm.infrastructure.web.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService projectService;

    private User manager;
    private User employee;
    private Project project;

    @BeforeEach
    void setUp() {
        manager = User.builder()
                .id(1L)
                .email("manager@enterprise.com")
                .firstName("Marie")
                .lastName("Manager")
                .role(Role.PROJECT_MANAGER)
                .build();

        employee = User.builder()
                .id(2L)
                .email("employee@enterprise.com")
                .firstName("Jean")
                .lastName("Employee")
                .role(Role.EMPLOYEE)
                .build();

        project = Project.builder()
                .id(1L)
                .name("Migration Cloud")
                .description("Projet de migration")
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusMonths(3))
                .status(ProjectStatus.PLANNED)
                .manager(manager)
                .build();
    }

    @Test
    void createProject_Success() {
        // Arrange
        ProjectCreateRequest request = new ProjectCreateRequest(
                "Migration Cloud", "Projet de migration", LocalDate.now(), LocalDate.now().plusMonths(3), 1L
        );
        when(userRepository.findById(1L)).thenReturn(Optional.of(manager));
        when(projectRepository.save(any(Project.class))).thenReturn(project);

        // Act
        ProjectResponse response = projectService.createProject(request);

        // Assert
        assertNotNull(response);
        assertEquals("Migration Cloud", response.name());
        assertEquals("manager@enterprise.com", response.managerEmail());
        verify(projectMemberRepository, times(1)).save(any(ProjectMember.class));
    }

    @Test
    void getProjectsForUser_Admin_ReturnsAll() {
        // Arrange
        User admin = User.builder().id(9L).role(Role.ADMIN).build();
        when(projectRepository.findAllWithManager()).thenReturn(List.of(project));

        // Act
        List<ProjectResponse> results = projectService.getProjectsForUser(admin);

        // Assert
        assertEquals(1, results.size());
        verify(projectRepository).findAllWithManager();
    }

    @Test
    void getProjectsForUser_Employee_ReturnsAssignedOnly() {
        // Arrange
        when(projectRepository.findAllByUserIdOrManagerId(2L)).thenReturn(List.of(project));

        // Act
        List<ProjectResponse> results = projectService.getProjectsForUser(employee);

        // Assert
        assertEquals(1, results.size());
        verify(projectRepository).findAllByUserIdOrManagerId(2L);
    }

    @Test
    void getProjectById_AccessDenied_ThrowsException() {
        // Arrange
        when(projectRepository.findById(1L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(1L, 2L)).thenReturn(false);

        // Act & Assert
        assertThrows(AccessDeniedException.class, () -> projectService.getProjectById(1L, employee));
    }
}

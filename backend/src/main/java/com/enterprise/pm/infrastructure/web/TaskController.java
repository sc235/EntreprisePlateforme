package com.enterprise.pm.infrastructure.web;

import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.service.TaskService;
import com.enterprise.pm.core.service.dto.TaskCreateRequest;
import com.enterprise.pm.core.service.dto.TaskResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskCreateRequest request,
            @AuthenticationPrincipal User currentUser) {
        log.info("Création d'une tâche pour le projet {} par l'utilisateur {}", projectId, currentUser.getEmail());
        TaskResponse response = taskService.createTask(projectId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/projects/{projectId}/tasks")
    public ResponseEntity<List<TaskResponse>> getProjectTasks(
            @PathVariable Long projectId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Récupération des tâches pour le projet {} par l'utilisateur {}", projectId, currentUser.getEmail());
        List<TaskResponse> response = taskService.getProjectTasks(projectId, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable Long taskId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Récupération de la tâche {} par l'utilisateur {}", taskId, currentUser.getEmail());
        TaskResponse response = taskService.getTaskById(taskId, currentUser);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskCreateRequest request,
            @AuthenticationPrincipal User currentUser) {
        log.info("Mise à jour de la tâche {} par l'utilisateur {}", taskId, currentUser.getEmail());
        TaskResponse response = taskService.updateTask(taskId, request, currentUser);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long taskId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Suppression de la tâche {} par l'utilisateur {}", taskId, currentUser.getEmail());
        taskService.deleteTask(taskId, currentUser);
        return ResponseEntity.noContent().build();
    }
}

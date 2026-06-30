package com.enterprise.pm.infrastructure.web;

import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.service.TimesheetService;
import com.enterprise.pm.core.service.dto.TimesheetCreateRequest;
import com.enterprise.pm.core.service.dto.TimesheetResponse;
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
public class TimesheetController {

    private final TimesheetService timesheetService;

    @PostMapping("/tasks/{taskId}/timesheets")
    public ResponseEntity<TimesheetResponse> logTime(
            @PathVariable Long taskId,
            @Valid @RequestBody TimesheetCreateRequest request,
            @AuthenticationPrincipal User currentUser) {
        log.info("Saisie de temps pour la tâche {} par l'utilisateur {}", taskId, currentUser.getEmail());
        TimesheetResponse response = timesheetService.logTime(taskId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/tasks/{taskId}/timesheets")
    public ResponseEntity<List<TimesheetResponse>> getTaskTimesheets(
            @PathVariable Long taskId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Récupération des saisies de temps pour la tâche {} par l'utilisateur {}", taskId, currentUser.getEmail());
        List<TimesheetResponse> response = timesheetService.getTaskTimesheets(taskId, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/timesheets/my")
    public ResponseEntity<List<TimesheetResponse>> getMyTimesheets(
            @AuthenticationPrincipal User currentUser) {
        log.info("Récupération des feuilles de temps de l'utilisateur {}", currentUser.getEmail());
        List<TimesheetResponse> response = timesheetService.getUserTimesheets(currentUser.getId(), currentUser);
        return ResponseEntity.ok(response);
    }
}

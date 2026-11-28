package com.devcollab.controller;

import com.devcollab.dto.request.TaskRequest;
import com.devcollab.dto.response.TaskResponse;
import com.devcollab.entity.Task;
import com.devcollab.entity.User;
import com.devcollab.service.TaskService;
import com.devcollab.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final UserService userService;

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getProjectTasks(@PathVariable Long projectId,
                                                              @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserEntityByEmail(userDetails.getUsername());
        return ResponseEntity.ok(taskService.getProjectTasks(projectId, user.getId()));
    }

    @GetMapping("/paged")
    public ResponseEntity<Page<TaskResponse>> getProjectTasksPaged(
            @PathVariable Long projectId,
            @RequestParam(required = false) Task.TaskStatus status,
            @RequestParam(required = false) Task.TaskPriority priority,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must not be negative") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1") int size,
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserEntityByEmail(userDetails.getUsername());
        return ResponseEntity.ok(taskService.getProjectTasksPaged(
                projectId, status, priority, assigneeId, page, size, user.getId()));
    }

    @GetMapping("/{taskId}")
    public ResponseEntity<TaskResponse> getTask(@PathVariable Long projectId,
                                                 @PathVariable Long taskId,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserEntityByEmail(userDetails.getUsername());
        return ResponseEntity.ok(taskService.getTask(projectId, taskId, user.getId()));
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(@PathVariable Long projectId,
                                                    @Valid @RequestBody TaskRequest request,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserEntityByEmail(userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(projectId, request, user.getId()));
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(@PathVariable Long projectId,
                                                    @PathVariable Long taskId,
                                                    @Valid @RequestBody TaskRequest request,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserEntityByEmail(userDetails.getUsername());
        return ResponseEntity.ok(taskService.updateTask(projectId, taskId, request, user.getId()));
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long projectId,
                                            @PathVariable Long taskId,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserEntityByEmail(userDetails.getUsername());
        taskService.deleteTask(projectId, taskId, user.getId());
        return ResponseEntity.noContent().build();
    }
}

package com.devcollab.service;

import com.devcollab.dto.request.TaskRequest;
import com.devcollab.dto.response.TaskResponse;
import com.devcollab.entity.Project;
import com.devcollab.entity.Task;
import com.devcollab.entity.User;
import com.devcollab.exception.BadRequestException;
import com.devcollab.exception.ForbiddenException;
import com.devcollab.exception.ResourceNotFoundException;
import com.devcollab.repository.CommentRepository;
import com.devcollab.repository.ProjectRepository;
import com.devcollab.repository.TaskRepository;
import com.devcollab.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final CommentRepository commentRepository;
    private final ActivityService activityService;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional(readOnly = true)
    public List<TaskResponse> getProjectTasks(Long projectId) {
        return taskRepository.findByProjectIdOrderByPositionAsc(projectId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getProjectTasksPaged(Long projectId, String status, String priority,
                                                    Long assigneeId, int page, int size) {
        Task.TaskStatus taskStatus = StringUtils.hasText(status) ?
                Task.TaskStatus.valueOf(status.toUpperCase()) : null;
        Task.TaskPriority taskPriority = StringUtils.hasText(priority) ?
                Task.TaskPriority.valueOf(priority.toUpperCase()) : null;

        Pageable pageable = PageRequest.of(page, size, Sort.by("position").ascending());
        return taskRepository.findByProjectIdWithFilters(projectId, taskStatus, taskPriority, assigneeId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTask(Long taskId, Long userId) {
        Task task = findTask(taskId);
        ensureProjectMember(task.getProject().getId(), userId);
        return mapToResponse(task);
    }

    @Transactional
    public TaskResponse createTask(Long projectId, TaskRequest request, Long userId) {
        Project project = findProject(projectId);
        ensureProjectMember(projectId, userId);
        User reporter = findUser(userId);

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .status(request.getStatus() != null ?
                        Task.TaskStatus.valueOf(request.getStatus().toUpperCase()) : Task.TaskStatus.TODO)
                .priority(request.getPriority() != null ?
                        Task.TaskPriority.valueOf(request.getPriority().toUpperCase()) : Task.TaskPriority.MEDIUM)
                .project(project)
                .reporter(reporter)
                .dueDate(request.getDueDate())
                .position(request.getPosition() != null ? request.getPosition() : 0)
                .build();

        if (request.getAssigneeId() != null) {
            task.setAssignee(findAssignee(projectId, request.getAssigneeId()));
        }

        taskRepository.save(task);

        TaskResponse response = mapToResponse(task);
        messagingTemplate.convertAndSend("/topic/projects/" + projectId,
                new WebSocketEvent("TASK_CREATED", response));

        activityService.log("CREATED", "TASK", task.getId(), task.getTitle(), reporter, project);
        return response;
    }

    @Transactional
    public TaskResponse updateTask(Long taskId, TaskRequest request, Long userId) {
        Task task = findTask(taskId);
        ensureProjectMember(task.getProject().getId(), userId);

        task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        if (request.getStatus() != null)
            task.setStatus(Task.TaskStatus.valueOf(request.getStatus().toUpperCase()));
        if (request.getPriority() != null)
            task.setPriority(Task.TaskPriority.valueOf(request.getPriority().toUpperCase()));
        if (request.isDueDatePresent()) task.setDueDate(request.getDueDate());
        if (request.getPosition() != null) task.setPosition(request.getPosition());
        if (request.isAssigneeIdPresent()) {
            task.setAssignee(request.getAssigneeId() == null ? null
                    : findAssignee(task.getProject().getId(), request.getAssigneeId()));
        }

        taskRepository.save(task);

        TaskResponse response = mapToResponse(task);
        messagingTemplate.convertAndSend("/topic/projects/" + task.getProject().getId(),
                new WebSocketEvent("TASK_UPDATED", response));

        activityService.log("UPDATED", "TASK", task.getId(), task.getTitle(), findUser(userId), task.getProject());
        return response;
    }

    @Transactional
    public void deleteTask(Long projectId, Long taskId, Long userId) {
        Task task = findTask(taskId);
        ensureProjectMember(projectId, userId);
        taskRepository.delete(task);
        messagingTemplate.convertAndSend("/topic/projects/" + projectId,
                new WebSocketEvent("TASK_DELETED", taskId));

        activityService.log("DELETED", "TASK", task.getId(), task.getTitle(), findUser(userId), task.getProject());
    }

    private void ensureProjectMember(Long projectId, Long userId) {
        if (!projectRepository.isMember(projectId, userId)) {
            User user = findUser(userId);
            if (!user.getRole().equals(User.UserRole.ADMIN)) {
                throw new ForbiddenException("You are not a member of this project");
            }
        }
    }

    private User findAssignee(Long projectId, Long assigneeId) {
        User assignee = findUser(assigneeId);
        if (!projectRepository.isMember(projectId, assigneeId)) {
            throw new BadRequestException("Assignee must be a member of this project");
        }
        return assignee;
    }

    private Task findTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private TaskResponse mapToResponse(Task task) {
        long commentCount = commentRepository.countByTaskId(task.getId());
        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus().name())
                .priority(task.getPriority().name())
                .position(task.getPosition())
                .dueDate(task.getDueDate())
                .assignee(task.getAssignee() != null ? AuthService.mapToUserResponse(task.getAssignee()) : null)
                .reporter(task.getReporter() != null ? AuthService.mapToUserResponse(task.getReporter()) : null)
                .projectId(task.getProject().getId())
                .projectName(task.getProject().getName())
                .commentCount(commentCount)
                .createdAt(task.getCreatedAt())
                .updatedAt(task.getUpdatedAt())
                .build();
    }

    // Inner class for WebSocket events
    public record WebSocketEvent(String type, Object payload) {}
}

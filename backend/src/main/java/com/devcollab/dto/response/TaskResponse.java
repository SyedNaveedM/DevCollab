package com.devcollab.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class TaskResponse {
    private Long id;
    private String title;
    private String description;
    private String status;
    private String priority;
    private Integer position;
    private LocalDate dueDate;
    private UserResponse assignee;
    private UserResponse reporter;
    private Long projectId;
    private String projectName;
    private long commentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

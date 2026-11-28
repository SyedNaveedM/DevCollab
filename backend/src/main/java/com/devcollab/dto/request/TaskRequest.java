package com.devcollab.dto.request;

import com.devcollab.entity.Task;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TaskRequest {
    @NotBlank(message = "Task title is required")
    @Size(min = 2, max = 500, message = "Task title must be between 2 and 500 characters")
    private String title;

    @Size(max = 5000, message = "Task description must be at most 5000 characters")
    private String description;

    private Task.TaskStatus status;

    private Task.TaskPriority priority;

    private Long assigneeId;

    private LocalDate dueDate;

    private Integer position;

    // Tell an explicit null (clear the field) apart from a field left out of the request (keep it).
    @JsonIgnore
    private boolean assigneeIdPresent;

    @JsonIgnore
    private boolean dueDatePresent;

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
        this.assigneeIdPresent = true;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
        this.dueDatePresent = true;
    }
}

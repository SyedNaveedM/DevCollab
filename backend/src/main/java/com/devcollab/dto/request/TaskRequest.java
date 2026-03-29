package com.devcollab.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class TaskRequest {
    @NotBlank(message = "Task title is required")
    @Size(min = 2, max = 500)
    private String title;

    @Size(max = 5000)
    private String description;

    private String status;

    private String priority;

    private Long assigneeId;

    private LocalDate dueDate;

    private Integer position;
}

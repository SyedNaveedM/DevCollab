package com.devcollab.dto.request;

import com.devcollab.entity.Project;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProjectRequest {
    @NotBlank(message = "Project name is required")
    @Size(min = 2, max = 200, message = "Project name must be between 2 and 200 characters")
    private String name;

    @Size(max = 2000, message = "Project description must be at most 2000 characters")
    private String description;

    private Project.ProjectStatus status;
}

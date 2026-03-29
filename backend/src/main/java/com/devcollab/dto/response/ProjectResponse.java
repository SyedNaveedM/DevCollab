package com.devcollab.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ProjectResponse {
    private Long id;
    private String name;
    private String description;
    private String status;
    private UserResponse owner;
    private List<ProjectMemberResponse> members;
    private long taskCount;
    private long completedTaskCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    public static class ProjectMemberResponse {
        private Long id;
        private UserResponse user;
        private String role;
        private LocalDateTime joinedAt;
    }
}

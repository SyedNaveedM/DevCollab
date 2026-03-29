package com.devcollab.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ActivityResponse {
    private Long id;
    private String action;
    private String entityType;
    private Long entityId;
    private String entityName;
    private String details;
    private UserResponse actor;
    private LocalDateTime createdAt;
}

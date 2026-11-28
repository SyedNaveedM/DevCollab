package com.devcollab.controller;

import com.devcollab.dto.response.ActivityResponse;
import com.devcollab.entity.ActivityLog;
import com.devcollab.repository.ActivityLogRepository;
import com.devcollab.service.AuthService;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/activity")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityLogRepository activityLogRepository;

    @GetMapping
    public ResponseEntity<Page<ActivityResponse>> getActivity(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page must not be negative") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1") int size) {

        Page<ActivityResponse> activities = activityLogRepository
                .findByProjectIdOrderByCreatedAtDesc(projectId, PageRequest.of(page, size))
                .map(this::mapToResponse);

        return ResponseEntity.ok(activities);
    }

    private ActivityResponse mapToResponse(ActivityLog log) {
        return ActivityResponse.builder()
                .id(log.getId())
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .entityName(log.getEntityName())
                .details(log.getDetails())
                .actor(log.getActor() != null ? AuthService.mapToUserResponse(log.getActor()) : null)
                .createdAt(log.getCreatedAt())
                .build();
    }
}

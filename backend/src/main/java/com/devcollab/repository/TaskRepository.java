package com.devcollab.repository;

import com.devcollab.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectIdOrderByPositionAsc(Long projectId);

    Optional<Task> findByIdAndProjectId(Long id, Long projectId);

    Page<Task> findByProjectId(Long projectId, Pageable pageable);

    @Query("""
            SELECT t FROM Task t
            WHERE t.project.id = :projectId
            AND (:status IS NULL OR t.status = :status)
            AND (:priority IS NULL OR t.priority = :priority)
            AND (:assigneeId IS NULL OR t.assignee.id = :assigneeId)
            ORDER BY t.position ASC
            """)
    Page<Task> findByProjectIdWithFilters(
            @Param("projectId") Long projectId,
            @Param("status") Task.TaskStatus status,
            @Param("priority") Task.TaskPriority priority,
            @Param("assigneeId") Long assigneeId,
            Pageable pageable
    );

    List<Task> findByProjectIdAndStatus(Long projectId, Task.TaskStatus status);

    long countByProjectId(Long projectId);

    long countByProjectIdAndStatus(Long projectId, Task.TaskStatus status);
}

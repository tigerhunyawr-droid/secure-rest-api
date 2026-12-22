package com.taimoor.secureapi.dto;

import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.Task;
import com.taimoor.secureapi.model.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;

/** What the API returns for a single task. */
public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        Priority priority,
        String assignee,
        LocalDate dueDate,
        Instant createdAt,
        Instant updatedAt
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getAssignee(),
                task.getDueDate(),
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}

package com.taimoor.secureapi.dto;

import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.TaskStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Payload for a full (PUT) replacement of a task. */
public record TaskUpdateRequest(
        @NotBlank(message = "title is required")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @NotNull(message = "status is required")
        TaskStatus status,

        @NotNull(message = "priority is required")
        Priority priority,

        @Size(max = 100, message = "assignee must be at most 100 characters")
        String assignee,

        @FutureOrPresent(message = "dueDate must be today or in the future")
        LocalDate dueDate
) {
}

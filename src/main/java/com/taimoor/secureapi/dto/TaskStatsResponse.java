package com.taimoor.secureapi.dto;

import com.taimoor.secureapi.model.TaskStatus;
import java.util.Map;

/** Counts of tasks per status, for dashboards. */
public record TaskStatsResponse(
        long total,
        Map<TaskStatus, Long> byStatus
) {
}

package com.taimoor.secureapi.controller;

import com.taimoor.secureapi.dto.PageResponse;
import com.taimoor.secureapi.dto.TaskCreateRequest;
import com.taimoor.secureapi.dto.TaskPatchRequest;
import com.taimoor.secureapi.dto.TaskResponse;
import com.taimoor.secureapi.dto.TaskStatsResponse;
import com.taimoor.secureapi.dto.TaskUpdateRequest;
import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.TaskStatus;
import com.taimoor.secureapi.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Task endpoints, versioned under {@code /api/v1}. Every endpoint requires
 * the {@code X-API-Key} header (see {@code SecurityConfig}) and is covered
 * by the per-key rate limiter.
 */
@RestController
@RequestMapping("/api/v1/tasks")
@Tag(name = "Tasks", description = "Create, read, update and delete tasks")
@SecurityRequirement(name = "ApiKeyAuth")
public class TaskController {

    private final TaskService service;
    private final int maxPageSize;
    private final int defaultPageSize;

    public TaskController(TaskService service,
                          @Value("${app.pagination.max-page-size:100}") int maxPageSize,
                          @Value("${app.pagination.default-page-size:20}") int defaultPageSize) {
        this.service = service;
        this.maxPageSize = maxPageSize;
        this.defaultPageSize = defaultPageSize;
    }

    @GetMapping
    @Operation(summary = "List tasks",
            description = "Paginated list with optional filtering, search and sorting.")
    public PageResponse<TaskResponse> list(
            @Parameter(description = "Filter by status") @RequestParam(name = "status", required = false) TaskStatus status,
            @Parameter(description = "Filter by priority") @RequestParam(name = "priority", required = false) Priority priority,
            @Parameter(description = "Filter by assignee (partial, case-insensitive)") @RequestParam(name = "assignee", required = false) String assignee,
            @Parameter(description = "Search title and description (partial, case-insensitive)") @RequestParam(name = "search", required = false) String search,
            @Parameter(description = "Only tasks due on or before this date (yyyy-MM-dd)") @RequestParam(name = "dueBefore", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore,
            @Parameter(description = "Only tasks due on or after this date (yyyy-MM-dd)") @RequestParam(name = "dueAfter", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueAfter,
            @Parameter(description = "Zero-based page number") @RequestParam(name = "page", defaultValue = "0") int page,
            @Parameter(description = "Page size (max 100)") @RequestParam(name = "size", required = false) Integer size,
            @Parameter(description = "Sort, e.g. createdAt,desc or dueDate,asc") @RequestParam(name = "sort", defaultValue = "createdAt,desc") String sort) {
        int pageSize = size == null ? defaultPageSize : Math.min(Math.max(size, 1), maxPageSize);
        return service.list(status, priority, assignee, search, dueBefore, dueAfter,
                pageable(page, pageSize, sort));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one task by id")
    public TaskResponse getById(@PathVariable("id") Long id) {
        return service.getById(id);
    }

    @PostMapping
    @Operation(summary = "Create a task")
    public ResponseEntity<TaskResponse> create(@Valid @RequestBody TaskCreateRequest request) {
        TaskResponse created = service.create(request);
        return ResponseEntity
                .created(URI.create("/api/v1/tasks/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a task (full update)")
    public TaskResponse update(@PathVariable("id") Long id,
                               @Valid @RequestBody TaskUpdateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a task partially — only the fields sent are changed")
    public TaskResponse patch(@PathVariable("id") Long id,
                              @Valid @RequestBody TaskPatchRequest request) {
        return service.patch(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a task")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    @Operation(summary = "Task counts by status")
    public TaskStatsResponse stats() {
        return service.stats();
    }

    /**
     * Parses {@code sort} params like {@code createdAt,desc}. Only whitelisted
     * properties are accepted, so a typo or an injected field name can never
     * break the query or leak an internal column name.
     */
    private static final java.util.Set<String> SORTABLE = java.util.Set.of(
            "createdAt", "updatedAt", "dueDate", "title", "priority", "status");

    private Pageable pageable(int page, int size, String sort) {
        String[] parts = sort.split(",", 2);
        String property = SORTABLE.contains(parts[0]) ? parts[0] : "createdAt";
        Sort.Direction direction = parts.length > 1 && parts[1].equalsIgnoreCase("asc")
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(Math.max(page, 0), size, Sort.by(direction, property));
    }
}

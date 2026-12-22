package com.taimoor.secureapi.service;

import com.taimoor.secureapi.dto.PageResponse;
import com.taimoor.secureapi.dto.TaskCreateRequest;
import com.taimoor.secureapi.dto.TaskPatchRequest;
import com.taimoor.secureapi.dto.TaskResponse;
import com.taimoor.secureapi.dto.TaskStatsResponse;
import com.taimoor.secureapi.dto.TaskUpdateRequest;
import com.taimoor.secureapi.exception.TaskNotFoundException;
import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.Task;
import com.taimoor.secureapi.model.TaskStatus;
import com.taimoor.secureapi.repository.TaskRepository;
import com.taimoor.secureapi.repository.TaskSpecification;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for tasks. The controller only translates HTTP into calls
 * here; every rule (defaults, not-found, partial updates) lives in this class.
 */
@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public PageResponse<TaskResponse> list(TaskStatus status, Priority priority,
                                           String assignee, String search,
                                           LocalDate dueBefore, LocalDate dueAfter,
                                           Pageable pageable) {
        Specification<Task> spec = TaskSpecification.filterBy(
                status, priority, assignee, search, dueBefore, dueAfter);
        return PageResponse.from(
                repository.findAll(spec, pageable).map(TaskResponse::from));
    }

    public TaskResponse getById(Long id) {
        return TaskResponse.from(findOrThrow(id));
    }

    @Transactional
    public TaskResponse create(TaskCreateRequest request) {
        Task task = new Task(
                request.title(),
                request.description(),
                request.status() == null ? TaskStatus.TODO : request.status(),
                request.priority(),
                request.assignee(),
                request.dueDate());
        return TaskResponse.from(repository.save(task));
    }

    @Transactional
    public TaskResponse update(Long id, TaskUpdateRequest request) {
        Task task = findOrThrow(id);
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setAssignee(request.assignee());
        task.setDueDate(request.dueDate());
        return TaskResponse.from(repository.save(task));
    }

    @Transactional
    public TaskResponse patch(Long id, TaskPatchRequest request) {
        Task task = findOrThrow(id);
        if (request.title() != null) {
            task.setTitle(request.title());
        }
        if (request.description() != null) {
            task.setDescription(request.description());
        }
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.assignee() != null) {
            task.setAssignee(request.assignee());
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }
        return TaskResponse.from(repository.save(task));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    public TaskStatsResponse stats() {
        Map<TaskStatus, Long> byStatus = new EnumMap<>(TaskStatus.class);
        long total = 0;
        for (TaskStatus status : TaskStatus.values()) {
            long count = repository.countByStatus(status);
            byStatus.put(status, count);
            total += count;
        }
        return new TaskStatsResponse(total, byStatus);
    }

    private Task findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }
}

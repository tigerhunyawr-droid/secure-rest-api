package com.taimoor.secureapi.repository;

import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.Task;
import com.taimoor.secureapi.model.TaskStatus;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds one dynamic query from the list endpoint's optional filters.
 * Every filter is optional — callers pass only what the client asked for —
 * so a single endpoint serves pagination, filtering and search.
 */
public final class TaskSpecification {

    private TaskSpecification() {
    }

    public static Specification<Task> filterBy(TaskStatus status,
                                               Priority priority,
                                               String assignee,
                                               String search,
                                               LocalDate dueBefore,
                                               LocalDate dueAfter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (assignee != null && !assignee.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("assignee")),
                        "%" + assignee.toLowerCase() + "%"));
            }
            if (search != null && !search.isBlank()) {
                String like = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("description")), like)));
            }
            if (dueBefore != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dueDate"), dueBefore));
            }
            if (dueAfter != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dueDate"), dueAfter));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}

package com.taimoor.secureapi.repository;

import com.taimoor.secureapi.model.Task;
import com.taimoor.secureapi.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/**
 * Task persistence. {@link JpaSpecificationExecutor} powers the dynamic
 * filtering/search in {@code TaskSpecification} without hand-written queries.
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    long countByStatus(TaskStatus status);
}

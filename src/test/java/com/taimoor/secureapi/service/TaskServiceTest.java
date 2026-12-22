package com.taimoor.secureapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.taimoor.secureapi.dto.TaskCreateRequest;
import com.taimoor.secureapi.dto.TaskPatchRequest;
import com.taimoor.secureapi.dto.TaskResponse;
import com.taimoor.secureapi.dto.TaskUpdateRequest;
import com.taimoor.secureapi.exception.TaskNotFoundException;
import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.TaskStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

/** Service-level tests against the real (H2) repository. */
@SpringBootTest
@Transactional
class TaskServiceTest {

    @Autowired
    private TaskService service;

    @Test
    void createDefaultsStatusToTodoWhenOmitted() {
        TaskResponse created = service.create(new TaskCreateRequest(
                "Write README", "Document the API", null,
                Priority.HIGH, "Taimoor", LocalDate.now().plusDays(3)));

        assertThat(created.id()).isNotNull();
        assertThat(created.status()).isEqualTo(TaskStatus.TODO);
        assertThat(created.title()).isEqualTo("Write README");
        assertThat(created.createdAt()).isNotNull();
    }

    @Test
    void listFiltersByStatusAndSearchesTitleAndDescription() {
        service.create(new TaskCreateRequest("Fix login bug", "JWT expiry edge case",
                TaskStatus.IN_PROGRESS, Priority.URGENT, "Taimoor", null));
        service.create(new TaskCreateRequest("Write docs", "README for the API",
                TaskStatus.TODO, Priority.LOW, "Anas", null));
        service.create(new TaskCreateRequest("Fix logout bug", "Session cleanup",
                TaskStatus.DONE, Priority.MEDIUM, "Noor", null));

        var inProgress = service.list(TaskStatus.IN_PROGRESS, null, null, null,
                null, null, PageRequest.of(0, 10));
        assertThat(inProgress.content()).hasSize(1);
        assertThat(inProgress.content().get(0).title()).isEqualTo("Fix login bug");

        var search = service.list(null, null, null, "bug",
                null, null, PageRequest.of(0, 10));
        assertThat(search.totalElements()).isEqualTo(2);

        var byAssignee = service.list(null, null, "taimoor", null,
                null, null, PageRequest.of(0, 10));
        assertThat(byAssignee.totalElements()).isEqualTo(1);
    }

    @Test
    void listFiltersByDueDateRange() {
        service.create(new TaskCreateRequest("Due soon", null,
                TaskStatus.TODO, Priority.MEDIUM, null, LocalDate.now().plusDays(2)));
        service.create(new TaskCreateRequest("Due later", null,
                TaskStatus.TODO, Priority.MEDIUM, null, LocalDate.now().plusDays(30)));

        var dueSoon = service.list(null, null, null, null,
                LocalDate.now().plusDays(7), null, PageRequest.of(0, 10));
        assertThat(dueSoon.totalElements()).isEqualTo(1);
        assertThat(dueSoon.content().get(0).title()).isEqualTo("Due soon");
    }

    @Test
    void patchChangesOnlyTheFieldsSent() {
        TaskResponse created = service.create(new TaskCreateRequest(
                "Original title", "Original description",
                TaskStatus.TODO, Priority.LOW, "Taimoor", null));

        TaskResponse patched = service.patch(created.id(), new TaskPatchRequest(
                null, null, TaskStatus.DONE, null, null, null));

        assertThat(patched.title()).isEqualTo("Original title");
        assertThat(patched.description()).isEqualTo("Original description");
        assertThat(patched.status()).isEqualTo(TaskStatus.DONE);
        assertThat(patched.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void updateReplacesEveryField() {
        TaskResponse created = service.create(new TaskCreateRequest(
                "Old", "Old description",
                TaskStatus.TODO, Priority.LOW, "Taimoor", null));

        TaskResponse updated = service.update(created.id(), new TaskUpdateRequest(
                "New", "New description",
                TaskStatus.IN_PROGRESS, Priority.HIGH, "Anas", LocalDate.now().plusDays(5)));

        assertThat(updated.title()).isEqualTo("New");
        assertThat(updated.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(updated.assignee()).isEqualTo("Anas");
    }

    @Test
    void deleteThenGetThrowsNotFound() {
        TaskResponse created = service.create(new TaskCreateRequest(
                "Temporary", null, TaskStatus.TODO, Priority.LOW, null, null));

        service.delete(created.id());

        assertThatThrownBy(() -> service.getById(created.id()))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void getMissingTaskThrowsNotFound() {
        assertThatThrownBy(() -> service.getById(999_999L))
                .isInstanceOf(TaskNotFoundException.class);
    }

    @Test
    void statsCountsByStatus() {
        service.create(new TaskCreateRequest("One", null,
                TaskStatus.TODO, Priority.LOW, null, null));
        service.create(new TaskCreateRequest("Two", null,
                TaskStatus.TODO, Priority.LOW, null, null));
        service.create(new TaskCreateRequest("Three", null,
                TaskStatus.DONE, Priority.LOW, null, null));

        var stats = service.stats();
        assertThat(stats.total()).isEqualTo(3);
        assertThat(stats.byStatus().get(TaskStatus.TODO)).isEqualTo(2);
        assertThat(stats.byStatus().get(TaskStatus.DONE)).isEqualTo(1);
        assertThat(stats.byStatus().get(TaskStatus.IN_PROGRESS)).isEqualTo(0);
    }
}

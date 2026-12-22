package com.taimoor.secureapi.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taimoor.secureapi.model.Priority;
import com.taimoor.secureapi.model.Task;
import com.taimoor.secureapi.model.TaskStatus;
import com.taimoor.secureapi.repository.TaskRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** End-to-end HTTP tests: auth, validation, pagination, errors, tracing. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskControllerTest {

    private static final String API_KEY = "dev-secret-key-change-me";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository repository;

    @BeforeEach
    void seed() {
        repository.save(new Task("Fix login bug", "JWT expiry edge case",
                TaskStatus.IN_PROGRESS, Priority.URGENT, "Taimoor", LocalDate.now().plusDays(2)));
        repository.save(new Task("Write docs", "README for the API",
                TaskStatus.TODO, Priority.LOW, "Anas", null));
    }

    @Test
    void listReturnsPaginatedTasks() throws Exception {
        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    void listSupportsPaginationAndFiltering() throws Exception {
        mockMvc.perform(get("/api/v1/tasks")
                        .param("status", "TODO")
                        .param("size", "1")
                        .param("page", "0")
                        .header("X-API-Key", API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Write docs"))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Ship v1","description":"First release",
                                 "status":"TODO","priority":"HIGH",
                                 "assignee":"Taimoor","dueDate":"2030-01-15"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title").value("Ship v1"))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void createWithInvalidBodyReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/tasks")
                        .header("X-API-Key", API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","priority":"HIGH",
                                 "dueDate":"2020-01-01"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.dueDate").exists());
    }

    @Test
    void getMissingTaskReturns404ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/tasks/999999")
                        .header("X-API-Key", API_KEY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Task not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void missingApiKeyReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void wrongApiKeyReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-API-Key", "not-the-key"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteReturns204AndTaskIsGone() throws Exception {
        Long id = repository.findAll().get(0).getId();

        mockMvc.perform(delete("/api/v1/tasks/" + id)
                        .header("X-API-Key", API_KEY))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tasks/" + id)
                        .header("X-API-Key", API_KEY))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void clientSuppliedRequestIdIsEchoed() throws Exception {
        mockMvc.perform(get("/api/v1/tasks")
                        .header("X-API-Key", API_KEY)
                        .header("X-Request-Id", "test-trace-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "test-trace-123"));
    }
}

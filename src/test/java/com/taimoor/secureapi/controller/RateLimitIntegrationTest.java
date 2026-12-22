package com.taimoor.secureapi.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Proves the rate limiter end to end. Runs in its own Spring context with a
 * tiny quota (5 requests/minute) so the test stays fast and isolated from
 * the other controller tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.rate-limit.capacity=5",
        "app.rate-limit.refill-per-minute=5"
})
class RateLimitIntegrationTest {

    private static final String API_KEY = "dev-secret-key-change-me";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sixthRequestWithinAMinuteIsRejectedWith429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get("/api/v1/tasks").header("X-API-Key", API_KEY))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/v1/tasks").header("X-API-Key", API_KEY))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}

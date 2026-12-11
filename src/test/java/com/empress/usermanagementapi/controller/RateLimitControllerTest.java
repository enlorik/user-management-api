package com.empress.usermanagementapi.controller;

import com.empress.usermanagementapi.service.RateLimitTrackingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for RateLimitController.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb",
    "spring.datasource.driverClassName=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.mail.host=localhost",
    "spring.mail.port=3025"
})
class RateLimitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RateLimitTrackingService rateLimitTrackingService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetStats_WithAdminRole_ReturnsSuccess() throws Exception {
        when(rateLimitTrackingService.countTripsSince(any(Instant.class))).thenReturn(3L);
        when(rateLimitTrackingService.countTripsByEndpointSince(any(Instant.class)))
                .thenReturn(Map.of("/login", 2L, "/register", 1L));

        mockMvc.perform(get("/api/v1/rate-limits/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trips24h").value(3))
                .andExpect(jsonPath("$.windowHours").value(24))
                .andExpect(jsonPath("$.byEndpoint./login").value(2))
                .andExpect(jsonPath("$.byEndpoint./register").value(1));
    }

    @Test
    @WithMockUser(roles = "USER")
    void testGetStats_WithUserRole_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/rate-limits/stats"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testGetStats_WithoutAuthentication_RedirectsToLogin() throws Exception {
        mockMvc.perform(get("/api/v1/rate-limits/stats"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "http://localhost/login"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void testGetStats_WithNoTrips_ReturnsZero() throws Exception {
        when(rateLimitTrackingService.countTripsSince(any(Instant.class))).thenReturn(0L);
        when(rateLimitTrackingService.countTripsByEndpointSince(any(Instant.class))).thenReturn(Map.of());

        mockMvc.perform(get("/api/v1/rate-limits/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trips24h").value(0))
                .andExpect(jsonPath("$.byEndpoint").isEmpty());
    }
}

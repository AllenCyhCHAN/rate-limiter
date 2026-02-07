package com.ratelimiter.controller;

import com.ratelimiter.dto.RateLimitResult;
import com.ratelimiter.service.RateLimiterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ApiController.class)
class ApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setUp() {
        RateLimitResult allowedResult = RateLimitResult.builder()
                .allowed(true)
                .remainingPermits(9)
                .totalPermits(10)
                .build();

        when(rateLimiterService.getRateLimitInfo(anyString(), anyString()))
                .thenReturn(allowedResult);
    }

    @Test
    void testPublicEndpoint_Success() throws Exception {
        mockMvc.perform(get("/api/public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Public endpoint accessed successfully"));
    }

    @Test
    void testPremiumEndpoint_Success() throws Exception {
        mockMvc.perform(get("/api/premium"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Premium endpoint accessed successfully"));
    }

    @Test
    void testAdminEndpoint_Success() throws Exception {
        mockMvc.perform(get("/api/admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Admin endpoint accessed successfully"));
    }

    @Test
    void testStatusEndpoint() throws Exception {
        mockMvc.perform(get("/api/status?endpoint=public"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Rate limit status for endpoint: public"));
    }

    @Test
    void testHealthEndpoint() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}

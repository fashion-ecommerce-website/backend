package com.spring.fit.backend.report.controller;

import com.spring.fit.backend.report.service.DailyReportService;
import com.spring.fit.backend.report.service.DashboardService;
import com.spring.fit.backend.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DailyReportService dailyReportService;

    @MockitoBean
    private DashboardService dashboardService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void sendDailyReport_ValidEmail_ShouldReturnSuccess() throws Exception {
        // Given
        String email = "test@example.com";
        doNothing().when(dailyReportService).sendDailyReport(anyString());

        // When & Then
        mockMvc.perform(post("/api/reports/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isOk());

        verify(dailyReportService).sendDailyReport(email);
    }

    @Test
    void sendDailyReport_InvalidEmail_ShouldReturnBadRequest() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/reports/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid-email\"}"))
                .andExpect(status().isBadRequest());
    }
}

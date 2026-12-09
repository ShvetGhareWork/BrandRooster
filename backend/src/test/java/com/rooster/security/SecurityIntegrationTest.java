package com.rooster.security;

import com.rooster.controller.ApiExceptionHandler;
import com.rooster.controller.RosterController;
import com.rooster.controller.SetupController;
import com.rooster.dto.RosterDtos.RosterSummaryDto;
import com.rooster.engine.model.RosterStatus;
import com.rooster.service.RosterService;
import com.rooster.service.SetupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {RosterController.class, SetupController.class, AuthController.class})
@Import({SecurityConfig.class, RateLimitFilter.class, ApiExceptionHandler.class})
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RosterService rosterService;

    @MockitoBean
    private SetupService setupService;

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/rosters/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":2026,\"month\":12}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "EMPLOYEE")
    void employeeCannotGenerateRosterOrCreateEmployees() throws Exception {
        mockMvc.perform(post("/api/rosters/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":2026,\"month\":12}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"t@rooster.io\",\"role\":\"Spec\",\"active\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "POD_LEAD")
    void podLeadCanEditEntriesButCannotGenerateRoster() throws Exception {
        mockMvc.perform(post("/api/rosters/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":2026,\"month\":12}"))
                .andExpect(status().isForbidden());

        when(rosterService.editEntry(eq(1L), any())).thenReturn(List.of());
        mockMvc.perform(put("/api/rosters/1/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeeId\":1,\"date\":\"2026-12-10\",\"status\":\"WORKING\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "OPS_MANAGER")
    void opsManagerCanGenerateRoster() throws Exception {
        when(rosterService.generateRoster(2026, 12))
                .thenReturn(new RosterSummaryDto(1L, 2026, 12, RosterStatus.DRAFT, OffsetDateTime.now(), null, 0, 0));

        mockMvc.perform(post("/api/rosters/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":2026,\"month\":12}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void demoTokenEndpointIssuesSignedJwt() throws Exception {
        mockMvc.perform(post("/api/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"manager@roosterops.io\",\"role\":\"OPS_MANAGER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}

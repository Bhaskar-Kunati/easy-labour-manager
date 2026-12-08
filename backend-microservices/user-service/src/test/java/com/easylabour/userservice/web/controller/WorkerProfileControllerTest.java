package com.easylabour.userservice.web.controller;

import com.easylabour.userservice.application.service.WorkerService;
import com.easylabour.userservice.config.SecurityConfig;
import com.easylabour.userservice.domain.model.WorkerProfile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkerController.class)
@Import(SecurityConfig.class)
class WorkerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WorkerService workerService;

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testGetProfileSuccess() throws Exception {
        WorkerProfile profile = WorkerProfile.builder()
                .id(1L)
                .userId("user-1")
                .fullName("John Worker")
                .experienceYears(4)
                .workingRadius(12)
                .build();

        when(workerService.getProfileByUserId("user-1")).thenReturn(profile);

        mockMvc.perform(get("/api/v1/workers/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("John Worker"))
                .andExpect(jsonPath("$.experienceYears").value(4));
    }

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testUpdateProfileSuccess() throws Exception {
        WorkerProfile updatedProfile = WorkerProfile.builder()
                .id(1L)
                .userId("user-1")
                .fullName("John Updated")
                .experienceYears(5)
                .workingRadius(15)
                .build();

        when(workerService.updateProfile(eq("user-1"), any(WorkerProfile.class))).thenReturn(updatedProfile);

        mockMvc.perform(put("/api/v1/workers/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatedProfile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("John Updated"))
                .andExpect(jsonPath("$.experienceYears").value(5));
    }

    @Test
    @WithMockUser(username = "cust-1", roles = {"CUSTOMER"})
    void testCustomerAccessDenied() throws Exception {
        mockMvc.perform(get("/api/v1/workers/profile"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testUnauthenticatedGetProfile() throws Exception {
        mockMvc.perform(get("/api/v1/workers/profile"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testUnauthenticatedPutProfile() throws Exception {
        WorkerProfile profile = WorkerProfile.builder().fullName("Test").build();
        mockMvc.perform(put("/api/v1/workers/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(profile)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "cust-1", roles = {"CUSTOMER"})
    void testCustomerPutProfileDenied() throws Exception {
        WorkerProfile profile = WorkerProfile.builder().fullName("Test").build();

        mockMvc.perform(put("/api/v1/workers/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(profile)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testInvalidProfileDataRejected() throws Exception {
        WorkerProfile profile = WorkerProfile.builder().fullName("Test").build();

        when(workerService.updateProfile(eq("user-1"), any(WorkerProfile.class)))
                .thenThrow(new IllegalArgumentException("Invalid profile data"));

        mockMvc.perform(put("/api/v1/workers/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(profile)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid profile data"));
    }
}

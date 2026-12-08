package com.easylabour.userservice.web.controller;

import com.easylabour.userservice.application.service.WorkerService;
import com.easylabour.userservice.config.SecurityConfig;
import com.easylabour.userservice.domain.model.WorkerProfile;
import com.easylabour.userservice.domain.model.WorkerSkill;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkerController.class)
@Import(SecurityConfig.class)
class WorkerSkillControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WorkerService workerService;

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testAddSkillSuccess() throws Exception {
        WorkerProfile worker = WorkerProfile.builder().id(1L).userId("user-1").build();
        WorkerSkill skill = WorkerSkill.builder().id(10L).worker(worker).serviceId(100L).build();

        when(workerService.addSkill(eq("user-1"), eq(100L))).thenReturn(skill);

        mockMvc.perform(post("/api/v1/workers/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(skill)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.serviceId").value(100));
    }

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testRemoveSkillSuccess() throws Exception {
        org.mockito.Mockito.doNothing().when(workerService).removeSkill(eq("user-1"), eq(10L));

        mockMvc.perform(delete("/api/v1/workers/skills/10"))
                .andExpect(status().isOk());
    }

    @Test
    void testUnauthenticatedAddSkill() throws Exception {
        WorkerSkill skill = WorkerSkill.builder().serviceId(100L).build();
        mockMvc.perform(post("/api/v1/workers/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(skill)))
                .andExpect(status().isForbidden());
    }

    @Test
    void testUnauthenticatedRemoveSkill() throws Exception {
        mockMvc.perform(delete("/api/v1/workers/skills/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "cust-1", roles = {"CUSTOMER"})
    void testCustomerRemoveSkillDenied() throws Exception {
        mockMvc.perform(delete("/api/v1/workers/skills/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testCrossWorkerRemoveSkillDenied() throws Exception {
        org.mockito.Mockito.doThrow(new AccessDeniedException("Worker does not own this skill"))
                .when(workerService).removeSkill(eq("user-1"), eq(10L));

        mockMvc.perform(delete("/api/v1/workers/skills/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testDuplicateSkillRejected() throws Exception {
        WorkerSkill skill = WorkerSkill.builder().serviceId(100L).build();

        when(workerService.addSkill(eq("user-1"), eq(100L)))
                .thenThrow(new IllegalStateException("Worker already has this skill"));

        mockMvc.perform(post("/api/v1/workers/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(skill)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Worker already has this skill"));
    }

    @Test
    @WithMockUser(username = "user-1", roles = {"WORKER"})
    void testInvalidCatalogServiceRejected() throws Exception {
        WorkerSkill skill = WorkerSkill.builder().serviceId(999L).build();

        when(workerService.addSkill(eq("user-1"), eq(999L)))
                .thenThrow(new IllegalArgumentException("Catalog skill/service not found"));

        mockMvc.perform(post("/api/v1/workers/skills")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(skill)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Catalog skill/service not found"));
    }
}

package com.easylabour.userservice.web.controller;

import com.easylabour.userservice.application.service.CustomerService;
import com.easylabour.userservice.config.SecurityConfig;
import com.easylabour.userservice.domain.model.CustomerProfile;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import(SecurityConfig.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CustomerService customerService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "user-123")
    void testGetMeSuccess() throws Exception {
        CustomerProfile profile = CustomerProfile.builder()
                .id(1L)
                .userId("user-123")
                .fullName("Test Customer")
                .email("test@example.com")
                .gender("Male")
                .build();

        Mockito.when(customerService.getCustomerProfile("user-123")).thenReturn(profile);

        mockMvc.perform(get("/api/v1/customers/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Test Customer"))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    @WithMockUser(username = "user-123")
    void testUpdateMeSuccess() throws Exception {
        CustomerProfile profile = CustomerProfile.builder()
                .id(1L)
                .userId("user-123")
                .fullName("Updated Name")
                .email("updated@example.com")
                .gender("Female")
                .build();

        Mockito.when(customerService.updateCustomerProfile(eq("user-123"), any(CustomerProfile.class))).thenReturn(profile);

        mockMvc.perform(put("/api/v1/customers/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(profile)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Name"))
                .andExpect(jsonPath("$.email").value("updated@example.com"));
    }

    @Test
    void testGetMeUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/customers/me"))
                .andExpect(status().isForbidden());
    }
}

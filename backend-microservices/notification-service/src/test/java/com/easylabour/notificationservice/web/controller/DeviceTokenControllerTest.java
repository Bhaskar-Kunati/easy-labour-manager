package com.easylabour.notificationservice.web.controller;

import com.easylabour.notificationservice.domain.model.DeviceToken;
import com.easylabour.notificationservice.domain.repository.DeviceTokenRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DeviceTokenControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DeviceTokenRepository deviceTokenRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "+1234567890")
    void testRegisterNewToken() throws Exception {
        DeviceTokenController.TokenRequest request = new DeviceTokenController.TokenRequest();
        request.setToken("fcm-token-12345");
        request.setDeviceType("ANDROID");

        Mockito.when(deviceTokenRepository.findByToken("fcm-token-12345")).thenReturn(Optional.empty());
        Mockito.when(deviceTokenRepository.save(any(DeviceToken.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/v1/notifications/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        Mockito.verify(deviceTokenRepository).save(any(DeviceToken.class));
    }

    @Test
    @WithMockUser(username = "+1234567890")
    void testRegisterExistingToken() throws Exception {
        DeviceTokenController.TokenRequest request = new DeviceTokenController.TokenRequest();
        request.setToken("fcm-token-12345");
        request.setDeviceType("ANDROID");

        DeviceToken existing = DeviceToken.builder()
                .id(1L)
                .userId("+0987654321")
                .token("fcm-token-12345")
                .deviceType("ANDROID")
                .build();

        Mockito.when(deviceTokenRepository.findByToken("fcm-token-12345")).thenReturn(Optional.of(existing));
        Mockito.when(deviceTokenRepository.save(any(DeviceToken.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/v1/notifications/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        Mockito.verify(deviceTokenRepository).save(any(DeviceToken.class));
    }

    @Test
    @WithMockUser(username = "+1234567890")
    void testDeleteToken() throws Exception {
        Mockito.doNothing().when(deviceTokenRepository).deleteByToken("fcm-token-12345");

        mockMvc.perform(delete("/api/v1/notifications/tokens/fcm-token-12345"))
                .andExpect(status().isNoContent());

        Mockito.verify(deviceTokenRepository).deleteByToken("fcm-token-12345");
    }

    @Test
    void testRegisterTokenUnauthorized() throws Exception {
        DeviceTokenController.TokenRequest request = new DeviceTokenController.TokenRequest();
        request.setToken("fcm-token-12345");

        mockMvc.perform(post("/api/v1/notifications/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }
}

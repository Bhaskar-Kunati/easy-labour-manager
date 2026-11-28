package com.easylabour.notificationservice.web.controller;

import com.easylabour.notificationservice.domain.Announcement;
import com.easylabour.notificationservice.domain.model.DeviceToken;
import com.easylabour.notificationservice.infrastructure.persistence.AnnouncementRepository;
import com.easylabour.notificationservice.domain.repository.DeviceTokenRepository;
import com.easylabour.notificationservice.domain.repository.NotificationRepository;
import com.easylabour.notificationservice.infrastructure.fcm.FcmClient;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AdminAnnouncementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnnouncementRepository announcementRepository;

    @MockBean
    private DeviceTokenRepository deviceTokenRepository;

    @MockBean
    private NotificationRepository notificationRepository;

    @MockBean
    private FcmClient fcmClient;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin_user")
    void testCreateAnnouncementSuccess() throws Exception {
        AdminAnnouncementController.AnnouncementRequest request = new AdminAnnouncementController.AnnouncementRequest();
        request.setTitle("Special Promo");
        request.setMessage("50% off on all labour bookings!");
        request.setTargetGroup("ALL");

        Announcement savedAnnouncement = Announcement.builder()
                .id(1L)
                .adminId("admin_user")
                .title("Special Promo")
                .message("50% off on all labour bookings!")
                .targetGroup("ALL")
                .build();

        Mockito.when(announcementRepository.save(any(Announcement.class))).thenReturn(savedAnnouncement);
        Mockito.when(deviceTokenRepository.findAll()).thenReturn(List.of(
                DeviceToken.builder().id(1L).userId("+1234567890").token("token1").build()
        ));

        mockMvc.perform(post("/api/v1/admin/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Special Promo"))
                .andExpect(jsonPath("$.targetGroup").value("ALL"));

        Mockito.verify(announcementRepository).save(any(Announcement.class));
        Mockito.verify(notificationRepository).save(any());
        Mockito.verify(fcmClient).sendPushNotification(any(), any(), any());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER", username = "+1234567890")
    void testCreateAnnouncementForbiddenForNonAdmin() throws Exception {
        AdminAnnouncementController.AnnouncementRequest request = new AdminAnnouncementController.AnnouncementRequest();
        request.setTitle("Special Promo");
        request.setMessage("50% off on all labour bookings!");
        request.setTargetGroup("ALL");

        mockMvc.perform(post("/api/v1/admin/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN", username = "admin_user")
    void testCreateAnnouncementInvalidTargetGroup() throws Exception {
        AdminAnnouncementController.AnnouncementRequest request = new AdminAnnouncementController.AnnouncementRequest();
        request.setTitle("Special Promo");
        request.setMessage("50% off");
        request.setTargetGroup("UNKNOWN");

        mockMvc.perform(post("/api/v1/admin/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}

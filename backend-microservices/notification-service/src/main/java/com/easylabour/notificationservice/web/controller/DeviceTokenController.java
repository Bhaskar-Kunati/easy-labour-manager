package com.easylabour.notificationservice.web.controller;

import com.easylabour.notificationservice.domain.model.DeviceToken;
import com.easylabour.notificationservice.domain.repository.DeviceTokenRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/notifications/tokens")
@RequiredArgsConstructor
public class DeviceTokenController {

    private final DeviceTokenRepository deviceTokenRepository;

    @PostMapping
    @Transactional
    public ResponseEntity<Void> registerToken(@RequestBody TokenRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        if (request.getToken() == null || request.getToken().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        Optional<DeviceToken> existing = deviceTokenRepository.findByToken(request.getToken());
        if (existing.isPresent()) {
            DeviceToken dt = existing.get();
            dt.setUserId(userId);
            dt.setDeviceType(request.getDeviceType());
            deviceTokenRepository.save(dt);
        } else {
            DeviceToken dt = DeviceToken.builder()
                    .userId(userId)
                    .token(request.getToken())
                    .deviceType(request.getDeviceType() != null ? request.getDeviceType() : "ANDROID")
                    .build();
            deviceTokenRepository.save(dt);
        }

        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{token}")
    @Transactional
    public ResponseEntity<Void> deleteToken(@PathVariable String token) {
        deviceTokenRepository.deleteByToken(token);
        return ResponseEntity.noContent().build();
    }

    @Data
    public static class TokenRequest {
        private String token;
        private String deviceType;
    }
}

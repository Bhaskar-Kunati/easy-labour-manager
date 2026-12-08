package com.easylabour.userservice.application.service;

import com.easylabour.userservice.domain.model.*;
import com.easylabour.userservice.domain.repository.WorkerProfileRepository;
import com.easylabour.userservice.domain.repository.WorkerSkillRepository;
import com.easylabour.userservice.infrastructure.persistence.JpaSkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkerService {
    private final WorkerProfileRepository workerProfileRepository;
    private final WorkerSkillRepository workerSkillRepository;
    private final JpaSkillRepository skillRepository;

    @Transactional(readOnly = true)
    public WorkerProfile getProfileByUserId(String userId) {
        return workerProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Worker profile not found"));
    }

    @Transactional
    public WorkerProfile updateProfile(String userId, WorkerProfile profileInput) {
        WorkerProfile worker = workerProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Worker profile not found"));

        if (profileInput.getFullName() != null) {
            worker.setFullName(profileInput.getFullName());
        }
        if (profileInput.getProfileImage() != null) {
            worker.setProfileImage(profileInput.getProfileImage());
        }
        if (profileInput.getExperienceYears() != null) {
            worker.setExperienceYears(profileInput.getExperienceYears());
        }
        if (profileInput.getWorkingRadius() != null) {
            worker.setWorkingRadius(profileInput.getWorkingRadius());
        }

        return workerProfileRepository.save(worker);
    }

    @Transactional
    public WorkerSkill addSkill(String userId, Long serviceId) {
        if (serviceId == null) {
            throw new IllegalArgumentException("Service ID is required");
        }
        if (!skillRepository.existsById(serviceId)) {
            throw new IllegalArgumentException("Catalog skill/service not found");
        }

        WorkerProfile worker = workerProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Worker profile not found"));

        boolean exists = workerSkillRepository.findByWorkerId(worker.getId()).stream()
            .anyMatch(ws -> ws.getServiceId().equals(serviceId));
        if (exists) {
            throw new IllegalStateException("Worker already has this skill");
        }

        WorkerSkill skill = WorkerSkill.builder()
            .worker(worker)
            .serviceId(serviceId)
            .status("ACTIVE")
            .build();

        return workerSkillRepository.save(skill);
    }

    @Transactional
    public void removeSkill(String userId, Long skillId) {
        WorkerProfile worker = workerProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Worker profile not found"));

        WorkerSkill skill = workerSkillRepository.findById(skillId)
            .orElseThrow(() -> new RuntimeException("Worker skill not found"));

        if (!skill.getWorker().getId().equals(worker.getId())) {
            throw new AccessDeniedException("Worker does not own this skill");
        }

        workerSkillRepository.delete(skill);
    }

    @Transactional
    public WorkerProfile updateAvailability(String userId, WorkerAvailability availability) {
        WorkerProfile worker = workerProfileRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Worker profile not found"));
        
        if (availability == WorkerAvailability.AVAILABLE) {
            if (worker.getVerificationStatus() != WorkerVerificationStatus.APPROVED) {
                throw new RuntimeException("Worker not verified");
            }
        }
        
        worker.setAvailabilityStatus(availability);
        return workerProfileRepository.save(worker);
    }

    @Transactional
    public void incrementCompletedJobs(String userId) {
        WorkerProfile worker = workerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Worker profile not found"));
        int currentJobs = worker.getTotalJobs() != null ? worker.getTotalJobs() : 0;
        worker.setTotalJobs(currentJobs + 1);
        workerProfileRepository.save(worker);
    }

    @Transactional
    public void updateWorkerRating(String userId, Integer newRating) {
        WorkerProfile worker = workerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Worker profile not found"));
        int currentCount = worker.getReviewCount() != null ? worker.getReviewCount() : 0;
        double currentRating = worker.getRating() != null ? worker.getRating() : 0.0;

        double newAverage = ((currentRating * currentCount) + newRating) / (currentCount + 1);

        worker.setReviewCount(currentCount + 1);
        worker.setRating(newAverage);
        workerProfileRepository.save(worker);
    }
}

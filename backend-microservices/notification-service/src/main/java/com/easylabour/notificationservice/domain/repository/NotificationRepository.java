package com.easylabour.notificationservice.domain.repository;

import com.easylabour.notificationservice.domain.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);
    Long countByUserIdAndIsReadFalse(String userId);
    
    @Query("SELECT n FROM Notification n WHERE n.referenceId = :referenceId AND n.notificationType = :notificationType")
    Optional<Notification> findByReferenceIdAndNotificationType(@Param("referenceId") String referenceId, @Param("notificationType") String notificationType);

    @Query("SELECT n FROM Notification n WHERE n.referenceId = :referenceId")
    List<Notification> findByReferenceId(@Param("referenceId") String referenceId);
}

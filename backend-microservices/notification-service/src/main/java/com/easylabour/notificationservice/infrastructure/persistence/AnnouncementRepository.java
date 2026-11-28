package com.easylabour.notificationservice.infrastructure.persistence;

import com.easylabour.notificationservice.domain.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
}

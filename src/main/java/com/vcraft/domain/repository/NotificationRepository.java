package com.vcraft.domain.repository;

import com.vcraft.domain.model.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {
    Notification save(Notification notification);
    Optional<Notification> findById(UUID id);
    List<Notification> findByUserId(UUID userId, int page, int limit);
    long countByUserId(UUID userId);
    long countUnreadByUserId(UUID userId);
    void markAllAsRead(UUID userId);
}

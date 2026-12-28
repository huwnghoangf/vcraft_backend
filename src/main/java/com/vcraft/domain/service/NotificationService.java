package com.vcraft.domain.service;

import com.vcraft.domain.exception.NotFoundException;
import com.vcraft.domain.model.Caller;
import com.vcraft.domain.model.Notification;
import com.vcraft.domain.repository.NotificationRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification notify(UUID userId,
                               String title,
                               String message,
                               String type,
                               UUID referenceId,
                               String link) {
        if (userId == null) return null;
        Notification n = new Notification(
                UUID.randomUUID(),
                userId,
                title,
                message,
                type != null ? type : "SYSTEM",
                referenceId,
                link,
                false,
                Instant.now()
        );
        return notificationRepository.save(n);
    }

    public List<Notification> getMyNotifications(Caller caller, int page, int limit) {
        UUID userId = caller.requireUserId();
        return notificationRepository.findByUserId(userId, page, limit);
    }

    public long countMyNotifications(Caller caller) {
        return notificationRepository.countByUserId(caller.requireUserId());
    }

    public long countUnread(Caller caller) {
        return notificationRepository.countUnreadByUserId(caller.requireUserId());
    }

    public Notification markAsRead(Caller caller, UUID notificationId) {
        UUID userId = caller.requireUserId();
        Notification current = notificationRepository.findById(notificationId)
                .filter(n -> n.userId().equals(userId))
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo"));
        if (current.read()) return current;
        Notification updated = new Notification(
                current.id(),
                current.userId(),
                current.title(),
                current.message(),
                current.type(),
                current.referenceId(),
                current.link(),
                true,
                current.createdAt()
        );
        return notificationRepository.save(updated);
    }

    public void markAllAsRead(Caller caller) {
        notificationRepository.markAllAsRead(caller.requireUserId());
    }
}

package com.vcraft.infrastructure.adapter;

import com.vcraft.domain.model.Notification;
import com.vcraft.domain.repository.NotificationRepository;
import com.vcraft.infrastructure.entity.NotificationEntity;
import com.vcraft.infrastructure.repository.NotificationJpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

@Component
public class NotificationRepositoryAdapter implements NotificationRepository {

    private final NotificationJpaRepository jpaRepository;

    public NotificationRepositoryAdapter(NotificationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Notification save(Notification notification) {
        NotificationEntity entity = new NotificationEntity(
                notification.id(),
                notification.userId(),
                notification.title(),
                notification.message(),
                notification.type(),
                notification.referenceId(),
                notification.link(),
                notification.read(),
                notification.createdAt()
        );
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<Notification> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Notification> findByUserId(UUID userId, int page, int limit) {
        var pageable = PageRequest.of(Math.max(0, page - 1), Math.max(1, limit));
        return jpaRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)
                .getContent().stream().map(this::toDomain).toList();
    }

    @Override
    public long countByUserId(UUID userId) {
        return jpaRepository.countByUserId(userId);
    }

    @Override
    public long countUnreadByUserId(UUID userId) {
        return jpaRepository.countByUserIdAndReadFalse(userId);
    }

    @Override
    public void markAllAsRead(UUID userId) {
        jpaRepository.markAllAsRead(userId);
    }

    private Notification toDomain(NotificationEntity e) {
        return new Notification(
                e.getId(),
                e.getUserId(),
                e.getTitle(),
                e.getMessage(),
                e.getType(),
                e.getReferenceId(),
                e.getLink(),
                e.isRead(),
                e.getCreatedAt()
        );
    }
}

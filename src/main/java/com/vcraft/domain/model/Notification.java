package com.vcraft.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Notification(
        UUID id,
        UUID userId,
        String title,
        String message,
        String type,
        UUID referenceId,
        String link,
        boolean read,
        Instant createdAt
) {}

package com.vcraft.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record QuoteRequest(
        UUID id,
        UUID buyerId,
        UUID categoryId,
        String title,
        String description,
        int quantity,
        String unit,
        Instant deadline,
        QuoteStatus status,
        List<UUID> targetArtisanIds,
        String deliveryNote,
        List<String> deliveryImages,
        UUID acceptedBidId,
        int version,
        Instant createdAt,
        Instant updatedAt
) {
    public QuoteRequest withStatus(QuoteStatus newStatus) {
        return new QuoteRequest(
                id, buyerId, categoryId, title, description, quantity, unit, deadline,
                newStatus, targetArtisanIds, deliveryNote, deliveryImages, acceptedBidId,
                version + 1, createdAt, Instant.now()
        );
    }

    public boolean isDraft() {
        return status == QuoteStatus.DRAFT;
    }

    public boolean canBeSubmitted() {
        return status == QuoteStatus.DRAFT;
    }

    public boolean canReceiveBids() {
        return status == QuoteStatus.SENT || status == QuoteStatus.BIDDING;
    }
}

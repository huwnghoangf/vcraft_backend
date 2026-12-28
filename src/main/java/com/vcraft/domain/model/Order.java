package com.vcraft.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Order(
        UUID id,
        UUID buyerId,
        String shippingAddress,
        String paymentMethod,
        String note,
        OrderStatus status,
        BigDecimal totalAmount,
        String cancelReason,
        List<OrderItem> items,
        Instant createdAt,
        Instant updatedAt,
        UUID batchId
) {
    public Order withStatus(OrderStatus newStatus) {
        return new Order(id, buyerId, shippingAddress, paymentMethod, note, newStatus,
                totalAmount, cancelReason, items, createdAt, Instant.now(), batchId);
    }
}

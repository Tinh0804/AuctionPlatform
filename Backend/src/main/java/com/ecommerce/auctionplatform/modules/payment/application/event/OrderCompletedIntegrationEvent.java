package com.ecommerce.auctionplatform.modules.payment.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderCompletedIntegrationEvent(
        UUID eventId,
        UUID orderId,
        UUID sellerId,
        int rating,
        BigDecimal netAmount,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public OrderCompletedIntegrationEvent(UUID orderId, UUID sellerId, int rating, BigDecimal netAmount, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), orderId, sellerId, rating, netAmount, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

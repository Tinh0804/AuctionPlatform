package com.ecommerce.auctionplatform.modules.auction.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BidPlacedIntegrationEvent(
        UUID eventId,
        UUID auctionId,
        UUID bidderId,
        BigDecimal amount,
        LocalDateTime newEndTime,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public BidPlacedIntegrationEvent(UUID auctionId, UUID bidderId, BigDecimal amount, LocalDateTime newEndTime, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), auctionId, bidderId, amount, newEndTime, occurredOn != null ? occurredOn : LocalDateTime.now());
    }

    public boolean extended() {
        return newEndTime != null;
    }
}

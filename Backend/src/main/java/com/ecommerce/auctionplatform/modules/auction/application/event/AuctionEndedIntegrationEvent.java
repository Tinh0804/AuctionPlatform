package com.ecommerce.auctionplatform.modules.auction.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AuctionEndedIntegrationEvent(
        UUID eventId,
        UUID auctionId,
        UUID winnerId,
        BigDecimal finalPrice,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public AuctionEndedIntegrationEvent(UUID auctionId, UUID winnerId, BigDecimal finalPrice, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), auctionId, winnerId, finalPrice, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

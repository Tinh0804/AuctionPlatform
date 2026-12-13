package com.ecommerce.auctionplatform.modules.auction.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuctionRecordAbandonedIntegrationEvent(
        UUID eventId,
        UUID auctionId,
        UUID auctionRecordId,
        UUID userId,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public AuctionRecordAbandonedIntegrationEvent(UUID auctionId, UUID auctionRecordId, UUID userId, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), auctionId, auctionRecordId, userId, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

package com.ecommerce.auctionplatform.modules.auction.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuctionFailedIntegrationEvent(
        UUID eventId,
        UUID auctionId,
        String reason,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public AuctionFailedIntegrationEvent(UUID auctionId, String reason, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), auctionId, reason, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

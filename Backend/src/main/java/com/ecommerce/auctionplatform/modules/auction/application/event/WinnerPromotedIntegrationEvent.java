package com.ecommerce.auctionplatform.modules.auction.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.time.LocalDateTime;
import java.util.UUID;

public record WinnerPromotedIntegrationEvent(
        UUID eventId,
        UUID auctionId,
        UUID newWinnerId,
        LocalDateTime paymentDeadline,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public WinnerPromotedIntegrationEvent(UUID auctionId, UUID newWinnerId, LocalDateTime paymentDeadline, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), auctionId, newWinnerId, paymentDeadline, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

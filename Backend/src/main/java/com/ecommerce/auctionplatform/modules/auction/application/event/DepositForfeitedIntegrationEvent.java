package com.ecommerce.auctionplatform.modules.auction.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record DepositForfeitedIntegrationEvent(
        UUID eventId,
        UUID auctionId,
        UUID userId,
        BigDecimal depositAmount,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public DepositForfeitedIntegrationEvent(UUID auctionId, UUID userId, BigDecimal depositAmount, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), auctionId, userId, depositAmount, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

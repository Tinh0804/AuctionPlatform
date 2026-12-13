package com.ecommerce.auctionplatform.modules.auction.domain.event;

import com.ecommerce.auctionplatform.shared.domain.event.DomainEvent;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuctionRecordAbandonedEvent(
        UUID auctionId,
        UUID auctionRecordId,
        UUID userId,
        LocalDateTime occurredOn
) implements DomainEvent {
    public AuctionRecordAbandonedEvent(UUID auctionId, UUID auctionRecordId, UUID userId) {
        this(auctionId, auctionRecordId, userId, LocalDateTime.now());
    }
}

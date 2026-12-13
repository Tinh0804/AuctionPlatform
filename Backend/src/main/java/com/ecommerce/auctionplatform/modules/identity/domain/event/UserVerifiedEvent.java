package com.ecommerce.auctionplatform.modules.identity.domain.event;

import com.ecommerce.auctionplatform.shared.domain.event.DomainEvent;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserVerifiedEvent(
        UUID userId,
        LocalDateTime occurredOn
) implements DomainEvent {
    public UserVerifiedEvent(UUID userId) {
        this(userId, LocalDateTime.now());
    }
}

package com.ecommerce.auctionplatform.modules.identity.domain.event;

import com.ecommerce.auctionplatform.shared.domain.event.DomainEvent;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserRegisteredEvent(
        UUID userId,
        String email,
        String name,
        LocalDateTime occurredOn
) implements DomainEvent {
    public UserRegisteredEvent(UUID userId, String email, String name) {
        this(userId, email, name, LocalDateTime.now());
    }
}

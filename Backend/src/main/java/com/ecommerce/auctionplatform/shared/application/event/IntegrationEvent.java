package com.ecommerce.auctionplatform.shared.application.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Contract cho Integration Event dùng để giao tiếp liên module.
 * Bất biến (record), chỉ chứa ID/primitive và mang eventId phục vụ consumer idempotency.
 */
public interface IntegrationEvent {
    UUID eventId();
    LocalDateTime occurredOn();

    default String eventType() {
        return this.getClass().getSimpleName();
    }
}

package com.ecommerce.auctionplatform.modules.payment.application.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderPaymentSucceededIntegrationEvent(
        UUID eventId,
        UUID orderId,
        BigDecimal paidAmount,
        LocalDateTime occurredOn
) implements IntegrationEvent {
    public OrderPaymentSucceededIntegrationEvent(UUID orderId, BigDecimal paidAmount, LocalDateTime occurredOn) {
        this(UUID.randomUUID(), orderId, paidAmount, occurredOn != null ? occurredOn : LocalDateTime.now());
    }
}

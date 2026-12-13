package com.ecommerce.auctionplatform.modules.payment.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.payment.application.event.OrderCompletedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.payment.application.event.OrderPaymentSucceededIntegrationEvent;
import com.ecommerce.auctionplatform.modules.payment.domain.event.OrderCompletedEvent;
import com.ecommerce.auctionplatform.modules.payment.domain.event.OrderPaymentSucceededEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentIntegrationEventBridge {
    private final ApplicationEventPublisher applicationEventPublisher;

    @EventListener
    public void onOrderCompleted(OrderCompletedEvent event) {
        applicationEventPublisher.publishEvent(new OrderCompletedIntegrationEvent(
                event.orderId(), event.sellerId(), event.rating(), event.netAmount(), event.occurredOn()));
    }

    @EventListener
    public void onOrderPaymentSucceeded(OrderPaymentSucceededEvent event) {
        applicationEventPublisher.publishEvent(new OrderPaymentSucceededIntegrationEvent(
                event.orderId(), event.paidAmount(), event.occurredOn()));
    }
}

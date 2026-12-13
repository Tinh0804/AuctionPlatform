package com.ecommerce.auctionplatform.modules.payment.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.payment.application.event.OrderPaymentSucceededIntegrationEvent;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderUseCase;
import com.ecommerce.auctionplatform.shared.infrastructure.event.ReliableIntegrationEventRunner;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderPaymentSucceededListener {
    private final OrderUseCase orderUseCase;
    private final ReliableIntegrationEventRunner reliableRunner;

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSucceeded(OrderPaymentSucceededIntegrationEvent event) {
        reliableRunner.runIdempotently("OrderPaymentSucceededListener.onPaymentSucceeded", event, () ->
                orderUseCase.handleGatewayPaymentSuccess(event.orderId(), event.paidAmount()));
    }
}

package com.ecommerce.auctionplatform.modules.payment.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderUseCase;
import com.ecommerce.auctionplatform.modules.payment.domain.event.OrderPaymentSucceededEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class OrderPaymentSucceededListener {
    private final OrderUseCase orderUseCase;

    @Async("eventTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSucceeded(OrderPaymentSucceededEvent event) {
        orderUseCase.handleGatewayPaymentSuccess(event.orderId(), event.paidAmount());
    }
}

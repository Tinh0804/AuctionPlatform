package com.ecommerce.auctionplatform.modules.payment.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionEndedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionFailedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.DepositForfeitedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.AuctionPaymentEventUseCase;
import com.ecommerce.auctionplatform.shared.infrastructure.event.ReliableIntegrationEventRunner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventListener {
    private final AuctionPaymentEventUseCase paymentEventUseCase;
    private final ReliableIntegrationEventRunner reliableRunner;

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDepositForfeited(DepositForfeitedIntegrationEvent event) {
        reliableRunner.runIdempotently("PaymentEventListener.onDepositForfeited", event, () -> {
            log.info("Processing forfeit deposit for user {} in auction {}", event.userId(), event.auctionId());
            paymentEventUseCase.forfeitDeposit(event.userId(), event.auctionId(), event.depositAmount());
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionEnded(AuctionEndedIntegrationEvent event) {
        reliableRunner.runIdempotently("PaymentEventListener.onAuctionEnded", event, () -> {
            log.info("Refunding deposits for losers of auction {}", event.auctionId());
            paymentEventUseCase.refundLoserDeposits(event.auctionId(), event.winnerId());
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionFailed(AuctionFailedIntegrationEvent event) {
        reliableRunner.runIdempotently("PaymentEventListener.onAuctionFailed", event, () -> {
            log.info("Refunding deposits for failed auction {} ({})", event.auctionId(), event.reason());
            paymentEventUseCase.refundLoserDeposits(event.auctionId(), null);
        });
    }
}

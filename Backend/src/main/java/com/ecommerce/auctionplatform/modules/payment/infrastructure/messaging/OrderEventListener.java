package com.ecommerce.auctionplatform.modules.payment.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionEndedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionRecordAbandonedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.WinnerPromotedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderCreationUseCase;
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
public class OrderEventListener {
    private final OrderCreationUseCase orderCreationUseCase;
    private final ReliableIntegrationEventRunner reliableRunner;

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionEnded(AuctionEndedIntegrationEvent event) {
        reliableRunner.runIdempotently("OrderEventListener.onAuctionEnded", event, () -> {
            log.info("Creating order for winner {} in auction {}", event.winnerId(), event.auctionId());
            orderCreationUseCase.createForWinner(event.auctionId(), event.winnerId());
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWinnerPromoted(WinnerPromotedIntegrationEvent event) {
        reliableRunner.runIdempotently("OrderEventListener.onWinnerPromoted", event, () -> {
            log.info("Creating order for promoted winner {} in auction {}", event.newWinnerId(), event.auctionId());
            orderCreationUseCase.createForWinner(event.auctionId(), event.newWinnerId());
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionRecordAbandoned(AuctionRecordAbandonedIntegrationEvent event) {
        reliableRunner.runIdempotently("OrderEventListener.onAuctionRecordAbandoned", event, () -> {
            log.info("Cancelling unpaid order for abandoned record {} in auction {}",
                    event.auctionRecordId(), event.auctionId());
            orderCreationUseCase.cancelForAbandonedRecord(event.auctionRecordId());
        });
    }
}

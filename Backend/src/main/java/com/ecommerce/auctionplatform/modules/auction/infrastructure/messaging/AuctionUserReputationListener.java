package com.ecommerce.auctionplatform.modules.auction.infrastructure.messaging;

import com.ecommerce.auctionplatform.config.properties.AppProperties;
import com.ecommerce.auctionplatform.modules.auction.application.event.DepositForfeitedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.identity.application.port.in.ReputationUseCase;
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
public class AuctionUserReputationListener {

    private final ReputationUseCase reputationUseCase;
    private final AppProperties appProperties;
    private final ReliableIntegrationEventRunner reliableRunner;

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDepositForfeited(DepositForfeitedIntegrationEvent event) {
        reliableRunner.runIdempotently("AuctionUserReputationListener.onDepositForfeited", event, () -> {
            log.info("Deducting reputation for user {} after auction {} deposit forfeiture",
                    event.userId(), event.auctionId());
            reputationUseCase.decreaseForAuction(
                    event.userId(),
                    appProperties.deductScore(),
                    "Tịch thu cọc đấu giá " + event.auctionId(),
                    event.auctionId());
        });
    }
}

package com.ecommerce.auctionplatform.modules.auction.infrastructure.scheduler;

import com.ecommerce.auctionplatform.modules.auction.application.port.in.AuctionUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Fallback DB sweeper ensuring auctions activate, close, and forfeit expired payments
 * even if Redis keyspace notifications are missed or Redis restarts.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AuctionLifecycleScheduler {
    private final AuctionUseCase auctionUseCase;

    @Scheduled(fixedDelayString = "${app.scheduler.sweep-interval-ms:15000}")
    public void sweepStuckAuctions() {
        try {
            auctionUseCase.processAllStuckEntities();
        } catch (RuntimeException exception) {
            log.error("Periodic auction sweep failed", exception);
        }
    }
}

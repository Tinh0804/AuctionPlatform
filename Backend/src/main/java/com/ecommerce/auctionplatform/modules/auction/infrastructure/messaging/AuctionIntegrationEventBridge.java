package com.ecommerce.auctionplatform.modules.auction.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionEndedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionFailedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionRecordAbandonedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.BidPlacedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.DepositForfeitedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.WinnerPromotedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.AuctionEndedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.AuctionFailedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.AuctionRecordAbandonedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.BidPlacedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.DepositForfeitedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.WinnerPromotedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Chuyển đổi Domain Events nội bộ của Auction sang Integration Event contracts công khai
 * ngay trong transaction hiện hành để các consumer AFTER_COMMIT ở module khác tiêu thụ.
 */
@Component
@RequiredArgsConstructor
public class AuctionIntegrationEventBridge {
    private final ApplicationEventPublisher applicationEventPublisher;

    @EventListener
    public void onBidPlaced(BidPlacedEvent event) {
        applicationEventPublisher.publishEvent(new BidPlacedIntegrationEvent(
                event.auctionId(), event.bidderId(), event.amount(), event.newEndTime(), event.occurredOn()));
    }

    @EventListener
    public void onAuctionEnded(AuctionEndedEvent event) {
        applicationEventPublisher.publishEvent(new AuctionEndedIntegrationEvent(
                event.auctionId(), event.winnerId(), event.finalPrice(), event.occurredOn()));
    }

    @EventListener
    public void onAuctionFailed(AuctionFailedEvent event) {
        applicationEventPublisher.publishEvent(new AuctionFailedIntegrationEvent(
                event.auctionId(), event.reason(), event.occurredOn()));
    }

    @EventListener
    public void onAuctionRecordAbandoned(AuctionRecordAbandonedEvent event) {
        applicationEventPublisher.publishEvent(new AuctionRecordAbandonedIntegrationEvent(
                event.auctionId(), event.auctionRecordId(), event.userId(), event.occurredOn()));
    }

    @EventListener
    public void onDepositForfeited(DepositForfeitedEvent event) {
        applicationEventPublisher.publishEvent(new DepositForfeitedIntegrationEvent(
                event.auctionId(), event.userId(), event.depositAmount(), event.occurredOn()));
    }

    @EventListener
    public void onWinnerPromoted(WinnerPromotedEvent event) {
        applicationEventPublisher.publishEvent(new WinnerPromotedIntegrationEvent(
                event.auctionId(), event.newWinnerId(), event.paymentDeadline(), event.occurredOn()));
    }
}

package com.ecommerce.auctionplatform.modules.notification.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionEndedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.AuctionFailedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.BidPlacedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.auction.application.event.WinnerPromotedIntegrationEvent;
import com.ecommerce.auctionplatform.modules.notification.application.port.in.NotificationUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.event.OrderCompletedIntegrationEvent;
import com.ecommerce.auctionplatform.shared.infrastructure.event.ReliableIntegrationEventRunner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Lắng nghe Integration Events từ các module khác sau khi transaction gốc đã commit thành công (AFTER_COMMIT).
 * Chạy bất đồng bộ kèm retry, consumer idempotency và dead-letter recording.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationUseCase notificationUseCase;
    private final SimpMessagingTemplate messagingTemplate;
    private final ReliableIntegrationEventRunner reliableRunner;

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBidPlaced(BidPlacedIntegrationEvent event) {
        reliableRunner.runWithRetry("NotificationEventListener.onBidPlaced", event, () -> {
            log.info("Async broadcasting new bid for auction {}", event.auctionId());
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "new_bid");
            payload.put("auctionId", event.auctionId());
            payload.put("auction_id", event.auctionId());
            payload.put("bidderId", event.bidderId());
            payload.put("bidder_id", event.bidderId());
            payload.put("bidAmount", event.amount());
            payload.put("bid_amount", event.amount());
            payload.put("extended", event.extended());
            if (event.newEndTime() != null) {
                payload.put("endTime", event.newEndTime());
                payload.put("end_time", event.newEndTime());
            }
            messagingTemplate.convertAndSend("/topic/auction/" + event.auctionId(), (Object) payload);
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionEnded(AuctionEndedIntegrationEvent event) {
        reliableRunner.runIdempotently("NotificationEventListener.onAuctionEnded", event, () -> {
            log.info("Async notifying winner {} for auction {}", event.winnerId(), event.auctionId());
            notificationUseCase.sendNotification(event.winnerId(), "AUCTION_WON", "Bạn đã trúng đấu giá!",
                    "Chúc mừng bạn đã trúng đấu giá với mức giá " + event.finalPrice(),
                    "AUCTION", event.auctionId());
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionFailed(AuctionFailedIntegrationEvent event) {
        reliableRunner.runIdempotently("NotificationEventListener.onAuctionFailed", event, () ->
                log.info("Auction {} failed: {}", event.auctionId(), event.reason()));
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWinnerPromoted(WinnerPromotedIntegrationEvent event) {
        reliableRunner.runIdempotently("NotificationEventListener.onWinnerPromoted", event, () -> {
            log.info("Async notifying promoted winner {} for auction {}", event.newWinnerId(), event.auctionId());
            notificationUseCase.sendNotification(event.newWinnerId(), "AUCTION_PROMOTED",
                    "Bạn được đôn lên thành người thắng!",
                    "Người thắng trước đó đã hủy cọc. Bạn có đến " + event.paymentDeadline() + " để thanh toán.",
                    "AUCTION", event.auctionId());
        });
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCompleted(OrderCompletedIntegrationEvent event) {
        reliableRunner.runIdempotently("NotificationEventListener.onOrderCompleted", event, () -> {
            log.info("Async notifying seller {} for completed order {}", event.sellerId(), event.orderId());
            notificationUseCase.sendNotification(event.sellerId(), "ORDER_COMPLETED",
                    "Đơn hàng hoàn thành " + "⭐".repeat(event.rating()),
                    "Đơn hàng #" + event.orderId().toString().substring(0, 8)
                            + " đã hoàn thành. Số tiền " + String.format("%,.0f", event.netAmount())
                            + "đ đã được giải ngân vào ví.",
                    "ORDER", event.orderId());
        });
    }
}

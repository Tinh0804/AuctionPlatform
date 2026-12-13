package com.ecommerce.auctionplatform.modules.notification.infrastructure.messaging;

import com.ecommerce.auctionplatform.modules.auction.domain.event.AuctionEndedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.AuctionFailedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.BidPlacedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.WinnerPromotedEvent;
import com.ecommerce.auctionplatform.modules.notification.application.port.in.NotificationUseCase;
import com.ecommerce.auctionplatform.modules.payment.domain.event.OrderCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Lắng nghe Domain Events từ các module khác để gửi Thông báo (Web Notification & WebSocket).
 * Sử dụng @Async kết hợp @TransactionalEventListener(AFTER_COMMIT) để:
 * 1. Chỉ gửi thông báo KHI VÀ CHỈ KHI dữ liệu đã được commit thành công vào DB.
 * 2. Chạy trên thread pool bất đồng bộ riêng biệt, không làm chậm response trả về cho người dùng.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationUseCase notificationUseCase;
    private final SimpMessagingTemplate messagingTemplate;

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBidPlaced(BidPlacedEvent event) {
        log.info("Async broadcasting new bid for auction {}", event.auctionId());
        // Map.of không cho phép value null, nên dùng HashMap để có thể bỏ qua end_time.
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
    }

    @Async("eventTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionEnded(AuctionEndedEvent event) {
        log.info("Async notifying winner {} for auction {}", event.winnerId(), event.auctionId());
        notificationUseCase.sendNotification(event.winnerId(), "AUCTION_WON", "Bạn đã trúng đấu giá!",
                "Chúc mừng bạn đã trúng đấu giá với mức giá " + event.finalPrice(),
                "AUCTION", event.auctionId());
    }

    @Async("eventTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onAuctionFailed(AuctionFailedEvent event) {
        log.info("Auction {} failed: {}", event.auctionId(), event.reason());
    }

    @Async("eventTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onWinnerPromoted(WinnerPromotedEvent event) {
        log.info("Async notifying promoted winner {} for auction {}", event.newWinnerId(), event.auctionId());
        notificationUseCase.sendNotification(event.newWinnerId(), "AUCTION_PROMOTED",
                "Bạn được đôn lên thành người thắng!",
                "Người thắng trước đó đã hủy cọc. Bạn có đến " + event.paymentDeadline() + " để thanh toán.",
                "AUCTION", event.auctionId());
    }

    @Async("eventTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCompleted(OrderCompletedEvent event) {
        log.info("Async notifying seller {} for completed order {}", event.sellerId(), event.orderId());
        notificationUseCase.sendNotification(event.sellerId(), "ORDER_COMPLETED",
                "Đơn hàng hoàn thành " + "⭐".repeat(event.rating()),
                "Đơn hàng #" + event.orderId().toString().substring(0, 8)
                        + " đã hoàn thành. Số tiền " + String.format("%,.0f", event.netAmount())
                        + "đ đã được giải ngân vào ví.",
                "ORDER", event.orderId());
    }
}

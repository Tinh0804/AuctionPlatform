package com.ecommerce.auctionplatform.modules.auction.domain.event;

import com.ecommerce.auctionplatform.shared.domain.event.DomainEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BidPlacedEvent(
        UUID auctionId,
        UUID bidderId,
        BigDecimal amount,
        /**
         * Giờ kết thúc mới nếu bid này kích hoạt anti-snipe; null nếu phiên không được gia hạn.
         * Client cần giá trị này để cập nhật đồng hồ đếm ngược ngay lập tức.
         */
        LocalDateTime newEndTime,
        LocalDateTime occurredOn
) implements DomainEvent {
    public BidPlacedEvent(UUID auctionId, UUID bidderId, BigDecimal amount) {
        this(auctionId, bidderId, amount, null, LocalDateTime.now());
    }

    public BidPlacedEvent(UUID auctionId, UUID bidderId, BigDecimal amount, LocalDateTime newEndTime) {
        this(auctionId, bidderId, amount, newEndTime, LocalDateTime.now());
    }

    public boolean extended() {
        return newEndTime != null;
    }
}

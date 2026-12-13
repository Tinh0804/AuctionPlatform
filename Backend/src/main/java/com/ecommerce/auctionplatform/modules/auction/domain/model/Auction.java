package com.ecommerce.auctionplatform.modules.auction.domain.model;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionStatus;
import com.ecommerce.auctionplatform.modules.auction.domain.event.AuctionFailedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.event.BidPlacedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionEndedException;
import com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotActiveException;
import com.ecommerce.auctionplatform.modules.auction.domain.exception.BidTooLowException;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionTimeWindow;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;
import com.ecommerce.auctionplatform.shared.domain.model.AggregateRoot;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Aggregate Root của Auction bounded context.
 * Kế thừa AggregateRoot để có thể phát sinh Domain Events.
 * Mọi thay đổi trạng thái đều đi qua Domain Behaviors bên dưới — KHÔNG sửa field trực tiếp từ bên ngoài.
 */
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Auction extends AggregateRoot {

    UUID id;
    UUID userId;
    UUID productId;

    BigDecimal startPrice;
    BigDecimal currentPrice;
    BigDecimal stepPrice;
    BigDecimal depositAmount;
    BigDecimal reservePrice;
    BigDecimal buyNowPrice;
    BigDecimal platformFee;
    BigDecimal cancellationFee;

    // Thay thế 2 trường nguyên thủy startTime, endTime bằng Value Object AuctionTimeWindow
    AuctionTimeWindow timeWindow;

    @Builder.Default
    AuctionStatus status = AuctionStatus.PENDING;

    String description;

    @Builder.Default
    Boolean autoExtend = false;

    @Builder.Default
    Integer extendMinutes = 0;

    @Builder.Default
    LocalDateTime createdAt = LocalDateTime.now();

    LocalDateTime updatedAt;

    Long version;

    // Convenience Getters để giữ tương thích ngược với các tầng khác
    public LocalDateTime getStartTime() {
        return timeWindow != null ? timeWindow.startTime() : null;
    }

    public LocalDateTime getEndTime() {
        return timeWindow != null ? timeWindow.endTime() : null;
    }

    // =========================================================
    // Domain Behaviors — Toàn bộ business rule nằm tại đây
    // =========================================================

    /**
     * Kích hoạt phiên đấu giá sau khi đã được duyệt.
     * Rule: Chỉ được activate từ trạng thái PENDING hoặc APPROVED.
     */
    public void activate() {
        if (this.status != AuctionStatus.PENDING && this.status != AuctionStatus.APPROVED) {
            throw new DomainException(AuctionDomainErrorCode.INVALID_AUCTION_TRANSITION,
                    "Auction cannot be activated from status " + this.status);
        }
        this.status = AuctionStatus.ACTIVE;
    }

    /**
     * Chấp nhận một bid hợp lệ và cập nhật giá hiện tại.
     * Rule: Đấu giá phải ACTIVE, timeWindow phải đang mở, bid phải >= currentPrice + stepPrice.
     * @throws AuctionNotActiveException nếu auction không ở trạng thái ACTIVE
     * @throws AuctionEndedException nếu thời gian đấu giá đã kết thúc hoặc chưa mở
     * @throws BidTooLowException nếu giá đặt thấp hơn mức tối thiểu
     */
    public void acceptBid(BigDecimal bidAmount) {
        acceptBid(bidAmount, 5);
    }

    /**
     * Chấp nhận một bid hợp lệ với cấu hình anti-snipe window.
     */
    public void acceptBid(BigDecimal bidAmount, int antiSnipeWindowMinutes) {
        // EXTENDED là trạng thái legacy (các phiên cũ đã được gia hạn trước bản sửa này).
        // Phiên đang gia hạn vẫn phải nhận bid tiếp, nếu không anti-snipe sẽ tự vô hiệu hoá.
        if (this.status != AuctionStatus.ACTIVE && this.status != AuctionStatus.EXTENDED) {
            throw new AuctionNotActiveException();
        }
        // Chuẩn hoá dữ liệu legacy: phiên đang nhận bid phải mang trạng thái ACTIVE.
        if (this.status == AuctionStatus.EXTENDED) {
            this.status = AuctionStatus.ACTIVE;
        }
        if (this.timeWindow == null || !this.timeWindow.isOpen()) {
            throw new AuctionEndedException();
        }
        boolean buyNow = isBuyNowTriggered(bidAmount);
        if (bidAmount == null
                || (!buyNow && bidAmount.compareTo(this.currentPrice.add(this.stepPrice)) < 0)
                || (buyNow && bidAmount.compareTo(this.currentPrice) <= 0)) {
            throw new BidTooLowException();
        }
        this.currentPrice = bidAmount;

        // Mua ngay sẽ kết thúc phiên, không gia hạn anti-snipe
        if (!buyNow && Boolean.TRUE.equals(this.autoExtend) && this.extendMinutes != null && this.extendMinutes > 0) {
            int windowMinutes = antiSnipeWindowMinutes > 0 ? antiSnipeWindowMinutes : 5;
            if (this.timeWindow.isNearEnd(windowMinutes)) {
                // Chỉ kéo dài timeWindow, KHÔNG đổi status sang EXTENDED.
                // Lý do: status ACTIVE được dùng cho filter danh sách và cho phép bid tiếp;
                // EXTENDED khiến phiên biến mất khỏi danh sách "Đang đấu giá" và chặn bid kế tiếp.
                this.timeWindow = this.timeWindow.extend(this.extendMinutes);
            }
        }
    }

    /**
     * Chấp nhận bid và tự động ghi nhận Domain Event BidPlacedEvent vào AggregateRoot.
     */
    public void acceptBid(BigDecimal bidAmount, UUID bidderId) {
        acceptBid(bidAmount, bidderId, 5);
    }

    public void acceptBid(BigDecimal bidAmount, UUID bidderId, int antiSnipeWindowMinutes) {
        LocalDateTime endTimeBefore = getEndTime();
        acceptBid(bidAmount, antiSnipeWindowMinutes);
        LocalDateTime newEndTime = getEndTime();
        boolean extended = endTimeBefore != null
                && newEndTime != null
                && newEndTime.isAfter(endTimeBefore);
        addDomainEvent(new BidPlacedEvent(
                this.id,
                bidderId,
                bidAmount,
                extended ? newEndTime : null));
    }

    public boolean isBuyNowTriggered(BigDecimal bidAmount) {
        return bidAmount != null
                && this.buyNowPrice != null
                && this.buyNowPrice.signum() > 0
                && bidAmount.compareTo(this.buyNowPrice) >= 0;
    }

    public boolean isReserveMet(BigDecimal highestBid) {
        if (this.reservePrice == null || this.reservePrice.signum() <= 0) {
            return true;
        }
        return highestBid != null && highestBid.compareTo(this.reservePrice) >= 0;
    }

    public void assignPlatformFee(BigDecimal feeRate, BigDecimal finalPrice) {
        if (this.platformFee != null && this.platformFee.signum() > 0) {
            return;
        }
        if (feeRate == null || finalPrice == null || finalPrice.signum() <= 0) {
            this.platformFee = BigDecimal.ZERO;
            return;
        }
        this.platformFee = finalPrice.multiply(feeRate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Kiểm tra nhanh xem một bid có hợp lệ về giá và thời gian không.
     */
    public boolean canAcceptBid(BigDecimal bidAmount) {
        if (bidAmount == null
                || (this.status != AuctionStatus.ACTIVE && this.status != AuctionStatus.EXTENDED)) {
            return false;
        }
        if (this.timeWindow == null || !this.timeWindow.isOpen()) return false;
        return bidAmount.compareTo(this.currentPrice.add(this.stepPrice)) >= 0;
    }

    /**
     * Đóng phiên đấu giá.
     * @param hasWinner true nếu có người thắng, false nếu không có ai đặt giá
     */
    public void close(boolean hasWinner) {
        this.status = hasWinner ? AuctionStatus.CLOSED : AuctionStatus.FAILED;
        if (!hasWinner) {
            addDomainEvent(new AuctionFailedEvent(this.id, "No bids"));
        }
    }

    /**
     * Admin duyệt hoặc từ chối auction.
     * Rule: Chỉ thay đổi được khi đang ở PENDING và chuyển sang APPROVED hoặc CANCELLED.
     */
    public void review(AuctionStatus newStatus) {
        if (this.status != AuctionStatus.PENDING
                || (newStatus != AuctionStatus.APPROVED && newStatus != AuctionStatus.CANCELLED)) {
            throw new DomainException(AuctionDomainErrorCode.INVALID_AUCTION_TRANSITION,
                    "Invalid auction review transition");
        }
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Cập nhật thông tin auction trước khi bắt đầu.
     * Rule: Không được sửa khi đang ACTIVE, EXTENDED hoặc CLOSED.
     */
    public void updateBeforeStart(
            String description,
            BigDecimal startPrice,
            BigDecimal stepPrice,
            BigDecimal depositAmount,
            LocalDateTime startTime,
            LocalDateTime endTime
    ) {
        if (this.status == AuctionStatus.ACTIVE
                || this.status == AuctionStatus.EXTENDED
                || this.status == AuctionStatus.CLOSED) {
            throw new DomainException(AuctionDomainErrorCode.AUCTION_CANNOT_BE_EDITED);
        }
        if (description != null) this.description = description;
        if (startPrice != null) {
            this.startPrice = startPrice;
            this.currentPrice = startPrice;
        }
        if (stepPrice != null) this.stepPrice = stepPrice;
        if (depositAmount != null) this.depositAmount = depositAmount;
        if (startTime != null || endTime != null) {
            LocalDateTime newStart = startTime != null ? startTime : getStartTime();
            LocalDateTime newEnd = endTime != null ? endTime : getEndTime();
            this.timeWindow = new AuctionTimeWindow(newStart, newEnd);
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Admin hủy auction.
     * Rule: Không được hủy khi đang ACTIVE hoặc EXTENDED.
     */
    public void cancelByAdmin() {
        if (this.status == AuctionStatus.ACTIVE || this.status == AuctionStatus.EXTENDED) {
            throw new DomainException(AuctionDomainErrorCode.AUCTION_CANNOT_BE_CANCELLED);
        }
        this.status = AuctionStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }
}

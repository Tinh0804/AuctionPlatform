package com.ecommerce.auctionplatform.modules.auction.domain.valueobject;

import com.ecommerce.auctionplatform.shared.domain.model.ValueObject;

import java.time.LocalDateTime;

/**
 * Value Object đại diện cho khung thời gian diễn ra phiên đấu giá.
 * Tự kiểm soát các quy tắc bất biến về thời gian:
 * - endTime bắt buộc phải sau startTime.
 * - Cung cấp các hành vi nghiệp vụ: kiểm tra đang mở, đã kết thúc, sắp kết thúc và gia hạn thời gian.
 */
public record AuctionTimeWindow(
        LocalDateTime startTime,
        LocalDateTime endTime
) implements ValueObject {

    public AuctionTimeWindow {
        if (startTime != null && endTime != null && !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu");
        }
    }

    public static AuctionTimeWindow of(LocalDateTime startTime, LocalDateTime endTime) {
        return new AuctionTimeWindow(startTime, endTime);
    }

    /**
     * Kiểm tra phiên đấu giá đang trong thời gian mở hay không
     */
    public boolean isOpen() {
        return isOpen(LocalDateTime.now());
    }

    public boolean isOpen(LocalDateTime now) {
        if (startTime == null || endTime == null) return false;
        return !now.isBefore(startTime) && !now.isAfter(endTime);
    }

    /**
     * Kiểm tra phiên đấu giá đã kết thúc chưa
     */
    public boolean isEnded() {
        return isEnded(LocalDateTime.now());
    }

    public boolean isEnded(LocalDateTime now) {
        if (endTime == null) return false;
        return now.isAfter(endTime);
    }

    /**
     * Kiểm tra phiên đấu giá chưa bắt đầu
     */
    public boolean isPending() {
        return isPending(LocalDateTime.now());
    }

    public boolean isPending(LocalDateTime now) {
        if (startTime == null) return false;
        return now.isBefore(startTime);
    }

    /**
     * Kiểm tra thời điểm hiện tại có đang nằm trong khoảng sắp kết thúc (cận giờ) không.
     * @param minutes Số phút trước khi kết thúc
     */
    public boolean isNearEnd(int minutes) {
        return isNearEnd(LocalDateTime.now(), minutes);
    }

    public boolean isNearEnd(LocalDateTime now, int minutes) {
        if (!isOpen(now)) return false;
        LocalDateTime nearEnd = endTime.minusMinutes(minutes);
        return now.isAfter(nearEnd);
    }

    /**
     * Gia hạn phiên đấu giá thêm số phút quy định.
     * Trả về một AuctionTimeWindow MỚI (bảo đảm tính bất biến - Immutability).
     */
    public AuctionTimeWindow extend(int minutes) {
        if (minutes <= 0) return this;
        return new AuctionTimeWindow(this.startTime, this.endTime.plusMinutes(minutes));
    }
}

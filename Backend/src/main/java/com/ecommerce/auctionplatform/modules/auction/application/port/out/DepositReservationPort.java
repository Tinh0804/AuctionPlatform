package com.ecommerce.auctionplatform.modules.auction.application.port.out;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Driven port để đóng băng tiền đặt cọc của người tham gia đấu giá trong cùng transaction.
 * Được implement bởi adapter thuộc bounded context Payment theo nguyên lý đảo chiều phụ thuộc (DIP).
 */
public interface DepositReservationPort {
    void reserveDeposit(UUID userId, UUID auctionId, BigDecimal amount);
}

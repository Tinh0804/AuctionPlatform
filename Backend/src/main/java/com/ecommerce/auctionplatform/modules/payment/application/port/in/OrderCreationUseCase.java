package com.ecommerce.auctionplatform.modules.payment.application.port.in;

import java.util.UUID;

public interface OrderCreationUseCase {
    void createForWinner(UUID auctionId, UUID winnerId);
    void cancelForAbandonedRecord(UUID auctionRecordId);
}

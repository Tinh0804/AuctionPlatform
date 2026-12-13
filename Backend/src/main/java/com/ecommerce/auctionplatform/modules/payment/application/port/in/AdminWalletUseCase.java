package com.ecommerce.auctionplatform.modules.payment.application.port.in;

import java.util.UUID;

public interface AdminWalletUseCase {
    void toggleStatus(UUID userId);
}

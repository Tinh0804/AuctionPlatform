package com.ecommerce.auctionplatform.modules.identity.application.port.out;

import com.ecommerce.auctionplatform.modules.identity.application.dto.response.WalletResponse;

import java.util.UUID;

public interface WalletProfilePort {
    WalletResponse getWallet(UUID userId);

    void toggleStatus(UUID userId);
}

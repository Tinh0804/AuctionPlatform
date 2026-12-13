package com.ecommerce.auctionplatform.modules.payment.application.dto.response;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.WalletStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record WalletSnapshot(
        UUID id,
        BigDecimal availableBalance,
        BigDecimal frozenBalance,
        boolean hasPin,
        WalletStatus status
) {
}

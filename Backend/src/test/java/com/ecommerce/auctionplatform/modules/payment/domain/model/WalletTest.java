package com.ecommerce.auctionplatform.modules.payment.domain.model;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.WalletStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.exception.InsufficientBalanceException;
import com.ecommerce.auctionplatform.modules.payment.domain.exception.InvalidAmountException;
import com.ecommerce.auctionplatform.modules.payment.domain.exception.WalletFrozenException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WalletTest {
    @Test
    void releasingFrozenMoneyMovesItExactlyOnceToAvailableBalance() {
        Wallet wallet = Wallet.builder()
                .availableBalance(BigDecimal.ZERO)
                .frozenBalance(new BigDecimal("100000"))
                .build();

        wallet.unfreezeBalance(new BigDecimal("100000"));

        assertEquals(0, wallet.getAvailableBalance().compareTo(new BigDecimal("100000")));
        assertEquals(0, wallet.getFrozenBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    void walletRejectsInvalidOrUnavailableAmounts() {
        Wallet wallet = Wallet.builder()
                .availableBalance(new BigDecimal("50000"))
                .frozenBalance(BigDecimal.ZERO)
                .build();

        assertThrows(InvalidAmountException.class, () -> wallet.addBalance(BigDecimal.ZERO));
        assertThrows(InsufficientBalanceException.class,
                () -> wallet.deductBalance(new BigDecimal("50001")));
    }

    @Test
    void frozenWalletRejectsFreezeAndDeductButAllowsSettlementAndRefund() {
        Wallet frozen = Wallet.builder()
                .availableBalance(new BigDecimal("200000"))
                .frozenBalance(new BigDecimal("100000"))
                .status(WalletStatus.FROZEN)
                .build();

        assertThrows(WalletFrozenException.class, () -> frozen.freezeBalance(new BigDecimal("10000")));
        assertThrows(WalletFrozenException.class, () -> frozen.deductBalance(new BigDecimal("10000")));
        assertThrows(WalletFrozenException.class, frozen::ensureNotFrozen);

        // Settlements / refunds / forfeits must still work even after an account is frozen
        frozen.unfreezeBalance(new BigDecimal("50000"));
        frozen.deductFrozenBalance(new BigDecimal("50000"));
        frozen.addBalance(new BigDecimal("25000"));

        assertEquals(0, frozen.getAvailableBalance().compareTo(new BigDecimal("275000")));
        assertEquals(0, frozen.getFrozenBalance().compareTo(BigDecimal.ZERO));
    }
}

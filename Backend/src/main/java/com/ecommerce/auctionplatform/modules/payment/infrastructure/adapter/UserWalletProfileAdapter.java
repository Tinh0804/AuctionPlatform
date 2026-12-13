package com.ecommerce.auctionplatform.modules.payment.infrastructure.adapter;

import com.ecommerce.auctionplatform.modules.payment.application.dto.response.WalletSnapshot;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.WalletProvisioningUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.AdminWalletUseCase;
import com.ecommerce.auctionplatform.modules.identity.application.dto.response.WalletResponse;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.WalletProfilePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserWalletProfileAdapter implements WalletProfilePort {
    private final WalletProvisioningUseCase walletProvisioningUseCase;
    private final AdminWalletUseCase adminWalletUseCase;

    @Override
    public WalletResponse getWallet(UUID userId) {
        WalletSnapshot wallet = walletProvisioningUseCase.getOrCreate(userId);
        return WalletResponse.builder()
                .id(wallet.id())
                .availableBalance(wallet.availableBalance())
                .frozenBalance(wallet.frozenBalance())
                .hasPin(wallet.hasPin())
                .status(wallet.status().name())
                .build();
    }

    @Override
    public void toggleStatus(UUID userId) {
        adminWalletUseCase.toggleStatus(userId);
    }
}

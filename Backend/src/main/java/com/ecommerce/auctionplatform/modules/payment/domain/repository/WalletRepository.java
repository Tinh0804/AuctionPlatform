package com.ecommerce.auctionplatform.modules.payment.domain.repository;

import com.ecommerce.auctionplatform.modules.payment.domain.model.Wallet;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;
import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends RepositoryPort {
    Wallet save(Wallet wallet);
    Optional<Wallet> findById(UUID id);
    Optional<Wallet> findByUserId(UUID userId);
    Optional<Wallet> findByIdForUpdate(UUID id);
    Optional<Wallet> findByUserIdForUpdate(UUID userId);
}

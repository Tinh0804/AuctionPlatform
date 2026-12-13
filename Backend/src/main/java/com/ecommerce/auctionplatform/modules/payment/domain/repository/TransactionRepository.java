package com.ecommerce.auctionplatform.modules.payment.domain.repository;

import com.ecommerce.auctionplatform.modules.payment.domain.model.Transaction;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends RepositoryPort {
    Transaction save(Transaction transaction);
    Optional<Transaction> findById(UUID id);
    List<Transaction> findByWalletIdOrderByCreatedAtDesc(UUID walletId);
}

package com.ecommerce.auctionplatform.modules.payment.domain.repository;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Transaction;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends RepositoryPort {
    Transaction save(Transaction transaction);
    Optional<Transaction> findById(UUID id);
    Optional<Transaction> findByIdForUpdate(UUID id);
    boolean existsByGatewayProviderAndGatewayTxId(String gatewayProvider, String gatewayTxId);
    Optional<Transaction> findFirstByReferenceTypeAndReferenceIdAndGatewayProviderAndStatusOrderByCreatedAtDesc(
            String referenceType, UUID referenceId, String gatewayProvider, TransactionStatus status);
    List<Transaction> findByWalletIdOrderByCreatedAtDesc(UUID walletId);
}

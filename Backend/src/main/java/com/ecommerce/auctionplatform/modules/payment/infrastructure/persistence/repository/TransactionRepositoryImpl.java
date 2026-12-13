package com.ecommerce.auctionplatform.modules.payment.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Transaction;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.TransactionRepository;
import com.ecommerce.auctionplatform.modules.payment.infrastructure.persistence.mapper.PaymentPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class TransactionRepositoryImpl implements TransactionRepository {
    private final TransactionJpaRepository jpaRepository;
    private final PaymentPersistenceMapper mapper;

    @Override
    public Transaction save(Transaction transaction) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(transaction)));
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Transaction> findByIdForUpdate(UUID id) {
        return jpaRepository.findByIdForUpdate(id).map(mapper::toDomain);
    }

    @Override
    public boolean existsByGatewayProviderAndGatewayTxId(String gatewayProvider, String gatewayTxId) {
        return jpaRepository.existsByGatewayProviderAndGatewayTxId(gatewayProvider, gatewayTxId);
    }

    @Override
    public Optional<Transaction> findFirstByReferenceTypeAndReferenceIdAndGatewayProviderAndStatusOrderByCreatedAtDesc(
            String referenceType, UUID referenceId, String gatewayProvider, TransactionStatus status) {
        return jpaRepository
                .findFirstByReferenceTypeAndReferenceIdAndGatewayProviderAndStatusOrderByCreatedAtDesc(
                        referenceType, referenceId, gatewayProvider, status)
                .map(mapper::toDomain);
    }

    @Override
    public List<Transaction> findByWalletIdOrderByCreatedAtDesc(UUID walletId) {
        return jpaRepository.findByWalletIdOrderByCreatedAtDesc(walletId).stream().map(mapper::toDomain).toList();
    }

}

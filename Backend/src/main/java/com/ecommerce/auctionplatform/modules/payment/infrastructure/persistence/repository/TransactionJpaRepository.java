package com.ecommerce.auctionplatform.modules.payment.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionStatus;
import com.ecommerce.auctionplatform.modules.payment.infrastructure.persistence.entity.TransactionEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
interface TransactionJpaRepository extends JpaRepository<TransactionEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TransactionEntity t WHERE t.id = :id")
    Optional<TransactionEntity> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByGatewayProviderAndGatewayTxId(String gatewayProvider, String gatewayTxId);

    Optional<TransactionEntity> findFirstByReferenceTypeAndReferenceIdAndGatewayProviderAndStatusOrderByCreatedAtDesc(
            String referenceType, UUID referenceId, String gatewayProvider, TransactionStatus status);

    List<TransactionEntity> findByWalletIdOrderByCreatedAtDesc(UUID walletId);

    @Query("SELECT SUM(t.amount) FROM TransactionEntity t WHERE t.type = 'PLATFORM_FEE'")
    java.math.BigDecimal getTotalPlatformFeeRevenue();

    @Query(value = 
        "SELECT TO_CHAR(created_at, 'YYYY-MM-DD') as date, SUM(amount) as revenue " +
        "FROM transactions " +
        "WHERE type = 'PLATFORM_FEE' AND created_at >= :startDate " +
        "GROUP BY TO_CHAR(created_at, 'YYYY-MM-DD') " +
        "ORDER BY date ASC", nativeQuery = true)
    List<Object[]> getRevenueGroupedByDayNative(@Param("startDate") java.time.LocalDateTime startDate);

    @Query(value = 
        "SELECT TO_CHAR(created_at, 'YYYY-MM') as date, SUM(amount) as revenue " +
        "FROM transactions " +
        "WHERE type = 'PLATFORM_FEE' AND created_at >= :startDate " +
        "GROUP BY TO_CHAR(created_at, 'YYYY-MM') " +
        "ORDER BY date ASC", nativeQuery = true)
    List<Object[]> getRevenueGroupedByMonthNative(@Param("startDate") java.time.LocalDateTime startDate);
}

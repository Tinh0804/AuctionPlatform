package com.ecommerce.auctionplatform.modules.payment.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.modules.payment.infrastructure.persistence.entity.OrderEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID>, JpaSpecificationExecutor<OrderEntity> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderEntity o WHERE o.id = :id")
    Optional<OrderEntity> findByIdForUpdate(@Param("id") UUID id);

    Optional<OrderEntity> findByAuctionRecordId(UUID auctionRecordId);
    List<OrderEntity> findByBuyerIdOrderByCreatedAtDesc(UUID buyerId);
    List<OrderEntity> findBySellerIdOrderByCreatedAtDesc(UUID sellerId);
}

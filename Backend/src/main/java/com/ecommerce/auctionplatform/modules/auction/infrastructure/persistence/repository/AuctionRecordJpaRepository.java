package com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionRecordStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.entity.AuctionRecordEntity;
import java.util.UUID;

@Repository
interface AuctionRecordJpaRepository extends JpaRepository<AuctionRecordEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM AuctionRecordEntity r WHERE r.id = :id")
    Optional<AuctionRecordEntity> findByIdWithLock(@Param("id") UUID id);

    Optional<AuctionRecordEntity> findByAuctionIdAndUserId(UUID auctionId, UUID userId);
    List<AuctionRecordEntity> findByAuctionIdAndStatusOrderByWinningRankAsc(UUID auctionId, AuctionRecordStatus status);
    @Query("SELECT r FROM AuctionRecordEntity r WHERE CAST(r.status AS String) = :status AND r.expiryTime < :time")
    List<AuctionRecordEntity> findByStatusNameAndExpiryTimeBefore(@Param("status") String status, @Param("time") LocalDateTime time);
}

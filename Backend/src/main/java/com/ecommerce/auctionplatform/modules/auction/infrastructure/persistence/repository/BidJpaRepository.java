package com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.repository;

import java.util.List;
import com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.entity.BidEntity;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.UUID;

@Repository
interface BidJpaRepository extends JpaRepository<BidEntity, UUID> {
    int countByAuctionId(UUID auctionId);
    List<BidEntity> findByAuctionIdOrderByBidTimeDesc(UUID auctionId);
    List<BidEntity> findByAuctionIdOrderByBidAmountDesc(UUID auctionId);
    Optional<BidEntity> findTopByAuctionIdOrderByBidAmountDesc(UUID auctionId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE BidEntity b SET b.isWinning = false WHERE b.auction.id = :auctionId AND b.isWinning = true")
    void clearWinningFlag(@Param("auctionId") UUID auctionId);
}

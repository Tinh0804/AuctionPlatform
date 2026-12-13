package com.ecommerce.auctionplatform.modules.auction.domain.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionRecordStatus;
import java.util.UUID;
import com.ecommerce.auctionplatform.modules.auction.domain.model.AuctionRecord;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;


public interface AuctionRecordRepository extends RepositoryPort {
    AuctionRecord save(AuctionRecord record);
    Optional<AuctionRecord> findByAuctionIdAndUserId(UUID auctionId, UUID userId);
    Optional<AuctionRecord> findById(UUID id);
    Optional<AuctionRecord> findByIdWithLock(UUID id);
    List<AuctionRecord> findByAuctionIdAndStatusOrderByWinningRankAsc(UUID auctionId, AuctionRecordStatus status);
    List<AuctionRecord> findByStatusAndExpiryTimeBefore(AuctionRecordStatus status, LocalDateTime time);
}

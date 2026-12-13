package com.ecommerce.auctionplatform.modules.auction.domain.repository;

import java.util.List;
import java.util.Optional;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionRecordStatus;
import java.util.UUID;
import com.ecommerce.auctionplatform.modules.auction.domain.model.AuctionRecord;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;
import java.util.stream.Collectors;


public interface AuctionRecordRepository extends RepositoryPort {
    AuctionRecord save(AuctionRecord record);
    Optional<AuctionRecord> findByAuctionIdAndUserId(UUID auctionId, UUID userId);
    Optional<AuctionRecord> findById(UUID id);
    List<AuctionRecord> findByAuctionIdAndStatusOrderByWinningRankAsc(UUID auctionId, AuctionRecordStatus status);
}

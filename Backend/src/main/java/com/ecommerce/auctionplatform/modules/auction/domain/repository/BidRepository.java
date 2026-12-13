package com.ecommerce.auctionplatform.modules.auction.domain.repository;

import java.util.List;
import com.ecommerce.auctionplatform.modules.auction.domain.model.Bid;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;
import java.util.UUID;
import java.util.Optional;
import java.util.stream.Collectors;


public interface BidRepository extends RepositoryPort {
    Bid save(Bid bid);
    List<Bid> findByAuctionIdOrderByBidAmountDesc(UUID auctionId);
    Optional<Bid> findTopByAuctionIdOrderByBidAmountDesc(UUID auctionId);

    int countByAuctionId(UUID auctionId);
    List<Bid> findByAuctionIdOrderByBidTimeDesc(UUID auctionId);
    void clearWinningFlag(UUID auctionId);
}
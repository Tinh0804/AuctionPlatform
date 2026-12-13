package com.ecommerce.auctionplatform.modules.auction.domain.repository;

import java.util.List;
import java.util.Optional;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionStatus;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionSearchCriteria;
import com.ecommerce.auctionplatform.shared.domain.model.PageResult;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;
import java.util.UUID;
import com.ecommerce.auctionplatform.modules.auction.domain.model.Auction;
import java.time.LocalDateTime;

public interface AuctionRepository extends RepositoryPort {
    Auction save(Auction auction);
    Optional<Auction> findById(UUID id);
    Optional<Auction> findByIdWithLock(UUID id);
    List<Auction> findByStatusInAndStartTimeBefore(List<AuctionStatus> statuses, LocalDateTime time);
    List<Auction> findByStatusInAndEndTimeBefore(List<AuctionStatus> statuses, LocalDateTime time);
    long count();

    PageResult<Auction> search(AuctionSearchCriteria criteria);

}

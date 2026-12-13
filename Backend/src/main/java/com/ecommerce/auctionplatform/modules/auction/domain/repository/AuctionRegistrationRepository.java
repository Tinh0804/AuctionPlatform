package com.ecommerce.auctionplatform.modules.auction.domain.repository;

import com.ecommerce.auctionplatform.modules.auction.domain.model.AuctionRegistration;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuctionRegistrationRepository extends RepositoryPort {
    AuctionRegistration save(AuctionRegistration registration);
    Optional<AuctionRegistration> findByAuctionIdAndUserId(UUID auctionId, UUID userId);
    List<AuctionRegistration> findByAuctionId(UUID auctionId);
    Optional<AuctionRegistration> findById(UUID id);
}

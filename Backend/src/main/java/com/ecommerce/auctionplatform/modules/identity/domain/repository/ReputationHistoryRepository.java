package com.ecommerce.auctionplatform.modules.identity.domain.repository;

import com.ecommerce.auctionplatform.modules.identity.domain.model.ReputationHistory;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.UUID;

public interface ReputationHistoryRepository extends RepositoryPort {
    ReputationHistory save(ReputationHistory history);
    List<ReputationHistory> findByUserIdOrderByCreatedAtDesc(UUID userId);
}

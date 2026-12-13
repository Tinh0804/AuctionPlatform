package com.ecommerce.auctionplatform.modules.dispute.domain.repository;

import com.ecommerce.auctionplatform.modules.dispute.domain.model.DisputeEvidence;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.UUID;

public interface DisputeEvidenceRepository extends RepositoryPort {
    DisputeEvidence save(DisputeEvidence evidence);

    List<DisputeEvidence> findByDisputeIdOrderBySortOrder(UUID disputeId);
}

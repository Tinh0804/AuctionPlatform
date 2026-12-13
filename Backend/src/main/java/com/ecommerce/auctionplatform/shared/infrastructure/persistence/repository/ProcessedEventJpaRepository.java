package com.ecommerce.auctionplatform.shared.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.shared.infrastructure.persistence.entity.ProcessedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
interface ProcessedEventJpaRepository extends JpaRepository<ProcessedEventEntity, UUID> {
    boolean existsByEventIdAndConsumerName(UUID eventId, String consumerName);
}

package com.ecommerce.auctionplatform.shared.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.shared.infrastructure.persistence.entity.DeadLetterEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
interface DeadLetterEventJpaRepository extends JpaRepository<DeadLetterEventEntity, UUID> {
}

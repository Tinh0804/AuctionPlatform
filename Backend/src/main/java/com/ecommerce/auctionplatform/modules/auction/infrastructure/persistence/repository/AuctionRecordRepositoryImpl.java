package com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionRecordStatus;
import java.util.UUID;
import com.ecommerce.auctionplatform.modules.auction.domain.model.AuctionRecord;
import com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.entity.AuctionRecordEntity;
import java.util.stream.Collectors;

import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRecordRepository;
import com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.mapper.AuctionPersistenceMapper;
import lombok.RequiredArgsConstructor;


@Component
@RequiredArgsConstructor
public class AuctionRecordRepositoryImpl implements AuctionRecordRepository {
    private final AuctionRecordJpaRepository jpaRepository;
    private final AuctionPersistenceMapper mapper;

    @Override
    public AuctionRecord save(AuctionRecord record) {
        AuctionRecordEntity entity = mapper.toEntity(record);
        AuctionRecordEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<AuctionRecord> findByAuctionIdAndUserId(UUID auctionId, UUID userId) {
        return jpaRepository.findByAuctionIdAndUserId(auctionId, userId).map(mapper::toDomain);
    }

    @Override
    public Optional<AuctionRecord> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<AuctionRecord> findByIdWithLock(UUID id) {
        return jpaRepository.findByIdWithLock(id).map(mapper::toDomain);
    }

    @Override
    public List<AuctionRecord> findByAuctionIdAndStatusOrderByWinningRankAsc(UUID auctionId, AuctionRecordStatus status) {
        return jpaRepository.findByAuctionIdAndStatusOrderByWinningRankAsc(auctionId, status)
                .stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<AuctionRecord> findByStatusAndExpiryTimeBefore(AuctionRecordStatus status, LocalDateTime time) {
        return jpaRepository.findByStatusNameAndExpiryTimeBefore(status.name(), time)
                .stream().map(mapper::toDomain).collect(Collectors.toList());
    }
}

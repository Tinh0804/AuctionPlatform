package com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.mapper;

import com.ecommerce.auctionplatform.modules.auction.domain.model.*;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionTimeWindow;
import com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.entity.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR, imports = {AuctionTimeWindow.class})
public interface AuctionPersistenceMapper {

    @Mapping(target = "timeWindow", expression = "java(entity.getStartTime() != null || entity.getEndTime() != null ? new AuctionTimeWindow(entity.getStartTime(), entity.getEndTime()) : null)")
    Auction toDomain(AuctionEntity entity);

    @Mapping(target = "startTime", source = "timeWindow.startTime")
    @Mapping(target = "endTime", source = "timeWindow.endTime")
    AuctionEntity toEntity(Auction domain);

    Bid toDomain(BidEntity entity);
    BidEntity toEntity(Bid domain);

    AuctionRecord toDomain(AuctionRecordEntity entity);
    AuctionRecordEntity toEntity(AuctionRecord domain);

    AuctionRegistration toDomain(AuctionRegistrationEntity entity);
    AuctionRegistrationEntity toEntity(AuctionRegistration domain);
}

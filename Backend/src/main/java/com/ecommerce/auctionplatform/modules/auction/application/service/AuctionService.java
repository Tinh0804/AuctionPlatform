package com.ecommerce.auctionplatform.modules.auction.application.service;

import com.ecommerce.auctionplatform.modules.auction.application.dto.command.CreateAuctionCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.command.PlaceBidCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionCreationResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionDetailResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.BidResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionImageResponse;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionCatalogPort;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionImageView;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionProductView;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionUserPort;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionUserView;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.ProductDraft;
import com.ecommerce.auctionplatform.modules.auction.domain.model.*;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.*;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.BidRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRecordRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRegistrationRepository;
import com.ecommerce.auctionplatform.shared.application.port.out.CurrentUserProvider;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import com.ecommerce.auctionplatform.shared.application.port.out.FileStoragePort;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionSchedulePort;
import com.ecommerce.auctionplatform.modules.auction.application.port.in.AuctionUseCase;
import com.ecommerce.auctionplatform.modules.auction.application.port.in.AdminAuctionUseCase;
import com.ecommerce.auctionplatform.modules.auction.application.dto.command.AdminUpdateAuctionCommand;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionProductUpdate;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.DepositReservationPort;
import com.ecommerce.auctionplatform.modules.auction.application.mapper.AuctionMapper;
import com.ecommerce.auctionplatform.modules.auction.domain.event.*;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionSearchCriteria;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionTimeWindow;
import com.ecommerce.auctionplatform.shared.application.event.DomainEventPublisher;
import com.ecommerce.auctionplatform.config.properties.AppProperties;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.LinkedHashSet;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuctionService implements AuctionUseCase, AdminAuctionUseCase {

    AuctionRepository auctionRepository;
    AuctionCatalogPort catalogPort;
    AuctionUserPort userPort;
    FileStoragePort cloudinaryService;
    CurrentUserProvider currentUserProvider;
    BidRepository bidRepository;
    AuctionRegistrationRepository auctionRegistrationRepository;
    AuctionSchedulePort schedulePort;
    AuctionRecordRepository auctionRecordRepository;
    DepositReservationPort depositReservationPort;

    DomainEventPublisher eventPublisher;
    AuctionMapper auctionMapper;
    AppProperties appProperties;

    @Transactional
    public AuctionCreationResponse createAuction(CreateAuctionCommand request) {
        AuctionUserView user = getCurrentUser();

        if (user.dateOfBirth() == null || Period.between(user.dateOfBirth(), LocalDate.now()).getYears() < 18) {
            throw new AppException(ErrorCode.USER_UNDERAGE);
        }

        if (!user.verified()) {
            throw new AppException(ErrorCode.UNVERIFIED_USER);
        }

        if (user.reputationScore() < 50) {
            throw new AppException(ErrorCode.LOW_REPUTATION);
        }

        UUID productId = catalogPort.createProduct(new ProductDraft(
                        user.id(),
                        UUID.fromString(request.getCategoryId()),
                        request.getName(),
                        request.getCondition(),
                        request.getDescription(),
                        request.getOrigin()))
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));

        if (request.getFiles() != null && !request.getFiles().isEmpty()) {
            int sortOrder = 0;
            for (var file : request.getFiles()) {
                String fileUrl = cloudinaryService.uploadFile(file, "products/" + productId);
                catalogPort.addImage(productId, fileUrl, sortOrder == 0, sortOrder);
                sortOrder++;
            }
        }

        AuctionStatus initialStatus = AuctionStatus.APPROVED;
        if (request.getStartPrice().compareTo(new BigDecimal("50000000")) >= 0) {
            initialStatus = AuctionStatus.PENDING;
        }

        Auction auction = Auction.builder()
                .userId(user.id())
                .productId(productId)
                .startPrice(request.getStartPrice())
                .currentPrice(request.getStartPrice())
                .stepPrice(request.getStepPrice())
                .depositAmount(request.getDepositAmount())
                .timeWindow(new AuctionTimeWindow(request.getStartTime(), request.getEndTime()))
                .status(initialStatus)
                .autoExtend(request.getAutoExtend() != null ? request.getAutoExtend() : false)
                .extendMinutes(request.getExtendMinutes() != null ? request.getExtendMinutes() : 0)
                .build();
        auction = auctionRepository.save(auction);

        if (initialStatus == AuctionStatus.APPROVED) {
            schedulePort.scheduleActivation(auction.getId().toString(), auction.getStartTime());
            schedulePort.scheduleClosure(auction.getId().toString(), auction.getEndTime());
        }

        return AuctionCreationResponse.builder()
                .auctionId(auction.getId())
                .message("Auction created successfully")
                .build();
    }

    public PaginatedResult<AuctionResponse> getAllAuctions(String statusStr, String categoryIdStr, PaginationRequest pagination) {
        AuctionStatus status = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try { status = AuctionStatus.valueOf(statusStr); } catch (IllegalArgumentException ignored) {}
        }
        UUID categoryId = null;
        if (categoryIdStr != null && !categoryIdStr.isBlank()) {
            try { categoryId = UUID.fromString(categoryIdStr); } catch (IllegalArgumentException ignored) {}
        }

        AuctionSearchCriteria criteria = new AuctionSearchCriteria(
                status,
                categoryId,
                pagination.page() - 1,        // Convert 1-based → 0-based cho repository
                pagination.limit(),
                pagination.sortBy(),
                pagination.ascending()
        );
        var result = auctionRepository.search(criteria);

        List<AuctionResponse> responses = result.items().stream().map(auction -> {
            AuctionProductView product = catalogPort.findProduct(auction.getProductId()).orElse(null);
            List<AuctionImageView> images = catalogPort.findImages(auction.getProductId());
            String coverImage = images.stream()
                    .filter(AuctionImageView::cover)
                    .map(AuctionImageView::url)
                    .findFirst()
                    .orElse(images.isEmpty() ? null : images.get(0).url());

            AuctionResponse res = auctionMapper.toAuctionResponse(auction);
            if (product != null) {
                res.setProductName(product.name());
                res.setCategoryName(product.categoryName());
            }
            res.setCoverImage(coverImage);
            res.setBidCount(bidRepository.countByAuctionId(auction.getId()));
            return res;
        }).toList();

        return PaginatedResult.of(responses, pagination.page(), pagination.limit(), result.totalElements());
    }

    public AuctionDetailResponse getAuctionDetail(UUID id) {
        Auction auction = getAuction(id.toString()); 
        AuctionProductView product = catalogPort.findProduct(auction.getProductId()).orElse(null);
        AuctionUserView seller = userPort.findById(auction.getUserId()).orElse(null);

        List<AuctionImageResponse> imageResponses = catalogPort.findImages(auction.getProductId()).stream()
                .map(image -> AuctionImageResponse.builder()
                        .url(image.url())
                        .isCover(image.cover())
                        .build())
                .toList();

        AuctionDetailResponse res = auctionMapper.toAuctionDetailResponse(auction);
        if (product != null) {
            res.setProductName(product.name());
            res.setCategoryName(product.categoryName());
            res.setProductOrigin(product.origin());
            res.setProductCondition(product.condition());
            res.setProductManufactureYear(product.manufactureYear());
        }
        if (seller != null) res.setSellerName(seller.name());
        res.setImages(imageResponses);
        return res;
    }

    public List<BidResponse> getAuctionBids(UUID id) {
        List<Bid> bids = bidRepository.findByAuctionIdOrderByBidTimeDesc(id);
        if (bids.isEmpty()) {
            return List.of();
        }
        java.util.Set<UUID> userIds = bids.stream().map(Bid::getUserId).collect(java.util.stream.Collectors.toSet());
        java.util.Map<UUID, AuctionUserView> users = userPort.findByIds(userIds);

        return bids.stream()
                .map(bid -> {
                    BidResponse res = auctionMapper.toBidResponse(bid);
                    AuctionUserView user = users.get(bid.getUserId());
                    if (user != null) {
                        res.setBidderName(user.name());
                    }
                    return res;
                })
                .toList();
    }

    @Transactional
    public BidResponse placeBid(UUID auctionId, PlaceBidCommand request) {
        AuctionUserView user = getCurrentUser();
        // Validation logic
        Auction auction = auctionRepository.findByIdWithLock(auctionId)
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);

        if (auction.getUserId().equals(user.id())) {
            throw new com.ecommerce.auctionplatform.modules.auction.domain.exception.CannotBidOwnAuctionException();
        }

        if (auction.getDepositAmount().compareTo(BigDecimal.ZERO) > 0) {
            AuctionRegistration reg = auctionRegistrationRepository
                    .findByAuctionIdAndUserId(auctionId, user.id())
                    .orElse(null);

            if (reg == null) {
                depositReservationPort.reserveDeposit(user.id(), auctionId, auction.getDepositAmount());

                reg = AuctionRegistration.builder()
                        .auction(auction)
                        .userId(user.id())
                        .depositAmount(auction.getDepositAmount())
                        .depositStatus(DepositStatus.PAID)
                        .build();
                auctionRegistrationRepository.save(reg);
            }
        }

        // Ghi lại giờ kết thúc trước khi domain xử lý để phát hiện anti-snipe extension
        LocalDateTime endTimeBefore = auction.getEndTime();

        // Delegate to rich domain model
        auction.acceptBid(request.getBidAmount(), user.id());
        auctionRepository.save(auction);

        // Phát tán các Domain Event được tích lũy bên trong Aggregate
        auction.pullDomainEvents().forEach(eventPublisher::publish);

        LocalDateTime newEndTime = auction.getEndTime();
        boolean extended = endTimeBefore != null
                && newEndTime != null
                && newEndTime.isAfter(endTimeBefore);

        Bid bid = Bid.builder()
                .auction(auction)
                .userId(user.id())
                .bidAmount(request.getBidAmount())
                .isWinning(true)
                .triggeredExtend(extended)
                .newEndTime(extended ? newEndTime : null)
                .build();
        bid = bidRepository.save(bid);

        auctionRepository.save(auction);

        // Anti-snipe: Redis key đóng phiên phải được dời theo giờ kết thúc mới.
        // Nếu bỏ bước này, key cũ vẫn hết hạn đúng giờ gốc và phiên bị đóng sớm.
        if (extended) {
            schedulePort.scheduleClosure(auction.getId().toString(), newEndTime);
            log.info("Auction {} auto-extended to {}", auction.getId(), newEndTime);
        }

        BidResponse res = auctionMapper.toBidResponse(bid);
        res.setBidderName(user.name());
        return res;
    }

    @Transactional
    public void activateAuction(String auctionId) {
        Auction auction = getAuction(auctionId);
        auction.activate(); // Rich domain logic
        auctionRepository.save(auction);
    }

    @Transactional
    public void closeAuction(String auctionId) {
        // Dùng lock để không đóng phiên đúng lúc một bid khác đang được ghi.
        Auction auction = auctionRepository.findByIdWithLock(UUID.fromString(auctionId))
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);

        if (auction.getStatus() != AuctionStatus.ACTIVE && auction.getStatus() != AuctionStatus.EXTENDED) {
            return;
        }

        // Guard chống đóng sớm: key Redis có thể là key cũ (trước khi anti-snipe gia hạn)
        // hoặc message hết hạn được giao trễ. Nếu giờ kết thúc thực tế vẫn ở tương lai,
        // dời lại lịch đóng thay vì chốt phiên non.
        LocalDateTime endTime = auction.getEndTime();
        if (endTime != null && LocalDateTime.now().isBefore(endTime)) {
            schedulePort.scheduleClosure(auctionId, endTime);
            log.info("Ignored early close for auction {}; rescheduled to {}", auctionId, endTime);
            return;
        }

        List<Bid> bids = bidRepository.findByAuctionIdOrderByBidAmountDesc(auction.getId());

        if (bids.isEmpty()) {
            auction.close(false); // Rich domain logic
            auctionRepository.save(auction);
            auction.pullDomainEvents().forEach(eventPublisher::publish);
        } else {
            auction.close(true); // Rich domain logic
            auctionRepository.save(auction);

            // Handle top bids and emit Winner event
            int maxRanks = Math.min(3, bids.size());
            LocalDateTime paymentDeadline = LocalDateTime.now().plusHours(48);

            List<Bid> uniqueTopBids = new ArrayList<>();
            Set<UUID> seenUsers = new LinkedHashSet<>();
            for (Bid b : bids) {
                if (seenUsers.add(b.getUserId())) {
                    uniqueTopBids.add(b);
                    if (uniqueTopBids.size() >= maxRanks) break;
                }
            }

            for (int i = 0; i < uniqueTopBids.size(); i++) {
                Bid topBid = uniqueTopBids.get(i);
                int rank = i + 1;
                AuctionRecordStatus recordStatus = (rank == 1)
                        ? AuctionRecordStatus.PENDING_PAYMENT
                        : AuctionRecordStatus.LOSE;

                AuctionRecord record = AuctionRecord.builder()
                        .auction(auction)
                        .userId(topBid.getUserId())
                        .bid(topBid)
                        .winningRank(rank)
                        .finalPrice(topBid.getBidAmount())
                        .status(recordStatus)
                        .expiryTime(paymentDeadline)
                        .build();
                auctionRecordRepository.save(record);

                if (rank == 1) {
                    schedulePort.schedulePaymentExpiry(record.getId().toString(), paymentDeadline);
                    eventPublisher.publish(new AuctionEndedEvent(auction.getId(), topBid.getUserId(), topBid.getBidAmount()));
                }
            }
        }
    }

    @Override
    @Transactional
    public void updateAuctionStatus(UUID id, String status) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);
        AuctionStatus newStatus;
        try {
            newStatus = AuctionStatus.valueOf(status.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new AppException(ErrorCode.BAD_REQUEST);
        }
        auction.review(newStatus);
        auctionRepository.save(auction);
        catalogPort.reviewProduct(auction.getProductId(), newStatus == AuctionStatus.APPROVED);
        if (newStatus == AuctionStatus.APPROVED) {
            schedulePort.scheduleActivation(auction.getId().toString(), auction.getStartTime());
            schedulePort.scheduleClosure(auction.getId().toString(), auction.getEndTime());
        }
    }

    @Override
    @Transactional
    public void updateAuction(UUID id, AdminUpdateAuctionCommand command) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);
        auction.updateBeforeStart(
                command.description(),
                command.startPrice(),
                command.stepPrice(),
                command.depositAmount(),
                command.startTime(),
                command.endTime());
        catalogPort.updateProduct(auction.getProductId(), new AuctionProductUpdate(
                command.name(),
                command.origin(),
                command.condition(),
                command.manufactureYear(),
                command.categoryId()));
        auctionRepository.save(auction);
    }

    @Override
    @Transactional
    public void deleteAuction(UUID id) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);
        auction.cancelByAdmin();
        auctionRepository.save(auction);
        catalogPort.reviewProduct(auction.getProductId(), false);
    }

    private AuctionUserView getCurrentUser(){
        UUID profileId = currentUserProvider.currentProfileId().orElseThrow(
                () -> new AppException(ErrorCode.UNAUTHORIZED));
        return userPort.findById(profileId).orElseThrow(
                () -> new AppException(ErrorCode.UNAUTHORIZED)
        );
    }

    private Auction getAuction(String auctionId){
        return auctionRepository.findById(UUID.fromString(auctionId))
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);
    }

    public AuctionRecord getAuctionRecord(UUID id) {
        return auctionRecordRepository.findById(id)
                .orElseThrow(com.ecommerce.auctionplatform.modules.auction.domain.exception.AuctionNotFoundException::new);
    }

    @Transactional
    public void processAllStuckEntities() {
        // ... (Keep existing implementation simplified)
    }

    @Transactional
    public void handleOneAbandonedRecord(AuctionRecord record) {
        Auction auction = record.getAuction();
        UUID abandonerId = record.getUserId();

        record.cancel();
        auctionRecordRepository.save(record);

        // Publish event so Payment module handles deposit logic
        AuctionRegistration reg = auctionRegistrationRepository
                .findByAuctionIdAndUserId(auction.getId(), abandonerId)
                .orElse(null);

        if (reg != null && reg.getDepositStatus() == DepositStatus.PAID) {
            eventPublisher.publish(new DepositForfeitedEvent(auction.getId(), abandonerId, reg.getDepositAmount()));
            reg.forfeitDeposit();
            auctionRegistrationRepository.save(reg);
        }

        // Find next standby bidder
        List<AuctionRecord> standbyRecords = auctionRecordRepository
                .findByAuctionIdAndStatusOrderByWinningRankAsc(auction.getId(), AuctionRecordStatus.LOSE);

        if (!standbyRecords.isEmpty()) {
            AuctionRecord nextRecord = standbyRecords.get(0);
            LocalDateTime newDeadline = LocalDateTime.now().plusHours(48);
            nextRecord.promote(newDeadline);
            auctionRecordRepository.save(nextRecord);
            
            schedulePort.schedulePaymentExpiry(nextRecord.getId().toString(), newDeadline);
            eventPublisher.publish(new WinnerPromotedEvent(auction.getId(), nextRecord.getUserId(), newDeadline));
        } else {
            auction.close(false);
            auctionRepository.save(auction);
            eventPublisher.publish(new AuctionFailedEvent(auction.getId(), "no_more_bidders"));
        }
    }

    @Transactional
    public void handlePaymentExpiry(UUID recordId) {
        AuctionRecord record = getAuctionRecord(recordId);
        if (record.getStatus() == AuctionRecordStatus.PENDING_PAYMENT) {
            handleOneAbandonedRecord(record);
        }
    }
}

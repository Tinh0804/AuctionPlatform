package com.ecommerce.auctionplatform.modules.auction.application.service;

import com.ecommerce.auctionplatform.config.properties.AppProperties;
import com.ecommerce.auctionplatform.modules.auction.application.dto.command.PlaceBidCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.BidResponse;
import com.ecommerce.auctionplatform.modules.auction.application.mapper.AuctionMapper;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionCatalogPort;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionSchedulePort;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionUserPort;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.AuctionUserView;
import com.ecommerce.auctionplatform.modules.auction.application.port.out.DepositReservationPort;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionStatus;
import com.ecommerce.auctionplatform.modules.auction.domain.model.Auction;
import com.ecommerce.auctionplatform.modules.auction.domain.model.Bid;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRecordRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRegistrationRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.AuctionRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.repository.BidRepository;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionTimeWindow;
import com.ecommerce.auctionplatform.shared.application.event.DomainEventPublisher;
import com.ecommerce.auctionplatform.shared.application.port.out.CurrentUserProvider;
import com.ecommerce.auctionplatform.shared.application.port.out.FileStoragePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuctionServiceAntiSnipeTest {

    @Mock AuctionRepository auctionRepository;
    @Mock AuctionCatalogPort catalogPort;
    @Mock AuctionUserPort userPort;
    @Mock FileStoragePort fileStoragePort;
    @Mock CurrentUserProvider currentUserProvider;
    @Mock BidRepository bidRepository;
    @Mock AuctionRegistrationRepository auctionRegistrationRepository;
    @Mock AuctionSchedulePort schedulePort;
    @Mock AuctionRecordRepository auctionRecordRepository;
    @Mock DepositReservationPort depositReservationPort;
    @Mock DomainEventPublisher eventPublisher;
    @Mock AuctionMapper auctionMapper;

    AuctionService auctionService;

    private final UUID auctionId = UUID.randomUUID();
    private final UUID bidderId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        // AppProperties là record final nên không mock được; dùng instance thật.
        auctionService = new AuctionService(
                auctionRepository,
                catalogPort,
                userPort,
                fileStoragePort,
                currentUserProvider,
                bidRepository,
                auctionRegistrationRepository,
                schedulePort,
                auctionRecordRepository,
                depositReservationPort,
                eventPublisher,
                auctionMapper,
                new AppProperties(20, 7));

        when(currentUserProvider.currentProfileId()).thenReturn(Optional.of(bidderId));
        when(userPort.findById(bidderId)).thenReturn(Optional.of(
                new AuctionUserView(bidderId, "Bidder", LocalDate.now().minusYears(30), true, 100)));
        when(auctionMapper.toBidResponse(any())).thenReturn(BidResponse.builder().build());
        when(auctionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(bidRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void placeBidReschedulesClosureWhenAntiSnipeExtendsTheAuction() {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(2);
        Auction auction = activeAuction(endTime, 5);
        when(auctionRepository.findByIdWithLock(auctionId)).thenReturn(Optional.of(auction));

        auctionService.placeBid(auctionId, PlaceBidCommand.builder()
                .bidAmount(new BigDecimal("150"))
                .build());

        LocalDateTime expectedEndTime = endTime.plusMinutes(5);
        assertThat(auction.getEndTime()).isEqualTo(expectedEndTime);
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ACTIVE);

        verify(schedulePort).scheduleClosure(auctionId.toString(), expectedEndTime);

        ArgumentCaptor<Bid> bidCaptor = ArgumentCaptor.forClass(Bid.class);
        verify(bidRepository).save(bidCaptor.capture());
        assertThat(bidCaptor.getValue().getTriggeredExtend()).isTrue();
        assertThat(bidCaptor.getValue().getNewEndTime()).isEqualTo(expectedEndTime);
    }

    @Test
    void placeBidDoesNotTouchScheduleWhenAuctionIsNotExtended() {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(30);
        Auction auction = activeAuction(endTime, 5);
        when(auctionRepository.findByIdWithLock(auctionId)).thenReturn(Optional.of(auction));

        auctionService.placeBid(auctionId, PlaceBidCommand.builder()
                .bidAmount(new BigDecimal("150"))
                .build());

        verify(schedulePort, never()).scheduleClosure(any(), any());
        assertThat(auction.getEndTime()).isEqualTo(endTime);
    }

    @Test
    void closeAuctionReschedulesInsteadOfClosingWhenTheKeyIsStale() {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(10);
        Auction auction = activeAuction(endTime, 5);
        when(auctionRepository.findByIdWithLock(auctionId)).thenReturn(Optional.of(auction));

        auctionService.closeAuction(auctionId.toString());

        verify(schedulePort).scheduleClosure(auctionId.toString(), endTime);
        verify(auctionRepository, never()).save(any());
        verify(bidRepository, never()).findByAuctionIdOrderByBidAmountDesc(any());
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ACTIVE);
    }

    @Test
    void closeAuctionClosesWhenTheDeadlineHasPassed() {
        LocalDateTime endTime = LocalDateTime.now().minusMinutes(1);
        Auction auction = activeAuction(endTime, 5);
        when(auctionRepository.findByIdWithLock(auctionId)).thenReturn(Optional.of(auction));
        when(bidRepository.findByAuctionIdOrderByBidAmountDesc(auctionId)).thenReturn(List.of());

        auctionService.closeAuction(auctionId.toString());

        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.FAILED);
        verify(schedulePort, never()).scheduleClosure(eq(auctionId.toString()), any());
    }

    private Auction activeAuction(LocalDateTime endTime, int extendMinutes) {
        return Auction.builder()
                .id(auctionId)
                .userId(UUID.randomUUID())
                .startPrice(new BigDecimal("100"))
                .currentPrice(new BigDecimal("100"))
                .stepPrice(new BigDecimal("10"))
                .depositAmount(BigDecimal.ZERO)
                .timeWindow(new AuctionTimeWindow(LocalDateTime.now().minusHours(1), endTime))
                .status(AuctionStatus.ACTIVE)
                .autoExtend(true)
                .extendMinutes(extendMinutes)
                .build();
    }
}

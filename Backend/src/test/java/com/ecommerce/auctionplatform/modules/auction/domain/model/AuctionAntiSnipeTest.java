package com.ecommerce.auctionplatform.modules.auction.domain.model;

import com.ecommerce.auctionplatform.modules.auction.domain.event.BidPlacedEvent;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionStatus;
import com.ecommerce.auctionplatform.modules.auction.domain.exception.BidTooLowException;
import com.ecommerce.auctionplatform.modules.auction.domain.valueobject.AuctionTimeWindow;
import com.ecommerce.auctionplatform.shared.domain.event.DomainEvent;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Anti-snipe: bid trong 5 phút cuối phải kéo dài endTime, giữ phiên ở trạng thái ACTIVE
 * và cho phép các bid tiếp theo (kể cả phiên legacy còn status EXTENDED).
 */
class AuctionAntiSnipeTest {

    private static final UUID AUCTION_ID = UUID.randomUUID();
    private static final UUID BIDDER_ID = UUID.randomUUID();

    @Test
    void bidNearEndExtendsWindowAndKeepsAuctionActive() {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(2);
        Auction auction = activeAuction(endTime, true, 5);

        auction.acceptBid(new BigDecimal("150"), BIDDER_ID);

        assertThat(auction.getEndTime()).isEqualTo(endTime.plusMinutes(5));
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ACTIVE);

        List<DomainEvent> events = auction.pullDomainEvents();
        assertThat(events).hasSize(1);
        assertThat(events.get(0)).isInstanceOf(BidPlacedEvent.class);
        BidPlacedEvent event = (BidPlacedEvent) events.get(0);
        assertThat(event.newEndTime()).isEqualTo(endTime.plusMinutes(5));
        assertThat(event.extended()).isTrue();
    }

    @Test
    void auctionCanKeepReceivingBidsAfterAnExtension() {
        Auction auction = activeAuction(LocalDateTime.now().plusMinutes(2), true, 5);

        auction.acceptBid(new BigDecimal("150"), BIDDER_ID);
        auction.acceptBid(new BigDecimal("160"), UUID.randomUUID());

        // Trọng tâm: gia hạn không được chặn bid kế tiếp và phiên vẫn hiển thị là ACTIVE.
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ACTIVE);
        assertThat(auction.getCurrentPrice()).isEqualByComparingTo("160");
    }

    @Test
    void legacyExtendedStatusStillAcceptsBids() {
        Auction auction = Auction.builder()
                .id(AUCTION_ID)
                .userId(UUID.randomUUID())
                .startPrice(new BigDecimal("100"))
                .currentPrice(new BigDecimal("100"))
                .stepPrice(new BigDecimal("10"))
                .depositAmount(BigDecimal.ZERO)
                .timeWindow(new AuctionTimeWindow(
                        LocalDateTime.now().minusHours(1),
                        LocalDateTime.now().plusMinutes(30)))
                .status(AuctionStatus.EXTENDED)
                .autoExtend(false)
                .extendMinutes(0)
                .build();

        auction.acceptBid(new BigDecimal("150"), BIDDER_ID);

        assertThat(auction.getCurrentPrice()).isEqualByComparingTo("150");
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ACTIVE);
    }

    @Test
    void bidOutsideTheExtensionWindowDoesNotChangeEndTime() {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(30);
        Auction auction = activeAuction(endTime, true, 5);

        auction.acceptBid(new BigDecimal("150"), BIDDER_ID);

        assertThat(auction.getEndTime()).isEqualTo(endTime);
        BidPlacedEvent event = (BidPlacedEvent) auction.pullDomainEvents().get(0);
        assertThat(event.newEndTime()).isNull();
        assertThat(event.extended()).isFalse();
    }

    @Test
    void bidBelowMinimumStepIsRejected() {
        Auction auction = activeAuction(LocalDateTime.now().plusMinutes(30), true, 5);

        assertThatThrownBy(() -> auction.acceptBid(new BigDecimal("105"), BIDDER_ID))
                .isInstanceOf(BidTooLowException.class);
    }

    private Auction activeAuction(LocalDateTime endTime, boolean autoExtend, int extendMinutes) {
        return Auction.builder()
                .id(AUCTION_ID)
                .userId(UUID.randomUUID())
                .startPrice(new BigDecimal("100"))
                .currentPrice(new BigDecimal("100"))
                .stepPrice(new BigDecimal("10"))
                .depositAmount(BigDecimal.ZERO)
                .timeWindow(new AuctionTimeWindow(LocalDateTime.now().minusHours(1), endTime))
                .status(AuctionStatus.ACTIVE)
                .autoExtend(autoExtend)
                .extendMinutes(extendMinutes)
                .build();
    }
}

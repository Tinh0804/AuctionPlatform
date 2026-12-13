package com.ecommerce.auctionplatform.modules.auction.infrastructure.persistence.entity;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.*;
import com.ecommerce.auctionplatform.modules.auction.domain.model.*;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "auctions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuctionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Column(name = "product_id", nullable = false)
    UUID productId;

    @Column(name = "start_price", nullable = false, precision = 18, scale = 2)
    BigDecimal startPrice;

    @Column(name = "current_price", nullable = false, precision = 18, scale = 2)
    BigDecimal currentPrice;

    @Column(name = "step_price", nullable = false, precision = 18, scale = 2)
    BigDecimal stepPrice;

    @Column(name = "deposit_amount", nullable = false, precision = 18, scale = 2)
    BigDecimal depositAmount;

    @Column(name = "reserve_price", precision = 18, scale = 2)
    BigDecimal reservePrice;

    @Column(name = "buy_now_price", precision = 18, scale = 2)
    BigDecimal buyNowPrice;

    @Column(name = "platform_fee", precision = 18, scale = 2)
    BigDecimal platformFee;

    @Column(name = "cancellation_fee", precision = 18, scale = 2)
    BigDecimal cancellationFee;

    @Column(name = "start_time", nullable = false)
    LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    LocalDateTime endTime;

    @Builder.Default
    @Column(name = "status", nullable = false, columnDefinition = "auction_status")
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    AuctionStatus status = AuctionStatus.PENDING;

    @Column(length = 2000)
    String description;

    @Builder.Default
    @Column(name = "auto_extend")
    Boolean autoExtend = false;

    @Builder.Default
    @Column(name = "extend_minutes")
    Integer extendMinutes = 0;

    @Builder.Default
    @Column(name = "created_at", updatable = false)
    LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    LocalDateTime updatedAt;

    @Version
    @Column(name = "version")
    Long version;

    }

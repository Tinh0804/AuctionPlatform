package com.ecommerce.auctionplatform.modules.payment.domain.model;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.OrderStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.modules.payment.domain.event.OrderCompletedEvent;
import com.ecommerce.auctionplatform.modules.payment.domain.exception.OrderAlreadyReviewedException;
import com.ecommerce.auctionplatform.modules.payment.domain.exception.OrderNotEligibleForReviewException;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;
import com.ecommerce.auctionplatform.shared.domain.model.AggregateRoot;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Order extends AggregateRoot {
    public void markAsPaid() {
        if (this.status != OrderStatus.PENDING_PAYMENT) {
            throw new DomainException(PaymentDomainErrorCode.INVALID_ORDER_TRANSITION,
                    "Order cannot transition to PAID from " + this.status);
        }
        this.status = OrderStatus.PAID;
        touch();
    }

    public void markAsCompleted() {
        if (this.status != OrderStatus.PAID
                && this.status != OrderStatus.SHIPPING
                && this.status != OrderStatus.DISPUTED) {
            throw new DomainException(PaymentDomainErrorCode.INVALID_ORDER_TRANSITION,
                    "Order cannot transition to COMPLETED from " + this.status);
        }
        this.status = OrderStatus.COMPLETED;
        touch();
    }

    public void markAsCompleted(int rating, BigDecimal netAmount) {
        markAsCompleted();
        if (this.id != null) {
            addDomainEvent(new OrderCompletedEvent(this.id, this.sellerId, rating, netAmount));
        }
    }

    public void markAsShipping() {
        if (this.status != OrderStatus.PAID) {
            throw new DomainException(PaymentDomainErrorCode.INVALID_ORDER_TRANSITION,
                    "Order cannot transition to SHIPPING from " + this.status);
        }
        this.status = OrderStatus.SHIPPING;
        touch();
    }

    public void cancel() {
        if (this.status == OrderStatus.COMPLETED || this.status == OrderStatus.CANCELLED) {
            throw new DomainException(PaymentDomainErrorCode.INVALID_ORDER_TRANSITION,
                    "Order cannot be cancelled from " + this.status);
        }
        this.status = OrderStatus.CANCELLED;
        touch();
    }

    public void markAsDisputed() {
        if (this.status != OrderStatus.PAID && this.status != OrderStatus.SHIPPING) {
            throw new DomainException(PaymentDomainErrorCode.INVALID_ORDER_TRANSITION,
                    "Order cannot transition to DISPUTED from " + this.status);
        }
        this.status = OrderStatus.DISPUTED;
        touch();
    }
    public void updateShippingInfo(String tracking, String provider) {
        this.trackingCode = tracking;
        this.shippingProvider = provider;
        touch();
    }
    public void addReview(int rating, String review) {
        if (rating < 1 || rating > 5) {
            throw new OrderNotEligibleForReviewException();
        }
        if (this.ratingScore != null) {
            throw new OrderAlreadyReviewedException();
        }
        this.ratingScore = rating;
        this.reviewContent = review;
        this.reviewDate = LocalDateTime.now();
        touch();
    }

    private void touch() { this.updatedAt = LocalDateTime.now(); }

    UUID id;

    UUID auctionRecordId;

    UUID buyerId;

    UUID sellerId;

    BigDecimal totalAmount;

    @Builder.Default
    OrderStatus status = OrderStatus.PENDING_PAYMENT;

    String meetingAddress;

    LocalDateTime meetingTime;

    LocalDateTime metAt;

    String note;

    Integer ratingScore;

    String reviewContent;

    LocalDateTime reviewDate;

    String trackingCode;

    String shippingProvider;

    @Builder.Default
    LocalDateTime createdAt = LocalDateTime.now();

    @Builder.Default
    LocalDateTime updatedAt = LocalDateTime.now();

    Long version;
}

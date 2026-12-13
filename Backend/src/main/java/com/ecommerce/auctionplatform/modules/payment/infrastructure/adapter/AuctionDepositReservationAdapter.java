package com.ecommerce.auctionplatform.modules.payment.infrastructure.adapter;

import com.ecommerce.auctionplatform.modules.auction.application.port.out.DepositReservationPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.AuctionPaymentEventUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AuctionDepositReservationAdapter implements DepositReservationPort {
    private final AuctionPaymentEventUseCase auctionPaymentEventUseCase;

    @Override
    public void reserveDeposit(UUID userId, UUID auctionId, BigDecimal amount) {
        auctionPaymentEventUseCase.reserveDeposit(userId, auctionId, amount);
    }
}

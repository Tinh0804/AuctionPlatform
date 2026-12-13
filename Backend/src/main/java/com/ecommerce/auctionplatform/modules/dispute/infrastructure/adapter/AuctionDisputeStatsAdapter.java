package com.ecommerce.auctionplatform.modules.dispute.infrastructure.adapter;

import com.ecommerce.auctionplatform.modules.auction.application.port.out.DisputeStatsPort;
import com.ecommerce.auctionplatform.modules.dispute.application.port.in.DisputeStatisticsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuctionDisputeStatsAdapter implements DisputeStatsPort {
    private final DisputeStatisticsUseCase disputeStatisticsUseCase;

    @Override
    public long countDisputes() {
        return disputeStatisticsUseCase.countDisputes();
    }
}

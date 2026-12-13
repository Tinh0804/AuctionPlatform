package com.ecommerce.auctionplatform.modules.auction.infrastructure.adapter;

import com.ecommerce.auctionplatform.modules.auction.application.port.out.UserStatsPort;
import com.ecommerce.auctionplatform.modules.identity.application.port.in.UserStatisticsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuctionUserStatsAdapter implements UserStatsPort {
    private final UserStatisticsUseCase userStatisticsUseCase;

    @Override
    public long countUsers() {
        return userStatisticsUseCase.countUsers();
    }
}

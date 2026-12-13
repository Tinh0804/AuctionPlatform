package com.ecommerce.auctionplatform.modules.auction.application.port.in;

import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AdminStatsResponse;

public interface AdminStatsUseCase {
    AdminStatsResponse getOverviewStats(String period);
}

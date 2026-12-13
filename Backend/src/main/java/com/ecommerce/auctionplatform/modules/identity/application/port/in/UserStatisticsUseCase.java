package com.ecommerce.auctionplatform.modules.identity.application.port.in;

/**
 * Public application contract for statistics consumers outside the user context.
 */
public interface UserStatisticsUseCase {
    long countUsers();
}

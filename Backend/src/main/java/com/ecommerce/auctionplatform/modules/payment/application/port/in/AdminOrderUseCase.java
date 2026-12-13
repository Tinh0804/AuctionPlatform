package com.ecommerce.auctionplatform.modules.payment.application.port.in;

import com.ecommerce.auctionplatform.modules.payment.application.dto.response.OrderResponse;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;

import java.util.UUID;

public interface AdminOrderUseCase {
    PaginatedResult<OrderResponse> getAllOrders(String status, PaginationRequest pagination);

    OrderResponse getOrderDetail(UUID id);

    OrderResponse cancelOrder(UUID id);

    OrderResponse forcePayOrder(UUID id);
}

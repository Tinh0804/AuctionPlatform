package com.ecommerce.auctionplatform.modules.payment.presentation.rest;

import com.ecommerce.auctionplatform.modules.payment.application.port.in.AdminOrderUseCase;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.OrderResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.mapper.PaymentResponseMapper;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {
    private final AdminOrderUseCase adminOrderUseCase;
    private final PaymentResponseMapper responseMapper;

    @GetMapping
    public PaginatedResult<OrderResponse> getAllOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return adminOrderUseCase
                .getAllOrders(status, new PaginationRequest(page, limit, "createdAt", false))
                .map(responseMapper::toOrderResponse);
    }

    @GetMapping("/{id}")
    public OrderResponse getOrderDetail(@PathVariable UUID id) {
        return responseMapper.toOrderResponse(adminOrderUseCase.getOrderDetail(id));
    }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancelOrder(@PathVariable UUID id) {
        return responseMapper.toOrderResponse(adminOrderUseCase.cancelOrder(id));
    }

    @PostMapping("/{id}/pay")
    public OrderResponse forcePayOrder(@PathVariable UUID id) {
        return responseMapper.toOrderResponse(adminOrderUseCase.forcePayOrder(id));
    }
}

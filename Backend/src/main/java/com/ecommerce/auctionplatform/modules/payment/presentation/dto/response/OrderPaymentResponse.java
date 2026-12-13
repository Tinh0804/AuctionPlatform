package com.ecommerce.auctionplatform.modules.payment.presentation.dto.response;

public record OrderPaymentResponse(
        String status,
        String paymentUrl,
        OrderResponse order
) {
}

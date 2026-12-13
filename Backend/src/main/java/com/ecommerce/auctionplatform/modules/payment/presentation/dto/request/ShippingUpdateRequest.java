package com.ecommerce.auctionplatform.modules.payment.presentation.dto.request;

public record ShippingUpdateRequest(String trackingCode, String shippingProvider) {
}

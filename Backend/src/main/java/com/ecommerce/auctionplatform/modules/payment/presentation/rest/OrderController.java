package com.ecommerce.auctionplatform.modules.payment.presentation.rest;

import com.ecommerce.auctionplatform.modules.payment.application.dto.command.CompleteOrderCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.InitiateOrderPaymentCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.PayEscrowCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.UpdateShippingCommand;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderUseCase;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.EscrowPaymentRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.OrderPaymentRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.ReviewRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.ShippingUpdateRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.OrderPaymentResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.OrderResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.mapper.PaymentResponseMapper;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderController {

    OrderUseCase orderService;
    PaymentResponseMapper responseMapper;

    @GetMapping("/me/purchases")
    public List<OrderResponse> getMyPurchases() {
        return responseMapper.toOrderResponses(orderService.getMyPurchases());
    }

    @GetMapping("/me/sales")
    public List<OrderResponse> getMySales() {
        return responseMapper.toOrderResponses(orderService.getMySales());
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrderDetail(@PathVariable UUID orderId) {
        return responseMapper.toOrderResponse(orderService.getOrderDetail(orderId));
    }

    @PostMapping("/{orderId}/initiate-payment")
    public OrderPaymentResponse initiatePayment(
            @PathVariable UUID orderId,
            @RequestBody @Valid OrderPaymentRequest request) {
        return responseMapper.toOrderPaymentResponse(
                orderService.initiateOrderPayment(orderId, InitiateOrderPaymentCommand.builder()
                        .paymentMethod(request.paymentMethod())
                        .pinCode(request.pinCode())
                        .returnUrl(request.returnUrl())
                        .build()));
    }

    @PostMapping("/{orderId}/pay")
    public OrderResponse payOrderWithEscrow(@PathVariable UUID orderId, @RequestBody EscrowPaymentRequest request) {
        return responseMapper.toOrderResponse(
                orderService.payOrderWithEscrow(orderId, PayEscrowCommand.builder()
                        .pinCode(request.pinCode())
                        .build()));
    }

    @PostMapping("/{orderId}/confirm-delivery")
    public OrderResponse confirmDeliveryAndReleaseEscrow(@PathVariable UUID orderId) {
        return responseMapper.toOrderResponse(
                orderService.confirmDeliveryAndReleaseEscrow(orderId));
    }

    @PostMapping("/{orderId}/shipping")
    public OrderResponse updateShippingInfo(@PathVariable UUID orderId, @RequestBody ShippingUpdateRequest request) {
        return responseMapper.toOrderResponse(
                orderService.updateShippingInfo(orderId, UpdateShippingCommand.builder()
                        .trackingCode(request.trackingCode())
                        .shippingProvider(request.shippingProvider())
                        .build()));
    }

    @PostMapping("/{orderId}/complete")
    public OrderResponse completeOrderWithReview(
            @PathVariable UUID orderId,
            @RequestBody @Valid ReviewRequest request) {
        return responseMapper.toOrderResponse(
                orderService.completeOrderWithReview(orderId, CompleteOrderCommand.builder()
                        .rating(request.rating())
                        .comment(request.comment())
                        .build()));
    }
}

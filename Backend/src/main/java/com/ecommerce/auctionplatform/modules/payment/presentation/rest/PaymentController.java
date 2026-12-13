package com.ecommerce.auctionplatform.modules.payment.presentation.rest;

import com.ecommerce.auctionplatform.modules.payment.application.dto.command.PaymentCommand;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.PaymentUseCase;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentMethod;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.request.PaymentRequest;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.PaymentCallbackResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.dto.response.PaymentResponse;
import com.ecommerce.auctionplatform.modules.payment.presentation.mapper.PaymentResponseMapper;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentController {

    PaymentUseCase paymentUseCase;
    PaymentResponseMapper responseMapper;

    @PostMapping("/momo/create")
    public PaymentResponse createMoMoPayment(@Valid @RequestBody PaymentRequest request) {
        return responseMapper.toPaymentResponse(
                paymentUseCase.createPayment(toCommand(request, PaymentMethod.MOMO)));
    }

    @PostMapping("/momo/callback")
    public ResponseEntity<PaymentCallbackResponse> moMoCallback(@RequestBody Map<String, Object> callbackData) {
        Map<String, String> normalized = callbackData.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> String.valueOf(entry.getValue())));
        PaymentCallbackResponse response = responseMapper.toCallbackResponse(
                paymentUseCase.processCallback(PaymentMethod.MOMO, normalized));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/vnpay/create")
    public PaymentResponse createVNPayPayment(@Valid @RequestBody PaymentRequest request) {
        return responseMapper.toPaymentResponse(
                paymentUseCase.createPayment(toCommand(request, PaymentMethod.VNPAY)));
    }

    @GetMapping("/vnpay/callback")
    public ResponseEntity<PaymentCallbackResponse> vnPayCallback(@RequestParam Map<String, String> params) {
        PaymentCallbackResponse response = responseMapper.toCallbackResponse(
                paymentUseCase.processCallback(PaymentMethod.VNPAY, params));
        return ResponseEntity.ok(response);
    }

    private PaymentCommand toCommand(PaymentRequest request, PaymentMethod method) {
        return PaymentCommand.builder()
                .referenceId(request.getReferenceId())
                .amount(request.getAmount())
                .orderInfo(request.getOrderInfo())
                .method(method)
                .returnUrl(request.getReturnUrl())
                .notifyUrl(request.getNotifyUrl())
                .build();
    }
}

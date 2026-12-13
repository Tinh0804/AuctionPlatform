package com.ecommerce.auctionplatform.modules.payment.infrastructure.external;

import com.ecommerce.auctionplatform.config.properties.MoMoProperties;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.PaymentGatewayPort;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentMethod;
import com.ecommerce.auctionplatform.shared.infrastructure.utils.PaymentUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MoMoGatewayAdapter implements PaymentGatewayPort {
    MoMoProperties momoProperties;

    @Override
    public GatewayPaymentResult createPayment(GatewayPaymentRequest request) {
        String orderId = request.transactionId().toString();
        String amount = request.amount().toBigIntegerExact().toString();
        String orderInfo = textOrDefault(request.orderInfo(), "Nap tien vao vi");
        String redirectUrl = textOrDefault(request.returnUrl(), momoProperties.returnUrl());
        String ipnUrl = textOrDefault(request.notifyUrl(), momoProperties.notifyUrl());
        String requestId = UUID.randomUUID().toString();
        String extraData = "";

        String rawHash = "accessKey=" + momoProperties.accessKey()
                + "&amount=" + amount
                + "&extraData=" + extraData
                + "&ipnUrl=" + ipnUrl
                + "&orderId=" + orderId
                + "&orderInfo=" + orderInfo
                + "&partnerCode=" + momoProperties.partnerCode()
                + "&redirectUrl=" + redirectUrl
                + "&requestId=" + requestId
                + "&requestType=" + momoProperties.requestType();

        Map<String, Object> body = new HashMap<>();
        body.put("partnerCode", momoProperties.partnerCode());
        body.put("requestId", requestId);
        body.put("amount", amount);
        body.put("orderId", orderId);
        body.put("orderInfo", orderInfo);
        body.put("redirectUrl", redirectUrl);
        body.put("ipnUrl", ipnUrl);
        body.put("lang", "vi");
        body.put("extraData", extraData);
        body.put("requestType", momoProperties.requestType());
        body.put("autoCapture", true);
        body.put("signature", PaymentUtils.calculateHmacSHA256(rawHash, momoProperties.secretKey()));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            ResponseEntity<Map> response = new RestTemplate().postForEntity(
                    momoProperties.apiUrl(), new HttpEntity<>(body, headers), Map.class);
            Map<?, ?> responseBody = response.getBody();
            if (responseBody == null || !"0".equals(String.valueOf(responseBody.get("resultCode")))) {
                String message = responseBody == null ? "Unknown error" : String.valueOf(responseBody.get("message"));
                throw new IllegalStateException("Tạo thanh toán MoMo thất bại: " + message);
            }
            return new GatewayPaymentResult(
                    String.valueOf(responseBody.get("payUrl")),
                    orderId,
                    "Tạo link thanh toán MoMo thành công");
        } catch (RuntimeException exception) {
            log.error("Error calling MoMo API", exception);
            throw new IllegalStateException("Không thể kết nối cổng thanh toán MoMo", exception);
        }
    }

    @Override
    public GatewayCallbackResult verifyCallback(Map<String, String> data) {
        String rawHash = "accessKey=" + momoProperties.accessKey()
                + "&amount=" + data.get("amount")
                + "&extraData=" + data.get("extraData")
                + "&message=" + data.get("message")
                + "&orderId=" + data.get("orderId")
                + "&orderInfo=" + data.get("orderInfo")
                + "&orderType=" + data.get("orderType")
                + "&partnerCode=" + momoProperties.partnerCode()
                + "&payType=" + data.get("payType")
                + "&requestId=" + data.get("requestId")
                + "&responseTime=" + data.get("responseTime")
                + "&resultCode=" + data.get("resultCode")
                + "&transId=" + data.get("transId");
        boolean valid = PaymentUtils.calculateHmacSHA256(rawHash, momoProperties.secretKey())
                .equals(data.get("signature"));
        if (!valid) {
            log.warn("Rejected MoMo callback with an invalid signature for order {}", data.get("orderId"));
        }
        return new GatewayCallbackResult(
                parseUuid(data.get("orderId")),
                data.get("transId"),
                parseAmount(data.get("amount")),
                valid,
                valid && "0".equals(data.get("resultCode")),
                valid ? data.get("message") : "Chữ ký không hợp lệ",
                data.get("responseTime"),
                data.toString());
    }

    @Override
    public PaymentMethod gatewayType() {
        return PaymentMethod.MOMO;
    }

    private UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private BigDecimal parseAmount(String value) {
        try {
            return new BigDecimal(value);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private String textOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}

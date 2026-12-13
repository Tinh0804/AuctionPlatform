package com.ecommerce.auctionplatform.shared.infrastructure.logging;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor theo dõi và đo thời gian thực thi (Latency) của từng Request.
 * Quản lý vòng đời từ lúc request chạm Controller đến khi hoàn tất trả response.
 * Cảnh báo SLOW REQUEST nếu thời gian thực thi vượt ngưỡng 1000ms.
 */
@Component
@Slf4j
public class RequestTimingInterceptor implements HandlerInterceptor {

    private static final String START_TIME_ATTR = "requestStartNanos";
    private static final long SLOW_REQUEST_THRESHOLD_MS = 1000L;
    private static final String CORRELATION_ID_KEY = "correlationId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME_ATTR, System.nanoTime());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object startAttr = request.getAttribute(START_TIME_ATTR);
        if (!(startAttr instanceof Long startNanos)) {
            return;
        }

        long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
        String correlationId = MDC.get(CORRELATION_ID_KEY);
        String handlerName = extractHandlerName(handler);

        if (durationMs >= SLOW_REQUEST_THRESHOLD_MS) {
            log.warn("⚠️ SLOW REQUEST DETECTED: method={} uri={} status={} duration_ms={} handler={} correlation_id={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs, handlerName, correlationId);
        } else {
            log.info("Request completed: method={} uri={} status={} duration_ms={} handler={} correlation_id={}",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), durationMs, handlerName, correlationId);
        }
    }

    private String extractHandlerName(Object handler) {
        if (handler instanceof HandlerMethod handlerMethod) {
            return handlerMethod.getBeanType().getSimpleName() + "#" + handlerMethod.getMethod().getName();
        }
        return handler != null ? handler.toString() : "UnknownHandler";
    }
}

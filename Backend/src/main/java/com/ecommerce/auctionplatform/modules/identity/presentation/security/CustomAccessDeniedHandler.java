package com.ecommerce.auctionplatform.modules.identity.presentation.security;

import com.ecommerce.auctionplatform.shared.presentation.utils.Translator;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;

/**
 * Xử lý lỗi 403 Forbidden khi người dùng đã đăng nhập nhưng không có quyền truy cập 
 * (ví dụ User thường cố truy cập endpoint của Admin).
 * Định dạng chuẩn RFC 9457 ProblemDetail kèm theo correlation_id.
 */
@Component
@RequiredArgsConstructor
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private static final String URL_PROBLEM = "https://api.auctionplatform.com/problems/forbidden";
    private static final String CORRELATION_ID_KEY = "correlationId";

    private final ObjectMapper objectMapper;

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                Translator.getOrDefault(
                        "error.forbidden",
                        "Bạn không có quyền thực hiện hành động này hoặc truy cập tài nguyên được yêu cầu")
        );
        problemDetail.setTitle("Forbidden");
        problemDetail.setType(URI.create(URL_PROBLEM));
        problemDetail.setProperty("code", "FORBIDDEN");

        String correlationId = MDC.get(CORRELATION_ID_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            problemDetail.setProperty("correlation_id", correlationId);
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(problemDetail));
    }
}

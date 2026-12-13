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
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;

/**
 * Xử lý lỗi 401 Unauthorized khi người dùng chưa đăng nhập, token thiếu hoặc không hợp lệ.
 * Định dạng chuẩn RFC 9457 ProblemDetail kèm theo correlation_id.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private static final String URL_PROBLEM = "https://api.auctionplatform.com/problems/unauthorized";
    private static final String CORRELATION_ID_KEY = "correlationId";

    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                Translator.getOrDefault(
                        "error.unauthorized",
                        "Yêu cầu xác thực tài khoản để truy cập tài nguyên này (Token không hợp lệ hoặc đã hết hạn)")
        );
        problemDetail.setTitle("Unauthorized");
        problemDetail.setType(URI.create(URL_PROBLEM));
        problemDetail.setProperty("code", "UNAUTHORIZED");

        String correlationId = MDC.get(CORRELATION_ID_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            problemDetail.setProperty("correlation_id", correlationId);
        }

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(problemDetail));
    }
}

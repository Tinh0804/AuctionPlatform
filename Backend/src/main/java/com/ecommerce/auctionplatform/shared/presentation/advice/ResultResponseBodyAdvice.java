package com.ecommerce.auctionplatform.shared.presentation.advice;

import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.shared.application.result.Err;
import com.ecommerce.auctionplatform.shared.application.result.Ok;
import com.ecommerce.auctionplatform.shared.application.result.Result;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class ResultResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        // Áp dụng cho mọi API trả về kiểu Result
        return Result.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        
        if (body instanceof Result<?, ?> result) {
            if (result instanceof Ok<?, ?> ok) {
                // Nếu thành công, chỉ lấy data (T) để trả về cho client
                return ok.value();
            } else if (result instanceof Err<?, ?> err) {
                // Nếu thất bại (Err), lấy ErrorCode và ném ra AppException
                // Để GlobalExceptionHandle tự động bắt lấy và format thành ProblemDetail
                Object errorValue = err.error();
                if (errorValue instanceof ErrorCode errorCode) {
                    throw new AppException(errorCode);
                } else if (errorValue instanceof String errorMsg) {
                    // Fallback nếu error là String
                    throw new RuntimeException(errorMsg);
                } else {
                    throw new RuntimeException("Unknown error type in Result.Err");
                }
            }
        }
        
        return body;
    }
}

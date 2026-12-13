package com.ecommerce.auctionplatform.shared.application.exception;

import lombok.Getter;

@Getter
public class AppException extends RuntimeException {
    private final ErrorCode errorCode;

    public AppException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /**
     * Tối ưu hóa hiệu năng (Performance Optimization):
     * Các lỗi nghiệp vụ (Business Errors) không cần ghi nhận Stack Trace (danh sách các hàm gọi).
     * Việc bỏ qua fillInStackTrace() giúp tốc độ ném Exception của AppException 
     * nhanh gần bằng việc khởi tạo một Object bình thường.
     */
    @Override
    public synchronized Throwable fillInStackTrace() {
        return this;
    }
}

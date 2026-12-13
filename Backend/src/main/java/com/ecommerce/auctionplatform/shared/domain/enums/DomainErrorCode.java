package com.ecommerce.auctionplatform.shared.domain.enums;

/**
 * Interface đại diện cho mã lỗi nghiệp vụ của từng Bounded Context.
 * Mỗi module tự định nghĩa enum lỗi của riêng mình và implement interface này.
 * Hoàn toàn framework-free (không phụ thuộc Spring Web / Jakarta).
 */
public interface DomainErrorCode {
    String name();

    default String getMessage() {
        return name();
    }

    /**
     * HTTP status code semantic (ví dụ: 400 Bad Request, 404 Not Found, 403 Forbidden).
     * Mặc định cho vi phạm quy tắc nghiệp vụ là 400 Bad Request.
     */
    default int getHttpStatus() {
        return 400;
    }

    /**
     * Mã số lỗi nghiệp vụ đặc thù (business code >= 1000) nếu có. Null nếu không cần.
     */
    default Integer getBusinessCode() {
        return null;
    }
}

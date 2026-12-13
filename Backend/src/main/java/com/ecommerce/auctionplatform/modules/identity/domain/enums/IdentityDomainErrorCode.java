package com.ecommerce.auctionplatform.modules.identity.domain.enums;

import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import lombok.Getter;

@Getter
public enum IdentityDomainErrorCode implements DomainErrorCode {
    ACCOUNT_INACTIVE("Account is inactive", 403),
    ACCOUNT_LOCKED("Account is locked", 403),
    ADDRESS_NOT_FOUND("Address not found", 404),
    EKYC_ID_NOT_FOUND("Không tìm thấy số CCCD trong ảnh", 400),
    EMAIL_EXISTED("Email already exists", 400),
    INVALID_CREDENTIALS("Invalid credentials", 401),
    INVALID_EKYC_IMAGE("Ảnh không hợp lệ hoặc bị mờ, vui lòng chụp lại CCCD rõ nét", 400),
    LOW_REPUTATION("User reputation is too low to perform this action", 403),
    PHONE_EXISTED("Phone number already exists", 400),
    ROLE_NOT_EXISTS("Role not exists", 404),
    ROLE_NOT_FOUND("Role not found", 404),
    UNVERIFIED_USER("User is not verified", 403),
    USER_ACCOUNT_MISSING("User account is missing", 400),
    USER_NOT_FOUND("User not found", 404),
    USER_OR_PASSWORD_INCORRECT("Username or password is incorrect", 401),
    USER_UNDERAGE("You must be at least 18 years old to perform this action", 403),
    USERNAME_EXISTED("Username already exists", 400);

    private final String message;
    private final int httpStatus;

    IdentityDomainErrorCode(String message, int httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }
}

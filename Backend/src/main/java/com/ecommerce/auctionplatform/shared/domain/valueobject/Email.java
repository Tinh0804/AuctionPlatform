package com.ecommerce.auctionplatform.shared.domain.valueobject;

import com.ecommerce.auctionplatform.shared.domain.model.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value Object biểu diễn địa chỉ Email chuẩn.
 * Tự động chuẩn hóa (trim, lowercase) và kiểm tra định dạng RFC 5322 cơ bản.
 */
public record Email(
        String value
) implements ValueObject {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    public Email {
        Objects.requireNonNull(value, "Email không được để trống");
        value = value.trim().toLowerCase();
        if (value.isBlank()) {
            throw new IllegalArgumentException("Email không được để trống");
        }
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Định dạng email không hợp lệ: " + value);
        }
    }

    public static Email of(String value) {
        return new Email(value);
    }

    /**
     * Che bớt ký tự email để bảo vệ thông tin cá nhân (VD: ng***@gmail.com)
     */
    public String mask() {
        int atIndex = value.indexOf('@');
        if (atIndex <= 2) {
            return "***" + value.substring(atIndex);
        }
        return value.substring(0, 2) + "***" + value.substring(atIndex);
    }

    @Override
    public String toString() {
        return value;
    }
}

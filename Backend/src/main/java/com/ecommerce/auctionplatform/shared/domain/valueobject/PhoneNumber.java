package com.ecommerce.auctionplatform.shared.domain.valueobject;

import com.ecommerce.auctionplatform.shared.domain.model.ValueObject;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value Object biểu diễn Số điện thoại Việt Nam.
 * Tự động chuẩn hóa định dạng (chuyển +84 thành 0) và kiểm tra đầu số hợp lệ (03, 05, 07, 08, 09).
 */
public record PhoneNumber(
        String value
) implements ValueObject {

    private static final Pattern VN_PHONE_PATTERN = Pattern.compile(
            "^(0)(3[2-9]|5[2689]|7[06-9]|8[1-9]|9[0-9])[0-9]{7}$"
    );

    public PhoneNumber {
        Objects.requireNonNull(value, "Số điện thoại không được để trống");
        value = value.trim().replaceAll("[\\s.-]", ""); // Bỏ dấu cách, dấu gạch nối, dấu chấm

        // Chuyển đổi đầu quốc tế +84 hoặc 84 về 0
        if (value.startsWith("+84")) {
            value = "0" + value.substring(3);
        } else if (value.startsWith("84") && value.length() == 11) {
            value = "0" + value.substring(2);
        }

        if (!VN_PHONE_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Số điện thoại không đúng định dạng Việt Nam (10 chữ số): " + value);
        }
    }

    public static PhoneNumber of(String value) {
        return new PhoneNumber(value);
    }

    /**
     * Che bớt số điện thoại để hiển thị công khai (VD: 098****321)
     */
    public String mask() {
        if (value.length() < 7) return value;
        return value.substring(0, 3) + "****" + value.substring(value.length() - 3);
    }

    @Override
    public String toString() {
        return value;
    }
}

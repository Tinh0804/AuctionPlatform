package com.ecommerce.auctionplatform.shared.domain.valueobject;

import com.ecommerce.auctionplatform.shared.domain.model.ValueObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * Value Object biểu diễn tiền tệ (Money Pattern).
 * Đảm bảo tính toàn vẹn cho các giao dịch, đấu giá và thanh toán:
 * - Bất biến (Immutable)
 * - Tự kiểm tra tính hợp lệ (không null, quy định currency)
 * - Cung cấp các phép toán an toàn (cộng, trừ, nhân, so sánh) tránh sai số và lệch loại tiền.
 */
public record Money(
        BigDecimal amount,
        String currency
) implements ValueObject, Comparable<Money> {

    public static final String DEFAULT_CURRENCY = "VND";
    public static final Money ZERO = new Money(BigDecimal.ZERO, DEFAULT_CURRENCY);

    public Money {
        Objects.requireNonNull(amount, "Số tiền không được để trống (null)");
        currency = (currency == null || currency.isBlank()) ? DEFAULT_CURRENCY : currency.toUpperCase().trim();
        // Chuẩn hóa scale cho VND (không có số lẻ thập phân)
        if (DEFAULT_CURRENCY.equals(currency)) {
            amount = amount.setScale(0, RoundingMode.HALF_UP);
        } else {
            amount = amount.setScale(2, RoundingMode.HALF_UP);
        }
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount, DEFAULT_CURRENCY);
    }

    public static Money of(long amount) {
        return new Money(BigDecimal.valueOf(amount), DEFAULT_CURRENCY);
    }

    public static Money of(double amount) {
        return new Money(BigDecimal.valueOf(amount), DEFAULT_CURRENCY);
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public static Money zero() {
        return ZERO;
    }

    public static Money zero(String currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    // ==========================================
    // Phép toán nghiệp vụ (Business Operations)
    // ==========================================

    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }

    public Money subtract(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), this.currency);
    }

    public Money multiply(BigDecimal factor) {
        Objects.requireNonNull(factor, "Hệ số nhân không được null");
        return new Money(this.amount.multiply(factor), this.currency);
    }

    public Money multiply(long factor) {
        return multiply(BigDecimal.valueOf(factor));
    }

    // ==========================================
    // Phép so sánh (Comparisons)
    // ==========================================

    public boolean isGreaterThan(Money other) {
        return compareTo(other) > 0;
    }

    public boolean isGreaterThanOrEqual(Money other) {
        return compareTo(other) >= 0;
    }

    public boolean isLessThan(Money other) {
        return compareTo(other) < 0;
    }

    public boolean isLessThanOrEqual(Money other) {
        return compareTo(other) <= 0;
    }

    public boolean isZero() {
        return this.amount.compareTo(BigDecimal.ZERO) == 0;
    }

    public boolean isPositive() {
        return this.amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isNegative() {
        return this.amount.compareTo(BigDecimal.ZERO) < 0;
    }

    @Override
    public int compareTo(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount);
    }

    private void validateSameCurrency(Money other) {
        Objects.requireNonNull(other, "Đối tượng tiền tệ so sánh không được null");
        if (!this.currency.equalsIgnoreCase(other.currency)) {
            throw new IllegalArgumentException(
                    String.format("Không thể thực hiện phép toán giữa 2 loại tiền tệ khác nhau: %s và %s", this.currency, other.currency)
            );
        }
    }

    /**
     * Định dạng tiền tệ hiển thị người dùng (Ví dụ: 100.000 ₫ hoặc 100.000 VND)
     */
    public String format() {
        if (DEFAULT_CURRENCY.equals(this.currency)) {
            NumberFormat nf = NumberFormat.getInstance(Locale.of("vi", "VN"));
            return nf.format(this.amount) + " " + DEFAULT_CURRENCY;
        }
        return this.amount.toPlainString() + " " + this.currency;
    }

    @Override
    public String toString() {
        return format();
    }
}

package com.ecommerce.auctionplatform.shared.presentation.utils;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Tiện ích hỗ trợ lấy câu thông báo đa ngôn ngữ ở tầng presentation.
 * Lấy ngôn ngữ (Locale) theo Context của Request hiện tại (từ header Accept-Language).
 */
@Component
public class Translator {

    private static MessageSource messageSource;

    public Translator(MessageSource messageSource) {
        Translator.messageSource = messageSource;
    }

    /**
     * Lấy thông báo theo mã code, không có tham số
     */
    public static String toMessage(String code) {
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(code, null, locale);
    }

    /**
     * Lấy thông báo theo mã code, có chứa các tham số truyền vào (ví dụ: {0}, {1})
     */
    public static String toMessage(String code, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(code, args, locale);
    }

    /**
     * Lấy thông báo theo mã code, tự động fallback về defaultMessage nếu chưa nạp MessageSource hoặc thiếu key.
     */
    public static String getOrDefault(String code, String defaultMessage) {
        if (messageSource == null) {
            return defaultMessage;
        }
        try {
            String translated = toMessage(code);
            return (translated != null && !translated.isBlank() && !translated.equals(code))
                    ? translated
                    : defaultMessage;
        } catch (Exception ignored) {
            return defaultMessage;
        }
    }
}

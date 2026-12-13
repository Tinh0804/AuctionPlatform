package com.ecommerce.auctionplatform.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.Arrays;
import java.util.Locale;

@Configuration
public class I18nConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        // Cài đặt ngôn ngữ mặc định là Tiếng Việt
        resolver.setDefaultLocale(Locale.of("vi", "VN"));
        resolver.setSupportedLocales(Arrays.asList(
                Locale.of("vi", "VN"),
                Locale.of("en", "US")
        ));
        return resolver;
    }

    @Bean
    public MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        // Trỏ đến thư mục chứa các file .properties (src/main/resources/i18n/messages_*.properties)
        messageSource.setBasenames("i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        // Nếu không tìm thấy key dịch, trả về luôn key đó thay vì ném exception
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }
}

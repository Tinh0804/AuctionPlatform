package com.ecommerce.auctionplatform.modules.identity.infrastructure.config;

import com.ecommerce.auctionplatform.config.properties.SeedAdminProperties;
import com.ecommerce.auctionplatform.modules.identity.application.port.in.UserBootstrapUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class UserSeedConfiguration {
    private final UserBootstrapUseCase userBootstrapUseCase;
    private final SeedAdminProperties seedAdminProperties;

    @Bean
    ApplicationRunner userSeedRunner() {
        return args -> {
            userBootstrapUseCase.ensureAdmin(new UserBootstrapUseCase.AdminBootstrapCommand(
                    seedAdminProperties.username(),
                    seedAdminProperties.password(),
                    seedAdminProperties.phone(),
                    seedAdminProperties.email()));
            log.warn("Đã kiểm tra cấu hình bootstrap admin; hãy xoay vòng mật khẩu sau lần đăng nhập đầu tiên");
        };
    }
}

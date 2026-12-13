package com.ecommerce.auctionplatform.modules.auction.infrastructure.config;

import com.ecommerce.auctionplatform.modules.auction.infrastructure.scheduler.RedisKeyExpirationListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
public class AuctionRedisListenerConfiguration {
    @Bean
    @ConditionalOnProperty(name = "app.redis.listener-enabled", havingValue = "true", matchIfMissing = true)
    RedisMessageListenerContainer auctionRedisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            RedisKeyExpirationListener expirationListener
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        try {
            connectionFactory.getConnection().setConfig("notify-keyspace-events", "Ex");
            log.info("Enabled Redis keyspace expiry notifications");
        } catch (Exception exception) {
            log.warn("Could not enable Redis keyspace expiry notifications dynamically: {}", exception.getMessage());
        }
        container.addMessageListener(expirationListener, new PatternTopic("__keyevent@*__:expired"));
        return container;
    }
}

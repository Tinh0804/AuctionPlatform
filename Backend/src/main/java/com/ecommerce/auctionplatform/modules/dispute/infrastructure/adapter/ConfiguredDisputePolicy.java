package com.ecommerce.auctionplatform.modules.dispute.infrastructure.adapter;

import com.ecommerce.auctionplatform.config.properties.AppProperties;
import com.ecommerce.auctionplatform.modules.dispute.application.port.out.DisputePolicyPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConfiguredDisputePolicy implements DisputePolicyPort {
    private final AppProperties appProperties;

    @Override
    public int daysToExpire() {
        return appProperties.daysToExpire();
    }
}

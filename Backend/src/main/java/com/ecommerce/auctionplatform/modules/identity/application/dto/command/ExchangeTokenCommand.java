package com.ecommerce.auctionplatform.modules.identity.application.dto.command;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExchangeTokenCommand {
    private String code;
    private String provider;
    private String redirectUri;
}

package com.ecommerce.auctionplatform.modules.identity.application.port.out;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.ExchangeTokenCommand;

public interface OAuth2ClientPort {
    OAuth2UserProfile fetchUserProfile(ExchangeTokenCommand command);
}

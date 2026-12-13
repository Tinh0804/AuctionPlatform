package com.ecommerce.auctionplatform.modules.identity.application.port.out;

import com.ecommerce.auctionplatform.shared.application.model.FileContent;

public interface KycVerificationPort {
    KycIdentity verify(FileContent frontImage);
}

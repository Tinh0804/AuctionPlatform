package com.ecommerce.auctionplatform.modules.identity.presentation.dto.request;

import com.ecommerce.auctionplatform.modules.identity.domain.model.Role;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.experimental.FieldDefaults;

@Data
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE,makeFinal = true)
public class AccountRequest {
    String userName;
    String passWord;
    Role roleNo;
    boolean isActive=true;

}

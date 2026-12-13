package com.ecommerce.auctionplatform.modules.identity.application.mapper;

import com.ecommerce.auctionplatform.modules.identity.application.dto.response.AddressResponse;
import com.ecommerce.auctionplatform.modules.identity.application.dto.response.UserResponse;
import com.ecommerce.auctionplatform.modules.identity.domain.model.Address;
import com.ecommerce.auctionplatform.modules.identity.domain.model.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", uses = AccountMapper.class, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    @Mapping(target = "wallet", ignore = true)
    @Mapping(target = "addresses", ignore = true)
    @Mapping(target = "verificationStatus", expression = "java(user.getVerificationStatus() != null ? user.getVerificationStatus().name() : \"UNVERIFIED\")")
    UserResponse toUserResponse(User user);

    @Mapping(target = "id", source = "id")
    @Mapping(target = "ward", source = "ward")
    @Mapping(target = "district", source = "district")
    @Mapping(target = "city", source = "city")
    @Mapping(target = "addressLine", source = "addressLine")
    @Mapping(target = "isDefault", source = "isDefault")
    AddressResponse toAddressResponse(Address address);
}

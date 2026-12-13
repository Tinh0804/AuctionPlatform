package com.ecommerce.auctionplatform.modules.identity.domain.repository;

import com.ecommerce.auctionplatform.modules.identity.domain.model.Address;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AddressRepository extends RepositoryPort {
    Address save(Address address);
    Optional<Address> findById(UUID id);
    List<Address> findByUserId(UUID userId);
    void deleteById(UUID id);
}

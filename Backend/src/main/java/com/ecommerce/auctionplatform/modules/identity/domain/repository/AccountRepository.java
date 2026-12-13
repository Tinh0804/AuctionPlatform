package com.ecommerce.auctionplatform.modules.identity.domain.repository;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.ProviderType;
import com.ecommerce.auctionplatform.modules.identity.domain.model.Account;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends RepositoryPort {
    Account save(Account account);
    Optional<Account> findById(UUID id);
    Optional<Account> findByUsername(String username);
    Optional<Account> findByProviderAndProviderId(ProviderType provider, String providerId);
    boolean existsByUsername(String username);
}

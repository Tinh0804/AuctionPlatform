package com.ecommerce.auctionplatform.modules.identity.domain.repository;

import com.ecommerce.auctionplatform.modules.identity.domain.model.Role;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends RepositoryPort {
    Role save(Role role);
    Optional<Role> findById(UUID id);
    Optional<Role> findByName(String name);
    boolean existsByName(String name);
}

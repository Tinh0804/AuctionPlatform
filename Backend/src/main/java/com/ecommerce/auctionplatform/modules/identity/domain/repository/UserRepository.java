package com.ecommerce.auctionplatform.modules.identity.domain.repository;

import com.ecommerce.auctionplatform.modules.identity.domain.model.User;
import com.ecommerce.auctionplatform.modules.identity.domain.valueobject.UserSearchCriteria;
import com.ecommerce.auctionplatform.shared.domain.model.PageResult;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends RepositoryPort {
    User save(User user);
    Optional<User> findById(UUID id);
    List<User> findAllById(Iterable<UUID> ids);
    Optional<User> findByAccountId(UUID accountId);
    Optional<User> findByEmail(String email);
    Optional<User> findFirstByAccountRoleId(UUID roleId);
    Optional<User> findFirstByAccountRoleName(String roleName);
    List<User> findAll();
    List<User> findByAccountRoleName(String roleName);
    PageResult<User> searchNonAdmin(UserSearchCriteria criteria);
    boolean existsByPhone(String phone);
    boolean existsByEmail(String email);
}

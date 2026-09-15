package com.ecommerce.auctionplatform.identity.domain.repository;

import com.ecommerce.auctionplatform.identity.domain.model.User;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.ecommerce.auctionplatform.identity.domain.valueobject.UserSearchCriteria;
import com.ecommerce.auctionplatform.shared.domain.model.PageResult;

public interface UserRepository {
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

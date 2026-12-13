package com.ecommerce.auctionplatform.modules.identity.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.modules.identity.infrastructure.persistence.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
interface UserJpaRepository extends JpaRepository<UserEntity, UUID>, JpaSpecificationExecutor<UserEntity> {
        Optional<UserEntity> findByAccountId(UUID accountId);
        Optional<UserEntity> findByEmail(String email);
        Optional<UserEntity> findFirstByAccountRoleId(UUID roleId);
        Boolean existsByPhone(String phone);
        Boolean existsByEmail(String email);
        Optional<UserEntity> findFirstByAccount_Role_Name(String roleName);
        java.util.List<UserEntity> findByAccount_Role_Name(String roleName);
}

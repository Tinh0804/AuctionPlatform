package com.ecommerce.auctionplatform.shared.application.model;

import java.util.Set;
import java.util.UUID;

/**
 * Đại diện cho người dùng đang đăng nhập trong hệ thống.
 * Class này hoàn toàn độc lập với Spring Security, dùng để truyền vào tầng Application/Domain.
 */
public record AuthenticatedUser(
        UUID userId,
        String email,
        Set<String> roles
) {
    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }
}

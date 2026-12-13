package com.ecommerce.auctionplatform.modules.identity.application.port.in;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.AdminUpdateUserCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.response.UserResponse;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;

import java.util.UUID;

public interface AdminUserUseCase {
    PaginatedResult<UserResponse> getAllUsers(String keyword, PaginationRequest pagination);

    UserResponse getUserDetail(UUID id);

    void toggleUserStatus(UUID id);

    void toggleWalletStatus(UUID id);

    void updateVerificationStatus(UUID id, String status);

    UserResponse updateUser(UUID id, AdminUpdateUserCommand command);

    void deleteUser(UUID id);
}

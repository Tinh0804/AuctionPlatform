package com.ecommerce.auctionplatform.modules.identity.presentation.rest;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.AdminUpdateUserCommand;
import com.ecommerce.auctionplatform.modules.identity.application.port.in.AdminUserUseCase;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.AdminUserUpdateRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.response.UserResponse;
import com.ecommerce.auctionplatform.modules.identity.presentation.mapper.UserResponseMapper;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {
    private final AdminUserUseCase adminUserUseCase;
    private final UserResponseMapper responseMapper;

    @GetMapping
    public PaginatedResult<UserResponse> getAllUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "true") boolean ascending
    ) {
        return adminUserUseCase
                .getAllUsers(keyword, new PaginationRequest(page, limit, sortBy, ascending))
                .map(responseMapper::toUserResponse);
    }

    @GetMapping("/{id}")
    public UserResponse getUserDetail(@PathVariable UUID id) {
        return responseMapper.toUserResponse(adminUserUseCase.getUserDetail(id));
    }

    @PutMapping("/{id}/toggle-active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void toggleUserStatus(@PathVariable UUID id) {
        adminUserUseCase.toggleUserStatus(id);
    }

    @PutMapping("/{id}/wallet/toggle-status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void toggleWalletStatus(@PathVariable UUID id) {
        adminUserUseCase.toggleWalletStatus(id);
    }

    @PutMapping("/{id}/verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateVerificationStatus(@PathVariable UUID id, @RequestParam String status) {
        adminUserUseCase.updateVerificationStatus(id, status);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(
            @PathVariable UUID id,
            @RequestBody @Valid AdminUserUpdateRequest request
    ) {
        var command = new AdminUpdateUserCommand(
                request.name(), request.phone(), request.email(), request.identityCard(),
                request.gender(), request.dob(), request.reputationScore());
        return responseMapper.toUserResponse(adminUserUseCase.updateUser(id, command));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable UUID id) {
        adminUserUseCase.deleteUser(id);
    }
}

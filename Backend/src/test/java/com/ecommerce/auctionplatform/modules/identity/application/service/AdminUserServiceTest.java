package com.ecommerce.auctionplatform.modules.identity.application.service;

import com.ecommerce.auctionplatform.modules.identity.application.dto.response.UserResponse;
import com.ecommerce.auctionplatform.modules.identity.application.mapper.UserMapper;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.WalletProfilePort;
import com.ecommerce.auctionplatform.modules.identity.domain.model.User;
import com.ecommerce.auctionplatform.modules.identity.domain.repository.UserRepository;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import com.ecommerce.auctionplatform.shared.domain.model.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {
    @Mock UserRepository userRepository;
    @Mock UserMapper userMapper;
    @Mock WalletProfilePort walletProfilePort;

    @InjectMocks AdminUserService adminUserService;

    @Test
    void getAllUsersReturnsOneBasedPageNumberConsistentWithPaginationContract() {
        User user = User.builder().id(UUID.randomUUID()).name("Alice").build();
        when(userRepository.searchNonAdmin(any())).thenReturn(new PageResult<>(List.of(user), 0, 10, 1L));
        when(userMapper.toUserResponse(user)).thenReturn(UserResponse.builder().id(user.getId()).name("Alice").build());

        var result = adminUserService.getAllUsers("", new PaginationRequest(1, 10, "createdAt", false));

        assertThat(result.meta().page()).isEqualTo(1);
        assertThat(result.meta().totalPages()).isEqualTo(1);
        assertThat(result.items()).hasSize(1);
    }
}

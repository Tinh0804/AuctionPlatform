package com.ecommerce.auctionplatform.modules.identity.application.service;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.ExchangeTokenCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.response.AuthenticationResponse;
import com.ecommerce.auctionplatform.modules.identity.application.mapper.AccountMapper;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.OAuth2ClientPort;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.OAuth2UserProfile;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.TokenProvider;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.TokenProvider.TokenSubject;
import com.ecommerce.auctionplatform.modules.identity.domain.enums.PredefinedRole;
import com.ecommerce.auctionplatform.modules.identity.domain.enums.ProviderType;
import com.ecommerce.auctionplatform.modules.identity.domain.enums.VerificationStatus;
import com.ecommerce.auctionplatform.modules.identity.domain.model.Account;
import com.ecommerce.auctionplatform.modules.identity.domain.model.Role;
import com.ecommerce.auctionplatform.modules.identity.domain.model.User;
import com.ecommerce.auctionplatform.modules.identity.domain.repository.AccountRepository;
import com.ecommerce.auctionplatform.modules.identity.domain.repository.RoleRepository;
import com.ecommerce.auctionplatform.modules.identity.domain.repository.UserRepository;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.shared.application.port.out.PasswordCodec;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OAuth2ExchangeService {
    UserRepository userRepository;
    AccountRepository accountRepository;
    RoleRepository roleRepository;
    PasswordCodec passwordCodec;
    TokenProvider tokenProvider;
    AccountMapper accountMapper;
    OAuth2ClientPort oAuth2ClientPort;

    @Transactional
    public AuthenticationResponse exchange(ExchangeTokenCommand command) {
        OAuth2UserProfile profile = oAuth2ClientPort.fetchUserProfile(command);

        User userEntity = provisionUser(profile);
        Account account = userEntity.getAccount();

        TokenSubject subject = new TokenSubject(
                account.getId(),
                userEntity.getId(),
                account.getRole() == null ? "" : account.getRole().getName().toUpperCase());

        String token = tokenProvider.generateAccessToken(subject);
        String refreshToken = tokenProvider.generateRefreshToken(subject);

        return AuthenticationResponse.builder()
                .token(token)
                .refreshToken(refreshToken)
                .account(accountMapper.toAccountResponse(account))
                .build();
    }

    private User provisionUser(OAuth2UserProfile profile) {
        String email = profile.email();
        if (email == null || email.isBlank()) {
            throw new com.ecommerce.auctionplatform.modules.identity.domain.exception.InvalidCredentialsException();
        }

        var optUser = userRepository.findByEmail(email);
        if (optUser.isPresent()) {
            return optUser.get();
        }

        Role defaultRole = roleRepository.findByName(PredefinedRole.RoleName.USER)
                .orElseThrow(com.ecommerce.auctionplatform.modules.identity.domain.exception.RoleNotFoundException::new);

        String username = email.split("@")[0] + "_" + UUID.randomUUID().toString().substring(0, 5);

        Account newAccount = Account.builder()
                .username(username)
                .password(passwordCodec.encode(UUID.randomUUID().toString()))
                .role(defaultRole)
                .provider(ProviderType.valueOf(profile.provider().toUpperCase(Locale.ROOT)))
                .isActive(true)
                .build();

        User newUser = User.builder()
                .email(email)
                .name(profile.name() != null ? profile.name() : username)
                .avatarImage(profile.picture())
                .account(newAccount)
                .verificationStatus(VerificationStatus.VERIFIED)
                .reputationScore(100)
                .build();

        return userRepository.save(newUser);
    }
}

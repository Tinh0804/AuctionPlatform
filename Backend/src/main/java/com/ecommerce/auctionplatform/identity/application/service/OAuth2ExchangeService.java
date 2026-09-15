package com.ecommerce.auctionplatform.identity.application.service;

import com.ecommerce.auctionplatform.identity.application.dto.command.ExchangeTokenCommand;
import com.ecommerce.auctionplatform.identity.application.dto.response.AuthenticationResponse;
import com.ecommerce.auctionplatform.identity.application.mapper.AccountMapper;
import com.ecommerce.auctionplatform.identity.application.port.out.TokenProvider;
import com.ecommerce.auctionplatform.identity.application.port.out.TokenProvider.TokenSubject;
import com.ecommerce.auctionplatform.identity.domain.enums.PredefinedRole;
import com.ecommerce.auctionplatform.identity.domain.enums.ProviderType;
import com.ecommerce.auctionplatform.identity.domain.enums.VerificationStatus;
import com.ecommerce.auctionplatform.identity.domain.model.Account;
import com.ecommerce.auctionplatform.identity.domain.model.Role;
import com.ecommerce.auctionplatform.identity.domain.model.User;
import com.ecommerce.auctionplatform.identity.domain.repository.AccountRepository;
import com.ecommerce.auctionplatform.identity.domain.repository.RoleRepository;
import com.ecommerce.auctionplatform.identity.domain.repository.UserRepository;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.shared.application.port.out.PasswordCodec;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OAuth2ExchangeService {
    UserRepository userRepository;
    AccountRepository accountRepository;
    RoleRepository roleRepository;
    ClientRegistrationRepository clientRegistrationRepository;
    PasswordCodec passwordCodec;
    TokenProvider tokenProvider;
    AccountMapper accountMapper;

    RestTemplate restTemplate = new RestTemplate();

    public AuthenticationResponse exchange(ExchangeTokenCommand command) {
        ClientRegistration cr = ((org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository)
                clientRegistrationRepository).findByRegistrationId(command.getProvider());

        if (cr == null) {
            throw new IllegalArgumentException("Unknown provider: " + command.getProvider());
        }

        log.info("Exchange code for token, provider={}, redirectUri={}", command.getProvider(), command.getRedirectUri());

        // 1. Đổi code lấy access_token
        OAuth2AccessTokenResponse tokenResponse = exchangeCodeForToken(cr, command);

        // 2. Lấy userinfo
        OAuth2User user = loadUserInfo(cr, tokenResponse);

        User userEntity = exchangeToken(command.getProvider(), user);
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

    private OAuth2AccessTokenResponse exchangeCodeForToken(ClientRegistration cr, ExchangeTokenCommand command) {
        String tokenUri = cr.getProviderDetails().getTokenUri();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
        params.add("code", command.getCode());
        params.add("client_id", cr.getClientId());
        params.add("client_secret", cr.getClientSecret());
        params.add("redirect_uri", command.getRedirectUri());
        params.add("grant_type", "authorization_code");

        HttpEntity<MultiValueMap<String, String>> httpRequest = new HttpEntity<>(params, headers);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restTemplate.postForObject(tokenUri, httpRequest, Map.class);

        if (response == null || !response.containsKey("access_token")) {
            throw new AppException(ErrorCode.EXCHANGE_TOKEN_FAIL);
        }

        return OAuth2AccessTokenResponse.withToken((String) response.get("access_token"))
                .tokenType(OAuth2AccessToken.TokenType.BEARER)
                .expiresIn(((Number) response.getOrDefault("expires_in", 3600)).longValue())
                .scopes(cr.getScopes())
                .refreshToken((String) response.get("refresh_token"))
                .additionalParameters(response)
                .build();
    }

    private OAuth2User loadUserInfo(ClientRegistration cr, OAuth2AccessTokenResponse tokenResponse) {
        OAuth2UserRequest userRequest =
                new OAuth2UserRequest(cr, tokenResponse.getAccessToken(), tokenResponse.getAdditionalParameters());

        DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
        return delegate.loadUser(userRequest);
    }

    @Transactional
    public User exchangeToken(String provider, OAuth2User oAuth2User) {
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String email, name, picture;
        try {
            if (ProviderType.GOOGLE.name().toLowerCase(Locale.ROOT).equals(provider)) {
                email = (String) attributes.get("email");
                name = (String) attributes.get("name");
                picture = (String) attributes.get("picture");
            } else if (ProviderType.FACEBOOK.name().toLowerCase(Locale.ROOT).equals(provider)) {
                email = (String) attributes.get("email");
                name = (String) attributes.get("name");
                @SuppressWarnings("unchecked")
                Map<String, Object> pictureObj = (Map<String, Object>) attributes.get("picture");
                @SuppressWarnings("unchecked")
                Map<String, Object> data = pictureObj != null ? (Map<String, Object>) pictureObj.get("data") : null;
                picture = data != null ? (String) data.get("url") : null;
            } else {
                throw new IllegalArgumentException("Unsupported provider: " + provider);
            }
        } catch (RuntimeException e) {
            throw new AppException(ErrorCode.EXCHANGE_TOKEN_FAIL);
        }

        // Generate providerId (use email if id is missing to avoid nulls, but mostly id is present or we use email/sub)
        String providerId = oAuth2User.getName();
        if (providerId == null) {
            providerId = email;
        }

        String finalProviderId = providerId;
        return accountRepository.findByProviderAndProviderId(ProviderType.valueOf(provider.toUpperCase()), providerId)
                .map(account -> userRepository.findByAccountId(account.getId())
                        .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND)))
                .orElseGet(() -> {
                    return userRepository.findByEmail(email)
                            .map(existingUser -> {
                                Account existingAccount = existingUser.getAccount();
                                existingAccount.linkProvider(ProviderType.valueOf(provider.toUpperCase()), finalProviderId);
                                accountRepository.save(existingAccount);
                                return existingUser;
                            })
                            .orElseGet(() -> saveCustomer(email, name, picture, provider, finalProviderId));
                });
    }

    private User saveCustomer(String email, String name, String picture, String provider, String providerId) {
        Role customerRole = roleRepository.findByName(PredefinedRole.RoleName.USER)
                .orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_FOUND));

        Account account = Account.builder()
                .username(email)
                .password(passwordCodec.encode(UUID.randomUUID().toString()))
                .provider(ProviderType.valueOf(provider.toUpperCase()))
                .providerId(providerId)
                .role(customerRole)
                .isActive(true)
                .build();

        User user = User.builder()
                .name(name)
                .email(email)
                .phone("OAUTH-" + UUID.randomUUID().toString().substring(0, 8))
                .avatarImage(picture)
                .verificationStatus(VerificationStatus.UNVERIFIED)
                .account(account)
                .build();
        user = userRepository.save(user);
        return user;
    }
}

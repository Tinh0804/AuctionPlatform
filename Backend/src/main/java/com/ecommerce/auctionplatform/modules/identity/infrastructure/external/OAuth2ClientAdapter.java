package com.ecommerce.auctionplatform.modules.identity.infrastructure.external;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.ExchangeTokenCommand;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.OAuth2ClientPort;
import com.ecommerce.auctionplatform.modules.identity.application.port.out.OAuth2UserProfile;
import com.ecommerce.auctionplatform.modules.identity.domain.enums.ProviderType;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.Locale;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OAuth2ClientAdapter implements OAuth2ClientPort {

    ClientRegistrationRepository clientRegistrationRepository;
    RestTemplate restTemplate = new RestTemplate();

    @Override
    public OAuth2UserProfile fetchUserProfile(ExchangeTokenCommand command) {
        ClientRegistration cr = ((InMemoryClientRegistrationRepository) clientRegistrationRepository)
                .findByRegistrationId(command.getProvider());

        if (cr == null) {
            throw new IllegalArgumentException("Unknown provider: " + command.getProvider());
        }

        log.info("Exchange code for token, provider={}, redirectUri={}", command.getProvider(), command.getRedirectUri());

        OAuth2AccessTokenResponse tokenResponse = exchangeCodeForToken(cr, command);
        OAuth2User user = loadUserInfo(cr, tokenResponse);

        return extractProfile(command.getProvider(), user);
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

    private OAuth2UserProfile extractProfile(String provider, OAuth2User oAuth2User) {
        Map<String, Object> attributes = oAuth2User.getAttributes();

        String email;
        String name;
        String picture;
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
                throw new IllegalArgumentException("Unknown provider: " + provider);
            }
        } catch (Exception e) {
            log.error("Failed to parse attributes from provider: {}", provider, e);
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (email == null) {
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        return new OAuth2UserProfile(provider, email, name, picture);
    }
}

package com.ecommerce.auctionplatform.modules.identity.presentation.rest;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.ExchangeTokenCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.command.LoginCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.command.RefreshTokenCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.command.RegisterCommand;
import com.ecommerce.auctionplatform.modules.identity.application.port.in.AuthUseCase;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.ExchangeTokenRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.LoginRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.RefreshRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.RegisterRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.response.AuthenticationResponse;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.response.UserResponse;
import com.ecommerce.auctionplatform.modules.identity.presentation.mapper.UserResponseMapper;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class AuthenticationController {

    AuthUseCase authenticationUseCase;
    UserResponseMapper responseMapper;

    @PostMapping("/login")
    public AuthenticationResponse login(@Valid @RequestBody LoginRequest request) {
        return responseMapper.toAuthenticationResponse(
                authenticationUseCase.login(LoginCommand.builder()
                        .userName(request.userName())
                        .passWord(request.passWord())
                        .build()));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return responseMapper.toUserResponse(
                authenticationUseCase.register(RegisterCommand.builder()
                        .userName(request.userName())
                        .passWord(request.passWord())
                        .fullName(request.fullName())
                        .phone(request.phone())
                        .email(request.email())
                        .build()));
    }

    @PostMapping("/refresh")
    public AuthenticationResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return responseMapper.toAuthenticationResponse(
                authenticationUseCase.refreshToken(RefreshTokenCommand.builder()
                        .token(request.token())
                        .refreshToken(request.refreshToken())
                        .build()));
    }

    @PostMapping("/oauth2/external-login")
    public AuthenticationResponse oauthExchangeToken(@RequestBody ExchangeTokenRequest request) {
        return responseMapper.toAuthenticationResponse(
                authenticationUseCase.oauthExchange(ExchangeTokenCommand.builder()
                        .code(request.getCode())
                        .provider(request.getProvider())
                        .redirectUri(request.getRedirectUri())
                        .build()));
    }
}

package com.ecommerce.auctionplatform.modules.identity.presentation.rest;

import com.ecommerce.auctionplatform.modules.identity.application.dto.command.UpdatePhoneCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.command.UpdateUserCommand;
import com.ecommerce.auctionplatform.modules.identity.application.dto.command.UpsertAddressCommand;
import com.ecommerce.auctionplatform.modules.identity.application.port.in.UserUseCase;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.AddressRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.PhoneUpdateRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.request.UserUpdateRequest;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.response.AddressResponse;
import com.ecommerce.auctionplatform.modules.identity.presentation.dto.response.UserResponse;
import com.ecommerce.auctionplatform.modules.identity.presentation.mapper.UserResponseMapper;
import com.ecommerce.auctionplatform.shared.presentation.mapper.FileUploadMapper;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequestMapping("/users")
public class UserController {

    UserUseCase userService;
    UserResponseMapper responseMapper;

    @GetMapping("/my-info")
    public UserResponse getMyInfo() {
        return responseMapper.toUserResponse(userService.getUserInfo());
    }

    @PutMapping("/my-info")
    public UserResponse updateMyInfo(@Valid @RequestBody UserUpdateRequest request) {
        return responseMapper.toUserResponse(
                userService.updateUserInfo(UpdateUserCommand.builder()
                        .name(request.name())
                        .email(request.email())
                        .gender(request.gender())
                        .dob(request.dob())
                        .avatarImage(request.avatarImage())
                        .build()));
    }

    @PostMapping(value = "/my-info/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse updateAvatar(@RequestParam("file") MultipartFile file) {
        return responseMapper.toUserResponse(
                userService.updateAvatar(FileUploadMapper.toContent(file)));
    }

    @PostMapping("/my-info/phone")
    public UserResponse updatePhone(@Valid @RequestBody PhoneUpdateRequest request) {
        return responseMapper.toUserResponse(
                userService.updatePhone(UpdatePhoneCommand.builder()
                        .firebaseIdToken(request.firebaseIdToken())
                        .build()));
    }

    @PostMapping("/my-info/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse addAddress(@Valid @RequestBody AddressRequest request) {
        return responseMapper.toAddressResponse(userService.addAddress(toCommand(request)));
    }

    @PutMapping("/my-info/addresses/{id}")
    public AddressResponse updateAddress(@PathVariable UUID id, @Valid @RequestBody AddressRequest request) {
        return responseMapper.toAddressResponse(userService.updateAddress(id, toCommand(request)));
    }

    @DeleteMapping("/my-info/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@PathVariable UUID id) {
        userService.deleteAddress(id);
    }

    private UpsertAddressCommand toCommand(AddressRequest request) {
        return UpsertAddressCommand.builder()
                .ward(request.ward())
                .district(request.district())
                .city(request.city())
                .addressLine(request.addressLine())
                .isDefault(request.isDefault())
                .build();
    }
}

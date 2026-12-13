package com.ecommerce.auctionplatform.modules.identity.presentation.rest;

import com.ecommerce.auctionplatform.modules.identity.application.port.in.EKycUseCase;
import com.ecommerce.auctionplatform.shared.presentation.mapper.FileUploadMapper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/ekyc")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EKycController {

    EKycUseCase eKycUseCase;

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyKyc(
            @RequestParam("front_image") MultipartFile frontImage,
            @RequestParam("back_image") MultipartFile backImage) {

        eKycUseCase.verifyKyc(
                FileUploadMapper.toContent(frontImage),
                FileUploadMapper.toContent(backImage));
    }
}

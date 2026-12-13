package com.ecommerce.auctionplatform.modules.dispute.presentation.rest;

import com.ecommerce.auctionplatform.modules.dispute.application.dto.command.CreateDisputeCommand;
import com.ecommerce.auctionplatform.modules.dispute.application.port.in.DisputeUseCase;
import com.ecommerce.auctionplatform.modules.dispute.presentation.dto.request.CreateDisputeRequest;
import com.ecommerce.auctionplatform.modules.dispute.presentation.dto.response.DisputeResponse;
import com.ecommerce.auctionplatform.modules.dispute.presentation.mapper.DisputeResponseMapper;
import com.ecommerce.auctionplatform.shared.presentation.mapper.FileUploadMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/disputes")
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeUseCase disputeService;
    private final DisputeResponseMapper responseMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DisputeResponse createDispute(
            @Valid @ModelAttribute CreateDisputeRequest request,
            @RequestParam(value = "files", required = false) MultipartFile[] files) {
        return responseMapper.toResponse(
                disputeService.createDispute(CreateDisputeCommand.builder()
                                .orderId(request.orderId())
                                .reason(request.reason())
                                .description(request.description())
                                .build(),
                        FileUploadMapper.toContents(files)));
    }

    @GetMapping("/me")
    public List<DisputeResponse> getMyDisputes() {
        return responseMapper.toResponses(disputeService.getMyDisputes());
    }

    @GetMapping("/{id}")
    public DisputeResponse getDisputeDetail(@PathVariable UUID id) {
        return responseMapper.toResponse(disputeService.getDisputeDetail(id));
    }
}

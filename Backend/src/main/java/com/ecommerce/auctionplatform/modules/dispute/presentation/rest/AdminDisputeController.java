package com.ecommerce.auctionplatform.modules.dispute.presentation.rest;

import com.ecommerce.auctionplatform.modules.dispute.application.dto.command.ResolveDisputeCommand;
import com.ecommerce.auctionplatform.modules.dispute.application.port.in.DisputeUseCase;
import com.ecommerce.auctionplatform.modules.dispute.presentation.dto.request.ResolveDisputeRequest;
import com.ecommerce.auctionplatform.modules.dispute.presentation.dto.response.DisputeResponse;
import com.ecommerce.auctionplatform.modules.dispute.presentation.mapper.DisputeResponseMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin/disputes")
@RequiredArgsConstructor
public class AdminDisputeController {

    private final DisputeUseCase disputeService;
    private final DisputeResponseMapper responseMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<DisputeResponse> getAllDisputes() {
        return responseMapper.toResponses(disputeService.getAllDisputes());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public DisputeResponse getDisputeDetail(@PathVariable UUID id) {
        return responseMapper.toResponse(disputeService.getDisputeDetail(id));
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    public DisputeResponse resolveDispute(
            @PathVariable UUID id,
            @Valid @RequestBody ResolveDisputeRequest request) {
        return responseMapper.toResponse(
                disputeService.resolveDispute(id, ResolveDisputeCommand.builder()
                        .outcome(request.outcome())
                        .resolution(request.resolution())
                        .build()));
    }
}

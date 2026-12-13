package com.ecommerce.auctionplatform.modules.auction.presentation.rest;

import com.ecommerce.auctionplatform.modules.auction.application.dto.command.AdminUpdateAuctionCommand;
import com.ecommerce.auctionplatform.modules.auction.application.port.in.AdminAuctionUseCase;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.request.AdminAuctionUpdateRequest;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.response.AuctionResponse;
import com.ecommerce.auctionplatform.modules.auction.presentation.mapper.AuctionResponseMapper;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Admin controller cho Auction module.
 * Yêu cầu role ADMIN — được kiểm tra bởi Spring Security @PreAuthorize.
 */
@RestController
@RequestMapping("/admin/auctions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuctionController {

    private final AdminAuctionUseCase adminAuctionUseCase;
    private final AuctionResponseMapper auctionResponseMapper;

    /**
     * GET /admin/auctions?status=...&category_id=...&page=1&limit=12
     */
    @GetMapping
    public PaginatedResult<AuctionResponse> getAllAuctions(
            @RequestParam(required = false) String status,
            @RequestParam(name = "category_id", required = false) String categoryId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer limit,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "false") Boolean ascending) {

        return adminAuctionUseCase.getAllAuctions(status, categoryId,
                new PaginationRequest(page, limit, sortBy, ascending))
                .map(auctionResponseMapper::toAuctionResponse);
    }

    /**
     * PUT /admin/auctions/{id}/status?status=APPROVED
     * Duyệt hoặc từ chối phiên đấu giá.
     */
    @PutMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateAuctionStatus(@PathVariable UUID id, @RequestParam String status) {
        adminAuctionUseCase.updateAuctionStatus(id, status);
    }

    /**
     * PUT /admin/auctions/{id}
     * Cập nhật thông tin phiên đấu giá (chỉ được sửa trước khi bắt đầu).
     */
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateAuction(
            @PathVariable UUID id,
            @RequestBody AdminAuctionUpdateRequest request) {
        UUID categoryId = request.categoryId() == null || request.categoryId().isBlank()
                ? null : UUID.fromString(request.categoryId());

        adminAuctionUseCase.updateAuction(id, new AdminUpdateAuctionCommand(
                request.name(), request.description(), request.origin(), categoryId,
                request.condition(), request.manufactureYear(), request.startPrice(),
                request.stepPrice(), request.depositAmount(), request.startTime(), request.endTime()));
    }

    /**
     * DELETE /admin/auctions/{id}
     * Hủy phiên đấu giá (chỉ được hủy khi chưa ACTIVE).
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAuction(@PathVariable UUID id) {
        adminAuctionUseCase.deleteAuction(id);
    }
}

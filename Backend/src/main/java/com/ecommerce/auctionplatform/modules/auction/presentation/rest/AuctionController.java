package com.ecommerce.auctionplatform.modules.auction.presentation.rest;

import com.ecommerce.auctionplatform.modules.auction.application.dto.command.CreateAuctionCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.command.PlaceBidCommand;
import com.ecommerce.auctionplatform.modules.auction.application.port.in.AuctionUseCase;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.request.AuctionCreationRequest;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.request.BidRequest;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.response.AuctionCreationResponse;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.response.AuctionDetailResponse;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.response.AuctionResponse;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.response.BidResponse;
import com.ecommerce.auctionplatform.modules.auction.presentation.mapper.AuctionResponseMapper;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import com.ecommerce.auctionplatform.shared.presentation.mapper.FileUploadMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Presentation layer của Auction module — chỉ nhận request, delegate xuống UseCase, trả response.
 * Controller không chứa bất kỳ business logic nào.
 */
@RestController
@RequestMapping("/auctions")
@RequiredArgsConstructor
public class AuctionController {

    private final AuctionUseCase auctionService;
    private final AuctionResponseMapper auctionResponseMapper;

    /**
     * GET /auctions?status=ACTIVE&category_id=...&page=1&limit=12
     * Trả về PaginatedResult với meta đầy đủ (total, totalPages, hasNextPage...)
     */
    @GetMapping
    public PaginatedResult<AuctionResponse> getAllAuctions(
            @RequestParam(required = false) String status,
            @RequestParam(name = "category_id", required = false) String categoryId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "12") Integer limit,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "false") Boolean ascending) {

        return auctionService.getAllAuctions(
                status, categoryId,
                new PaginationRequest(page, limit, sortBy, ascending))
                .map(auctionResponseMapper::toAuctionResponse);
    }

    /**
     * POST /auctions/create-auction
     * Tạo phiên đấu giá mới. Trả về trực tiếp DTO, không bọc wrapper.
     */
    @PostMapping("/create-auction")
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionCreationResponse createAuction(@Valid @ModelAttribute AuctionCreationRequest request) {
        return auctionResponseMapper.toCreationResponse(auctionService.createAuction(toCommand(request)));
    }

    /**
     * GET /auctions/{id}
     * Chi tiết phiên đấu giá.
     */
    @GetMapping("/{id}")
    public AuctionDetailResponse getAuctionDetail(@PathVariable UUID id) {
        return auctionResponseMapper.toDetailResponse(auctionService.getAuctionDetail(id));
    }

    /**
     * GET /auctions/{id}/bids
     * Danh sách bid của phiên đấu giá.
     */
    @GetMapping("/{id}/bids")
    public List<BidResponse> getAuctionBids(@PathVariable UUID id) {
        return auctionResponseMapper.toBidResponses(auctionService.getAuctionBids(id));
    }

    /**
     * POST /auctions/{id}/bid
     * Đặt giá. Mọi lỗi business (giá thấp, không active, v.v.) được ném ra Exception
     * và bắt bởi GlobalExceptionHandle → ProblemDetail RFC 9457.
     */
    @PostMapping("/{id}/bid")
    public BidResponse placeBid(
            @PathVariable UUID id,
            @RequestBody @Valid BidRequest request) {
        return auctionResponseMapper.toBidResponse(auctionService.placeBid(id, PlaceBidCommand.builder()
                .bidAmount(request.bidAmount())
                .build()));
    }

    // --- Private helpers ---

    private CreateAuctionCommand toCommand(AuctionCreationRequest request) {
        return CreateAuctionCommand.builder()
                .name(request.getName())
                .description(request.getDescription())
                .origin(request.getOrigin())
                .categoryId(request.getCategoryId())
                .condition(request.getCondition())
                .startPrice(request.getStartPrice())
                .stepPrice(request.getStepPrice())
                .depositAmount(request.getDepositAmount())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .reservePrice(request.getReservePrice())
                .buyNowPrice(request.getBuyNowPrice())
                .autoExtend(request.getAutoExtend())
                .extendMinutes(request.getExtendMinutes())
                .relistId(request.getRelistId())
                .files(FileUploadMapper.toContents(request.getFiles()))
                .build();
    }
}

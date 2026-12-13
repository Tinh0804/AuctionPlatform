package com.ecommerce.auctionplatform.modules.auction.application.port.in;

import com.ecommerce.auctionplatform.modules.auction.application.dto.command.CreateAuctionCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.command.PlaceBidCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionCreationResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionDetailResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionResponse;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.BidResponse;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;

import java.util.List;
import java.util.UUID;

/**
 * Input Port (Use Case) cho Auction — định nghĩa những gì module auction có thể làm.
 * Controller gọi vào đây; không bao giờ gọi thẳng xuống Service.
 */
public interface AuctionUseCase {

    /**
     * Tạo phiên đấu giá mới.
     * @throws AppException(UNAUTHORIZED) nếu chưa đăng nhập
     * @throws AppException(USER_NOT_FOUND) nếu không tìm thấy profile
     */
    AuctionCreationResponse createAuction(CreateAuctionCommand command);

    /**
     * Lấy danh sách phiên đấu giá (có filter + phân trang).
     */
    PaginatedResult<AuctionResponse> getAllAuctions(String status, String categoryId, PaginationRequest pagination);

    /**
     * Lấy chi tiết một phiên đấu giá.
     * @throws AppException(AUCTION_NOT_FOUND) nếu không tìm thấy
     */
    AuctionDetailResponse getAuctionDetail(UUID id);

    /**
     * Lấy danh sách tất cả bids của một phiên đấu giá.
     */
    List<BidResponse> getAuctionBids(UUID id);

    /**
     * Đặt giá vào phiên đấu giá.
     * Có nhiều nhánh kết quả: thành công, giá thấp, auction không active, đặt giá auction của chính mình, v.v.
     */
    BidResponse placeBid(UUID auctionId, PlaceBidCommand command);

    // --- Internal Use Cases (gọi từ scheduler / internal events) ---

    void activateAuction(String auctionId);

    void closeAuction(String auctionId);

    void handlePaymentExpiry(UUID recordId);

    void processAllStuckEntities();
}

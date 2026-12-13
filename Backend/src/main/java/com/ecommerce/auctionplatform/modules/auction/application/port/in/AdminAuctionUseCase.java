package com.ecommerce.auctionplatform.modules.auction.application.port.in;

import com.ecommerce.auctionplatform.modules.auction.application.dto.command.AdminUpdateAuctionCommand;
import com.ecommerce.auctionplatform.modules.auction.application.dto.response.AuctionResponse;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;

import java.util.UUID;

/**
 * Input Port cho các chức năng quản trị auction (Admin only).
 */
public interface AdminAuctionUseCase {

    PaginatedResult<AuctionResponse> getAllAuctions(String status, String categoryId, PaginationRequest pagination);

    void updateAuctionStatus(UUID id, String status);

    void updateAuction(UUID id, AdminUpdateAuctionCommand command);

    void deleteAuction(UUID id);
}

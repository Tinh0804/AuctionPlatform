package com.ecommerce.auctionplatform.modules.auction.presentation.rest;

import com.ecommerce.auctionplatform.modules.auction.application.port.in.AdminStatsUseCase;
import com.ecommerce.auctionplatform.modules.auction.presentation.dto.response.AdminStatsResponse;
import com.ecommerce.auctionplatform.modules.auction.presentation.mapper.AuctionResponseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final AdminStatsUseCase adminStatsService;
    private final AuctionResponseMapper responseMapper;

    @GetMapping("/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminStatsResponse getOverviewStats(
            @RequestParam(value = "period", defaultValue = "week") String period) {
        return responseMapper.toAdminStatsResponse(adminStatsService.getOverviewStats(period));
    }
}

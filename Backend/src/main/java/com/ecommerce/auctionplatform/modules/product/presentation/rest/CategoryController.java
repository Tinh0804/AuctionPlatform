package com.ecommerce.auctionplatform.modules.product.presentation.rest;

import com.ecommerce.auctionplatform.modules.product.application.port.in.CategoryUseCase;
import com.ecommerce.auctionplatform.modules.product.presentation.dto.response.CategoryResponse;
import com.ecommerce.auctionplatform.modules.product.presentation.mapper.ProductResponseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/auctions/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryUseCase categoryUseCase;
    private final ProductResponseMapper responseMapper;

    @GetMapping
    public List<CategoryResponse> getCategories() {
        return responseMapper.toCategoryResponses(categoryUseCase.getAllCategories());
    }
}

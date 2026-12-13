package com.ecommerce.auctionplatform.modules.product.presentation.rest;

import com.ecommerce.auctionplatform.modules.product.application.dto.command.UpsertCategoryCommand;
import com.ecommerce.auctionplatform.modules.product.application.port.in.CategoryUseCase;
import com.ecommerce.auctionplatform.modules.product.presentation.dto.request.CategoryRequest;
import com.ecommerce.auctionplatform.modules.product.presentation.dto.response.CategoryResponse;
import com.ecommerce.auctionplatform.modules.product.presentation.mapper.ProductResponseMapper;
import com.ecommerce.auctionplatform.shared.presentation.mapper.FileUploadMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCategoryController {
    private final CategoryUseCase categoryUseCase;
    private final ProductResponseMapper responseMapper;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@ModelAttribute @Valid CategoryRequest request) {
        return responseMapper.toCategoryResponse(categoryUseCase.createCategory(toCommand(request)));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CategoryResponse updateCategory(
            @PathVariable UUID id,
            @ModelAttribute @Valid CategoryRequest request
    ) {
        return responseMapper.toCategoryResponse(categoryUseCase.updateCategory(id, toCommand(request)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable UUID id) {
        categoryUseCase.deleteCategory(id);
    }

    private UpsertCategoryCommand toCommand(CategoryRequest request) {
        UUID parentId = request.parentId() == null || request.parentId().isBlank()
                ? null
                : UUID.fromString(request.parentId());
        return new UpsertCategoryCommand(
                request.name(),
                request.description(),
                parentId,
                request.image() == null || request.image().isEmpty()
                        ? null
                        : FileUploadMapper.toContent(request.image()));
    }
}

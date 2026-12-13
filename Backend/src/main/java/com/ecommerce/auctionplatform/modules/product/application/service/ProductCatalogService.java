package com.ecommerce.auctionplatform.modules.product.application.service;

import com.ecommerce.auctionplatform.modules.product.application.port.in.ProductCatalogUseCase;
import com.ecommerce.auctionplatform.modules.product.domain.enums.ProductCondition;
import com.ecommerce.auctionplatform.modules.product.domain.enums.ProductStatus;
import com.ecommerce.auctionplatform.modules.product.domain.model.Image;
import com.ecommerce.auctionplatform.modules.product.domain.model.Product;
import com.ecommerce.auctionplatform.modules.product.domain.repository.CategoryRepository;
import com.ecommerce.auctionplatform.modules.product.domain.repository.ImageRepository;
import com.ecommerce.auctionplatform.modules.product.domain.repository.ProductRepository;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductCatalogService implements ProductCatalogUseCase {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ImageRepository imageRepository;

    @Override
    @Transactional
    public Optional<UUID> createProduct(ProductDraft draft) {
        return categoryRepository.findById(draft.categoryId()).map(category -> productRepository.save(Product.builder()
                .userId(draft.sellerId())
                .category(category)
                .name(draft.name())
                .condition(parseCondition(draft.condition()))
                .description(draft.description())
                .origin(draft.origin())
                .status(ProductStatus.PENDING)
                .build()).getId());
    }

    @Override
    @Transactional
    public void addProductImage(UUID productId, String fileUrl, boolean cover, int sortOrder) {
        imageRepository.save(Image.builder()
                .productId(productId)
                .fileUrl(fileUrl)
                .isCover(cover)
                .sortOrder(sortOrder)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductSummary> findProduct(UUID productId) {
        return productRepository.findById(productId).map(product -> new ProductSummary(
                product.getId(),
                product.getName(),
                product.getCategory() == null ? null : product.getCategory().getName(),
                product.getOrigin(),
                product.getCondition() == null ? null : product.getCondition().name(),
                product.getManufactureYear()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MediaSummary> findProductImages(UUID productId) {
        return imageRepository.findByProductId(productId).stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional
    public void updateProduct(UUID productId, ProductUpdate update) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new AppException(ErrorCode.BAD_REQUEST));
        product.updateInfo(
                update.name(),
                null,
                update.condition() == null ? null : parseCondition(update.condition()),
                update.origin(),
                update.manufactureYear());
        if (update.categoryId() != null) {
            product.moveToCategory(categoryRepository.findById(update.categoryId())
                    .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND)));
        }
        productRepository.save(product);
    }

    @Override
    @Transactional
    public void reviewProduct(UUID productId, boolean approved) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new AppException(ErrorCode.BAD_REQUEST));
        if (approved) product.approve();
        else product.reject();
        productRepository.save(product);
    }

    private MediaSummary toSummary(Image image) {
        return new MediaSummary(image.getFileUrl(), Boolean.TRUE.equals(image.getIsCover()));
    }

    private ProductCondition parseCondition(String condition) {
        String normalized = "USED".equalsIgnoreCase(condition) ? "LIKE_NEW" : condition;
        return ProductCondition.valueOf(normalized.toUpperCase(Locale.ROOT));
    }
}

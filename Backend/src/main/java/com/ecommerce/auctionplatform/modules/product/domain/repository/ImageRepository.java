package com.ecommerce.auctionplatform.modules.product.domain.repository;

import com.ecommerce.auctionplatform.modules.product.domain.model.Image;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ImageRepository extends RepositoryPort {
    Image save(Image image);
    Optional<Image> findById(UUID id);
    List<Image> findByProductId(UUID productId);
    List<Image> findByProductIdOrderByIsCoverDesc(UUID productId);
    Optional<Image> findFirstByProductIdOrderByIsCoverDesc(UUID productId);
    void deleteByProductId(UUID productId);

}

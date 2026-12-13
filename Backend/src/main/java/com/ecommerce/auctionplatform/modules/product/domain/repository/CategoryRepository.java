package com.ecommerce.auctionplatform.modules.product.domain.repository;

import com.ecommerce.auctionplatform.modules.product.domain.model.Category;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends RepositoryPort {
    Category save(Category category);
    Optional<Category> findById(UUID id);
    List<Category> findAll();
    void deleteById(UUID id);
}

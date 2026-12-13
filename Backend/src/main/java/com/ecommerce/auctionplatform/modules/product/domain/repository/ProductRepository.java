package com.ecommerce.auctionplatform.modules.product.domain.repository;

import com.ecommerce.auctionplatform.modules.product.domain.model.Product;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends RepositoryPort {
    Product save(Product product);
    Optional<Product> findById(UUID id);
    List<Product> findAll();
    long countByCategoryId(UUID categoryId);
}

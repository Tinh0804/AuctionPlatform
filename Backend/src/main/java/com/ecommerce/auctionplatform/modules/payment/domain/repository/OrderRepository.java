package com.ecommerce.auctionplatform.modules.payment.domain.repository;

import com.ecommerce.auctionplatform.modules.payment.domain.model.Order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.ecommerce.auctionplatform.modules.payment.domain.valueobject.OrderSearchCriteria;
import com.ecommerce.auctionplatform.shared.domain.model.PageResult;
import com.ecommerce.auctionplatform.shared.domain.model.RepositoryPort;

public interface OrderRepository extends RepositoryPort {
    Order save(Order order);
    Optional<Order> findById(UUID id);
    Optional<Order> findByIdForUpdate(UUID id);
    Optional<Order> findByAuctionRecordId(UUID auctionRecordId);
    List<Order> findByBuyerIdOrderByCreatedAtDesc(UUID buyerId);
    List<Order> findBySellerIdOrderByCreatedAtDesc(UUID sellerId);
    PageResult<Order> search(OrderSearchCriteria criteria);
}

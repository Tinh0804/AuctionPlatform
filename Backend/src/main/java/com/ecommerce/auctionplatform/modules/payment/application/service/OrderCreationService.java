package com.ecommerce.auctionplatform.modules.payment.application.service;

import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderCreationUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.AuctionQueryPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.AuctionRecordView;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.OrderStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Order;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderCreationService implements OrderCreationUseCase {
    private final AuctionQueryPort auctionQueryPort;
    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public void createForWinner(UUID auctionId, UUID winnerId) {
        AuctionRecordView winnerRecord = auctionQueryPort.findRecord(auctionId, winnerId).orElse(null);
        if (winnerRecord == null) {
            log.error("Could not find winning record for user {} in auction {}", winnerId, auctionId);
            return;
        }
        if (orderRepository.findByAuctionRecordId(winnerRecord.id()).isPresent()) {
            log.info("Order already exists for auctionRecord {}; skipping duplicate creation", winnerRecord.id());
            return;
        }
        orderRepository.save(Order.builder()
                .auctionRecordId(winnerRecord.id())
                .sellerId(winnerRecord.sellerId())
                .buyerId(winnerId)
                .totalAmount(winnerRecord.finalPrice())
                .status(OrderStatus.PENDING_PAYMENT)
                .build());
    }

    @Override
    @Transactional
    public void cancelForAbandonedRecord(UUID auctionRecordId) {
        orderRepository.findByAuctionRecordId(auctionRecordId)
                .flatMap(existing -> orderRepository.findByIdForUpdate(existing.getId()))
                .ifPresent(order -> {
                    if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                        order.cancel();
                        orderRepository.save(order);
                        log.info("Cancelled unpaid order {} for abandoned auctionRecord {}", order.getId(), auctionRecordId);
                    }
                });
    }
}

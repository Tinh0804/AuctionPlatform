package com.ecommerce.auctionplatform.modules.payment.application.service;

import com.ecommerce.auctionplatform.modules.payment.application.dto.response.OrderResponse;
import com.ecommerce.auctionplatform.modules.payment.application.mapper.OrderMapper;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.AdminOrderUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderUseCase;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.OrderStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionType;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Order;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Transaction;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Wallet;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.OrderRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.TransactionRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.WalletRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.valueobject.OrderSearchCriteria;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginationRequest;
import com.ecommerce.auctionplatform.shared.domain.model.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminOrderService implements AdminOrderUseCase {
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderUseCase orderUseCase;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional(readOnly = true)
    public PaginatedResult<OrderResponse> getAllOrders(String status, PaginationRequest pagination) {
        OrderStatus parsedStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                parsedStatus = OrderStatus.valueOf(status.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                throw new AppException(ErrorCode.BAD_REQUEST);
            }
        }
        PageResult<Order> page = orderRepository.search(new OrderSearchCriteria(
                parsedStatus,
                pagination.page() - 1, pagination.limit(),
                pagination.sortBy(), pagination.ascending()));
        return PaginatedResult.of(
                page.items().stream().map(orderMapper::toOrderResponse).toList(),
                pagination.page(), pagination.limit(), page.totalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderDetail(UUID id) {
        return orderMapper.toOrderResponse(order(id));
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(UUID id) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new AppException(ErrorCode.INVALID_STATUS);
        }

        if (order.getStatus() == OrderStatus.PAID
                || order.getStatus() == OrderStatus.SHIPPING
                || order.getStatus() == OrderStatus.DISPUTED) {
            Wallet sellerWallet = walletRepository.findByUserIdForUpdate(order.getSellerId())
                    .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
            Wallet buyerWallet = walletRepository.findByUserIdForUpdate(order.getBuyerId())
                    .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));

            sellerWallet.deductFrozenBalance(order.getTotalAmount());
            buyerWallet.addBalance(order.getTotalAmount());
            walletRepository.save(sellerWallet);
            walletRepository.save(buyerWallet);

            transactionRepository.save(Transaction.builder()
                    .walletId(buyerWallet.getId())
                    .type(TransactionType.DISPUTE_REFUND)
                    .amount(order.getTotalAmount())
                    .balanceAfter(buyerWallet.getAvailableBalance())
                    .status(TransactionStatus.SUCCESS)
                    .referenceType("ORDER")
                    .referenceId(order.getId())
                    .note("Admin huỷ đơn và hoàn tiền đơn hàng " + order.getId())
                    .build());
        }

        order.cancel();
        return orderMapper.toOrderResponse(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderResponse forcePayOrder(UUID id) {
        Order order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new AppException(ErrorCode.INVALID_STATUS);
        }
        orderUseCase.handleGatewayPaymentSuccess(id, order.getTotalAmount());
        return orderMapper.toOrderResponse(order(id));
    }

    private Order order(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
    }
}

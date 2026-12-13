package com.ecommerce.auctionplatform.modules.payment.application.service;

import com.ecommerce.auctionplatform.config.properties.AppProperties;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.PaymentDisputeUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.AuctionQueryPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.AuctionRecordView;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.UserPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.UserView;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.OrderStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionType;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.WalletStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Order;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Transaction;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Wallet;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.OrderRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.TransactionRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.WalletRepository;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentDisputeService implements PaymentDisputeUseCase {
    private final OrderRepository orderRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final AuctionQueryPort auctionQueryPort;
    private final UserPort userPort;
    private final AppProperties appProperties;

    @Override
    @Transactional(readOnly = true)
    public Optional<DisputeOrderSnapshot> findOrder(UUID orderId) {
        return orderRepository.findById(orderId).map(this::toSnapshot);
    }

    @Override
    @Transactional
    public void markOrderDisputed(UUID orderId) {
        Order order = getOrderForUpdate(orderId);
        order.markAsDisputed();
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public void settleBuyerWin(UUID orderId, UUID disputeId) {
        Order order = getOrderForUpdate(orderId);
        if (order.getStatus() != OrderStatus.DISPUTED) {
            throw new AppException(ErrorCode.INVALID_STATUS);
        }
        Wallet sellerWallet = getWalletForUpdate(order.getSellerId());
        Wallet buyerWallet = getWalletForUpdate(order.getBuyerId());
        sellerWallet.deductFrozenBalance(order.getTotalAmount());
        buyerWallet.addBalance(order.getTotalAmount());
        walletRepository.save(sellerWallet);
        walletRepository.save(buyerWallet);
        saveTransaction(buyerWallet, order.getTotalAmount(), TransactionType.DISPUTE_REFUND,
                "Hoàn tiền do thắng khiếu nại sản phẩm: " + productName(order), disputeId);
        order.cancel();
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public void settleSellerWin(UUID orderId, UUID disputeId, UUID adminId) {
        Order order = getOrderForUpdate(orderId);
        if (order.getStatus() != OrderStatus.DISPUTED) {
            throw new AppException(ErrorCode.INVALID_STATUS);
        }
        Wallet sellerWallet = getWalletForUpdate(order.getSellerId());
        sellerWallet.deductFrozenBalance(order.getTotalAmount());

        BigDecimal platformFee = platformFee(order);
        BigDecimal sellerReceived = order.getTotalAmount().subtract(platformFee);
        sellerWallet.addBalance(sellerReceived);
        walletRepository.save(sellerWallet);
        saveTransaction(sellerWallet, sellerReceived, TransactionType.ESCROW_RELEASE,
                "Giải ngân (Thắng khiếu nại) sản phẩm: " + productName(order), disputeId);

        UUID systemAdminId = userPort.findAdminUser().map(UserView::id).orElse(adminId);
        Wallet adminWallet = walletRepository.findByUserIdForUpdate(systemAdminId)
                .orElseGet(() -> walletRepository.save(Wallet.builder()
                        .userId(systemAdminId)
                        .availableBalance(BigDecimal.ZERO)
                        .frozenBalance(BigDecimal.ZERO)
                        .status(WalletStatus.ACTIVE)
                        .createdAt(LocalDateTime.now())
                        .build()));
        if (platformFee.signum() > 0) {
            adminWallet.addBalance(platformFee);
            walletRepository.save(adminWallet);
            saveTransaction(adminWallet, platformFee, TransactionType.PLATFORM_FEE,
                    "Phí nền tảng từ sản phẩm: " + productName(order), null);
        }

        order.markAsCompleted();
        orderRepository.save(order);
    }

    private DisputeOrderSnapshot toSnapshot(Order order) {
        AuctionRecordView record = auctionRecord(order).orElse(null);
        return new DisputeOrderSnapshot(
                order.getId(), order.getAuctionRecordId(), order.getBuyerId(), order.getSellerId(),
                order.getTotalAmount(),
                order.getStatus() == OrderStatus.PAID || order.getStatus() == OrderStatus.SHIPPING,
                order.getTrackingCode(),
                order.getUpdatedAt() == null ? order.getCreatedAt() : order.getUpdatedAt(),
                record == null ? null : record.productName(),
                record == null ? null : record.productImageUrl());
    }

    private Order getOrderForUpdate(UUID orderId) {
        return orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_NOT_FOUND));
    }

    private Wallet getWalletForUpdate(UUID userId) {
        return walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
    }

    private Optional<AuctionRecordView> auctionRecord(Order order) {
        return order.getAuctionRecordId() == null
                ? Optional.empty()
                : auctionQueryPort.findRecord(order.getAuctionRecordId());
    }

    private String productName(Order order) {
        return auctionRecord(order).map(AuctionRecordView::productName).orElse("Unknown");
    }

    private BigDecimal platformFee(Order order) {
        return auctionRecord(order)
                .map(AuctionRecordView::platformFee)
                .filter(fee -> fee.signum() > 0 && fee.compareTo(order.getTotalAmount()) <= 0)
                .orElseGet(() -> order.getTotalAmount()
                        .multiply(appProperties.platformFeeRate())
                        .setScale(2, RoundingMode.HALF_UP)
                        .min(order.getTotalAmount()));
    }

    private void saveTransaction(Wallet wallet, BigDecimal amount, TransactionType type, String note, UUID disputeId) {
        transactionRepository.save(Transaction.builder()
                .walletId(wallet.getId())
                .amount(amount)
                .balanceAfter(wallet.getAvailableBalance())
                .type(type)
                .status(TransactionStatus.SUCCESS)
                .note(note)
                .referenceType(disputeId == null ? null : "DISPUTE")
                .referenceId(disputeId)
                .build());
    }
}

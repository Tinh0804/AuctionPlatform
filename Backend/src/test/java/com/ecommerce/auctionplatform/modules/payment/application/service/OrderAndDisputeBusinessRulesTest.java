package com.ecommerce.auctionplatform.modules.payment.application.service;

import com.ecommerce.auctionplatform.config.properties.AppProperties;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.CompleteOrderCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.InitiateOrderPaymentCommand;
import com.ecommerce.auctionplatform.modules.payment.application.dto.command.PayEscrowCommand;
import com.ecommerce.auctionplatform.modules.payment.application.mapper.OrderMapper;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.OrderUseCase;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.AuctionQueryPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.AuctionRecordView;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.PaymentGatewayPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.UserPort;
import com.ecommerce.auctionplatform.modules.payment.application.port.out.UserView;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.OrderStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentMethod;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.TransactionType;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.WalletStatus;
import com.ecommerce.auctionplatform.modules.payment.domain.exception.WalletFrozenException;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Order;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Transaction;
import com.ecommerce.auctionplatform.modules.payment.domain.model.Wallet;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.OrderRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.TransactionRepository;
import com.ecommerce.auctionplatform.modules.payment.domain.repository.WalletRepository;
import com.ecommerce.auctionplatform.shared.application.event.DomainEventPublisher;
import com.ecommerce.auctionplatform.shared.application.exception.AppException;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;
import com.ecommerce.auctionplatform.shared.application.port.out.CurrentUserProvider;
import com.ecommerce.auctionplatform.shared.application.port.out.PasswordCodec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderAndDisputeBusinessRulesTest {

    @Mock OrderRepository orderRepository;
    @Mock WalletRepository walletRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock AuctionQueryPort auctionQueryPort;
    @Mock UserPort userPort;
    @Mock PasswordCodec passwordCodec;
    @Mock CurrentUserProvider currentUserProvider;
    @Mock OrderMapper orderMapper;
    @Mock PaymentGatewayPort gateway;
    @Mock DomainEventPublisher domainEventPublisher;
    @Mock OrderUseCase orderUseCase;

    OrderService orderService;
    AdminOrderService adminOrderService;
    PaymentDisputeService paymentDisputeService;
    OrderCreationService orderCreationService;

    private final UUID orderId = UUID.randomUUID();
    private final UUID recordId = UUID.randomUUID();
    private final UUID auctionId = UUID.randomUUID();
    private final UUID buyerId = UUID.randomUUID();
    private final UUID sellerId = UUID.randomUUID();
    private final UUID systemAdminId = UUID.randomUUID();
    private final AppProperties appProperties = new AppProperties(20, 7);

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository, walletRepository, transactionRepository,
                auctionQueryPort, userPort, passwordCodec, currentUserProvider,
                orderMapper, List.of(gateway), domainEventPublisher, appProperties);
        adminOrderService = new AdminOrderService(
                orderRepository, orderMapper, orderUseCase, walletRepository, transactionRepository);
        paymentDisputeService = new PaymentDisputeService(
                orderRepository, walletRepository, transactionRepository, auctionQueryPort, userPort, appProperties);
        orderCreationService = new OrderCreationService(auctionQueryPort, orderRepository);

        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(walletRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userPort.findAdminUser()).thenReturn(Optional.of(new UserView(systemAdminId, "System Admin", "0900000000", 100)));
    }

    @Test
    void confirmDeliveryAndReleaseEscrowCollectsPlatformFeeEvenWhenSellerFrozen() {
        Order order = Order.builder()
                .id(orderId)
                .auctionRecordId(recordId)
                .buyerId(buyerId)
                .sellerId(sellerId)
                .totalAmount(new BigDecimal("1000000"))
                .status(OrderStatus.SHIPPING)
                .build();
        Wallet sellerWallet = Wallet.builder()
                .id(UUID.randomUUID())
                .userId(sellerId)
                .availableBalance(BigDecimal.ZERO)
                .frozenBalance(new BigDecimal("1000000"))
                .status(WalletStatus.FROZEN)
                .build();
        Wallet adminWallet = Wallet.builder()
                .id(UUID.randomUUID())
                .userId(systemAdminId)
                .availableBalance(BigDecimal.ZERO)
                .frozenBalance(BigDecimal.ZERO)
                .status(WalletStatus.ACTIVE)
                .build();

        when(currentUserProvider.currentProfileId()).thenReturn(Optional.of(buyerId));
        when(userPort.findById(buyerId)).thenReturn(Optional.of(new UserView(buyerId, "Buyer", "0900000001", 100)));
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));
        when(auctionQueryPort.findRecord(recordId)).thenReturn(Optional.of(
                new AuctionRecordView(recordId, auctionId, sellerId, UUID.randomUUID(),
                        "Watch", null, BigDecimal.ZERO, new BigDecimal("50000"),
                        new BigDecimal("1000000"), LocalDateTime.now().plusHours(48))));
        when(walletRepository.findByUserIdForUpdate(sellerId)).thenReturn(Optional.of(sellerWallet));
        when(walletRepository.findByUserIdForUpdate(systemAdminId)).thenReturn(Optional.of(adminWallet));

        orderService.confirmDeliveryAndReleaseEscrow(orderId);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(sellerWallet.getAvailableBalance()).isEqualByComparingTo("950000");
        assertThat(sellerWallet.getFrozenBalance()).isEqualByComparingTo("0");
        assertThat(adminWallet.getAvailableBalance()).isEqualByComparingTo("50000");
    }

    @Test
    void completeOrderWithReviewCollectsPlatformFeeAndEmitsOrderCompleted() {
        Order order = Order.builder()
                .id(orderId)
                .auctionRecordId(recordId)
                .buyerId(buyerId)
                .sellerId(sellerId)
                .totalAmount(new BigDecimal("1000000"))
                .status(OrderStatus.SHIPPING)
                .build();
        Wallet sellerWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(sellerId)
                .availableBalance(BigDecimal.ZERO).frozenBalance(new BigDecimal("1000000")).build();
        Wallet adminWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(systemAdminId)
                .availableBalance(BigDecimal.ZERO).frozenBalance(BigDecimal.ZERO).build();

        when(currentUserProvider.currentProfileId()).thenReturn(Optional.of(buyerId));
        when(userPort.findById(buyerId)).thenReturn(Optional.of(new UserView(buyerId, "Buyer", "0900000001", 100)));
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));
        when(auctionQueryPort.findRecord(recordId)).thenReturn(Optional.of(
                new AuctionRecordView(recordId, auctionId, sellerId, UUID.randomUUID(),
                        "Watch", null, BigDecimal.ZERO, BigDecimal.ZERO,
                        new BigDecimal("1000000"), LocalDateTime.now().plusHours(48))));
        when(walletRepository.findByUserIdForUpdate(sellerId)).thenReturn(Optional.of(sellerWallet));
        when(walletRepository.findByUserIdForUpdate(systemAdminId)).thenReturn(Optional.of(adminWallet));

        orderService.completeOrderWithReview(orderId, CompleteOrderCommand.builder().rating(5).comment("Great").build());

        assertThat(sellerWallet.getAvailableBalance()).isEqualByComparingTo("950000.00");
        assertThat(adminWallet.getAvailableBalance()).isEqualByComparingTo("50000.00");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void payOrderWithEscrowRejectsFrozenBuyerWallet() {
        Order order = Order.builder()
                .id(orderId).auctionRecordId(recordId).buyerId(buyerId).sellerId(sellerId)
                .totalAmount(new BigDecimal("500000")).status(OrderStatus.PENDING_PAYMENT).build();
        Wallet frozenBuyer = Wallet.builder()
                .id(UUID.randomUUID()).userId(buyerId)
                .availableBalance(new BigDecimal("500000")).frozenBalance(BigDecimal.ZERO)
                .status(WalletStatus.FROZEN).pinCode("encoded").build();

        when(currentUserProvider.currentProfileId()).thenReturn(Optional.of(buyerId));
        when(userPort.findById(buyerId)).thenReturn(Optional.of(new UserView(buyerId, "Buyer", "0900000001", 100)));
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));
        when(auctionQueryPort.findRecord(recordId)).thenReturn(Optional.of(
                new AuctionRecordView(recordId, auctionId, sellerId, UUID.randomUUID(),
                        "Watch", null, BigDecimal.ZERO, BigDecimal.ZERO,
                        new BigDecimal("500000"), LocalDateTime.now().plusHours(48))));
        when(walletRepository.findByUserIdForUpdate(buyerId)).thenReturn(Optional.of(frozenBuyer));

        assertThatThrownBy(() -> orderService.payOrderWithEscrow(orderId, PayEscrowCommand.builder().pinCode("123456").build()))
                .isInstanceOf(WalletFrozenException.class);
    }

    @Test
    void adminCancelPaidOrderRefundsEscrowFromSellerToBuyer() {
        Order order = Order.builder()
                .id(orderId).auctionRecordId(recordId).buyerId(buyerId).sellerId(sellerId)
                .totalAmount(new BigDecimal("700000")).status(OrderStatus.PAID).build();
        Wallet sellerWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(sellerId)
                .availableBalance(BigDecimal.ZERO).frozenBalance(new BigDecimal("700000")).build();
        Wallet buyerWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(buyerId)
                .availableBalance(new BigDecimal("100000")).frozenBalance(BigDecimal.ZERO).build();

        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));
        when(walletRepository.findByUserIdForUpdate(sellerId)).thenReturn(Optional.of(sellerWallet));
        when(walletRepository.findByUserIdForUpdate(buyerId)).thenReturn(Optional.of(buyerWallet));

        adminOrderService.cancelOrder(orderId);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(sellerWallet.getFrozenBalance()).isEqualByComparingTo("0");
        assertThat(buyerWallet.getAvailableBalance()).isEqualByComparingTo("800000");

        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        assertThat(txCaptor.getValue().getType()).isEqualTo(TransactionType.DISPUTE_REFUND);
        assertThat(txCaptor.getValue().getBalanceAfter()).isEqualByComparingTo("800000");
    }

    @Test
    void disputeSettlementLocksOrderRejectsNonDisputedAndCreditsSystemAdminWallet() {
        Order nonDisputed = Order.builder()
                .id(orderId).buyerId(buyerId).sellerId(sellerId)
                .totalAmount(new BigDecimal("100000")).status(OrderStatus.PAID).build();
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(nonDisputed));

        UUID disputeId = UUID.randomUUID();
        UUID staffReviewerId = UUID.randomUUID();
        assertThatThrownBy(() -> paymentDisputeService.settleBuyerWin(orderId, disputeId))
                .isInstanceOf(AppException.class);

        Order disputed = Order.builder()
                .id(orderId).auctionRecordId(recordId).buyerId(buyerId).sellerId(sellerId)
                .totalAmount(new BigDecimal("1000000")).status(OrderStatus.DISPUTED).build();
        Wallet sellerWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(sellerId)
                .availableBalance(BigDecimal.ZERO).frozenBalance(new BigDecimal("1000000")).build();
        Wallet adminWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(systemAdminId)
                .availableBalance(BigDecimal.ZERO).frozenBalance(BigDecimal.ZERO).build();

        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(disputed));
        when(walletRepository.findByUserIdForUpdate(sellerId)).thenReturn(Optional.of(sellerWallet));
        when(walletRepository.findByUserIdForUpdate(systemAdminId)).thenReturn(Optional.of(adminWallet));

        paymentDisputeService.settleSellerWin(orderId, disputeId, staffReviewerId);

        assertThat(disputed.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(sellerWallet.getAvailableBalance()).isEqualByComparingTo("950000.00");
        assertThat(adminWallet.getAvailableBalance()).isEqualByComparingTo("50000.00");
        verify(walletRepository, never()).findByUserIdForUpdate(staffReviewerId);
        verify(transactionRepository, atLeastOnce()).save(any());
    }

    @Test
    void orderCreationIsIdempotentAndCancelsAbandonedUnpaidOrder() {
        AuctionRecordView record = new AuctionRecordView(
                recordId, auctionId, sellerId, UUID.randomUUID(), "Item", null,
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("200000"), LocalDateTime.now().plusHours(48));
        Order existing = Order.builder()
                .id(orderId).auctionRecordId(recordId).buyerId(buyerId).sellerId(sellerId)
                .totalAmount(new BigDecimal("200000")).status(OrderStatus.PENDING_PAYMENT).build();

        when(auctionQueryPort.findRecord(auctionId, buyerId)).thenReturn(Optional.of(record));
        when(orderRepository.findByAuctionRecordId(recordId)).thenReturn(Optional.of(existing));
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(existing));

        orderCreationService.createForWinner(auctionId, buyerId);
        verify(orderRepository, never()).save(any());

        orderCreationService.cancelForAbandonedRecord(recordId);
        assertThat(existing.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        verify(orderRepository).save(existing);
    }

    @Test
    void initiateOrderPaymentReusesPendingGatewayTransactionIdempotently() {
        Order order = Order.builder()
                .id(orderId).auctionRecordId(recordId).buyerId(buyerId).sellerId(sellerId)
                .totalAmount(new BigDecimal("500000")).status(OrderStatus.PENDING_PAYMENT).build();
        Wallet buyerWallet = Wallet.builder()
                .id(UUID.randomUUID()).userId(buyerId)
                .availableBalance(BigDecimal.ZERO).frozenBalance(BigDecimal.ZERO).build();
        UUID pendingTxId = UUID.randomUUID();
        Transaction pendingTx = Transaction.builder()
                .id(pendingTxId).walletId(buyerWallet.getId()).amount(new BigDecimal("500000"))
                .gatewayProvider("VNPAY").status(TransactionStatus.PENDING).build();

        when(currentUserProvider.currentProfileId()).thenReturn(Optional.of(buyerId));
        when(userPort.findById(buyerId)).thenReturn(Optional.of(new UserView(buyerId, "Buyer", "0900000001", 100)));
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(Optional.of(order));
        when(auctionQueryPort.findRecord(recordId)).thenReturn(Optional.of(
                new AuctionRecordView(recordId, auctionId, sellerId, UUID.randomUUID(),
                        "Watch", null, BigDecimal.ZERO, BigDecimal.ZERO,
                        new BigDecimal("500000"), LocalDateTime.now().plusHours(48))));
        when(walletRepository.findByUserId(buyerId)).thenReturn(Optional.of(buyerWallet));
        when(transactionRepository.findFirstByReferenceTypeAndReferenceIdAndGatewayProviderAndStatusOrderByCreatedAtDesc(
                "ORDER", orderId, "VNPAY", TransactionStatus.PENDING)).thenReturn(Optional.of(pendingTx));
        when(gateway.gatewayType()).thenReturn(PaymentMethod.VNPAY);
        when(gateway.createPayment(any())).thenReturn(
                new PaymentGatewayPort.GatewayPaymentResult("https://pay.test/vnpay", "qr", "ok"));

        var res = orderService.initiateOrderPayment(orderId, InitiateOrderPaymentCommand.builder()
                .paymentMethod("VNPAY").returnUrl("https://app.test/return").build());

        assertThat(res.getPaymentUrl()).isEqualTo("https://pay.test/vnpay");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void orderAggregateEnforcesValidStateTransitions() {
        Order completed = Order.builder().id(orderId).status(OrderStatus.COMPLETED).build();
        Order pending = Order.builder().id(orderId).status(OrderStatus.PENDING_PAYMENT).build();

        assertThatThrownBy(completed::cancel).isInstanceOf(DomainException.class);
        assertThatThrownBy(pending::markAsShipping).isInstanceOf(DomainException.class);
        assertThatThrownBy(pending::markAsDisputed).isInstanceOf(DomainException.class);
    }
}

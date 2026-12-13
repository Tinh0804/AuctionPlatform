package com.ecommerce.auctionplatform;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionStatus;
import com.ecommerce.auctionplatform.modules.auction.domain.model.Auction;
import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeStatus;
import com.ecommerce.auctionplatform.modules.dispute.domain.exception.DisputeAlreadyResolvedException;
import com.ecommerce.auctionplatform.modules.dispute.domain.model.Dispute;
import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.modules.identity.domain.model.User;
import com.ecommerce.auctionplatform.modules.notification.domain.enums.NotificationDomainErrorCode;
import com.ecommerce.auctionplatform.modules.payment.application.port.in.AuctionPaymentEventUseCase;
import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.modules.payment.infrastructure.adapter.AuctionDepositReservationAdapter;
import com.ecommerce.auctionplatform.modules.product.domain.enums.ProductDomainErrorCode;
import com.ecommerce.auctionplatform.shared.application.exception.ErrorCode;
import com.ecommerce.auctionplatform.shared.application.pagination.PaginatedResult;
import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;
import com.ecommerce.auctionplatform.shared.presentation.advice.GlobalExceptionHandle;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ArchitectureRefactorContractTest {

    private final GlobalExceptionHandle exceptionHandle = new GlobalExceptionHandle();

    @Test
    void invalidDomainStateTransitionsThrowDomainExceptionAndMapToClientErrorProblemDetail() {
        Auction closedAuction = Auction.builder()
                .id(UUID.randomUUID())
                .status(AuctionStatus.CLOSED)
                .build();

        DomainException activateEx = assertThrows(DomainException.class, closedAuction::activate);
        assertEquals(AuctionDomainErrorCode.INVALID_AUCTION_TRANSITION, activateEx.getErrorCode());
        var problemResponse = exceptionHandle.handleDomainException(activateEx);
        assertEquals(400, problemResponse.getStatusCode().value());
        assertEquals("INVALID_AUCTION_TRANSITION", problemResponse.getBody().getProperties().get("code"));

        Dispute resolvedDispute = Dispute.builder()
                .id(UUID.randomUUID())
                .status(DisputeStatus.RESOLVED)
                .build();
        assertThrows(DisputeAlreadyResolvedException.class,
                () -> resolvedDispute.resolve(UUID.randomUUID(), "duplicate"));

        User userWithoutAccount = User.builder().id(UUID.randomUUID()).build();
        DomainException userEx = assertThrows(DomainException.class, userWithoutAccount::toggleAccountStatus);
        assertEquals(IdentityDomainErrorCode.USER_ACCOUNT_MISSING, userEx.getErrorCode());
    }

    @Test
    void depositReservationAdapterBridgesAuctionPortToPaymentUseCase() {
        AuctionPaymentEventUseCase useCase = mock(AuctionPaymentEventUseCase.class);
        AuctionDepositReservationAdapter adapter = new AuctionDepositReservationAdapter(useCase);
        UUID userId = UUID.randomUUID();
        UUID auctionId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("500000");

        adapter.reserveDeposit(userId, auctionId, amount);

        verify(useCase).reserveDeposit(userId, auctionId, amount);
    }

    @Test
    void paginatedResultExposesOneBasedMetaContract() {
        PaginatedResult<String> page = PaginatedResult.of(List.of("a", "b"), 1, 2, 5);

        assertEquals(List.of("a", "b"), page.items());
        assertEquals(1, page.meta().page());
        assertEquals(2, page.meta().limit());
        assertEquals(5, page.meta().total());
        assertEquals(3, page.meta().totalPages());
        assertTrue(page.meta().hasNextPage());
        assertFalse(page.meta().hasPreviousPage());
    }

    @Test
    void allErrorCodesHaveCompleteEnglishAndVietnameseI18nTranslations() throws IOException {
        Properties en = loadProperties("i18n/messages_en.properties");
        Properties vi = loadProperties("i18n/messages_vi.properties");

        List<String> expectedKeys = new ArrayList<>();
        Arrays.stream(ErrorCode.values()).forEach(code -> expectedKeys.add("error." + code.name()));
        for (DomainErrorCode[] values : List.of(
                AuctionDomainErrorCode.values(),
                DisputeDomainErrorCode.values(),
                IdentityDomainErrorCode.values(),
                NotificationDomainErrorCode.values(),
                PaymentDomainErrorCode.values(),
                ProductDomainErrorCode.values()
        )) {
            Arrays.stream(values).forEach(code -> expectedKeys.add("error." + code.name()));
        }

        List<String> missing = new ArrayList<>();
        for (String key : expectedKeys) {
            if (en.getProperty(key, "").isBlank()) {
                missing.add("messages_en.properties missing " + key);
            }
            if (vi.getProperty(key, "").isBlank()) {
                missing.add("messages_vi.properties missing " + key);
            }
        }
        assertTrue(missing.isEmpty(), String.join(System.lineSeparator(), missing));
    }

    private Properties loadProperties(String resourcePath) throws IOException {
        Properties props = new Properties();
        try (var stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath)) {
            assertTrue(stream != null, "Missing classpath resource: " + resourcePath);
            props.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return props;
    }
}

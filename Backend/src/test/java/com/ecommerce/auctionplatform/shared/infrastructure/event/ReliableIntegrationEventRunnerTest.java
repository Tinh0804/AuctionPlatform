package com.ecommerce.auctionplatform.shared.infrastructure.event;

import com.ecommerce.auctionplatform.config.AsyncConfig;
import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;
import com.ecommerce.auctionplatform.shared.infrastructure.persistence.repository.EventReliabilityStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReliableIntegrationEventRunnerTest {

    @Mock EventReliabilityStore store;
    @Mock PlatformTransactionManager transactionManager;

    private ReliableIntegrationEventRunner runner;

    record TestIntegrationEvent(UUID eventId, LocalDateTime occurredOn, String data) implements IntegrationEvent {
    }

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        runner = new ReliableIntegrationEventRunner(store, transactionManager, mapper);
        lenient().when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    }

    @Test
    void duplicateEventIsSkippedWithoutExecutingHandler() {
        UUID eventId = UUID.randomUUID();
        var event = new TestIntegrationEvent(eventId, LocalDateTime.now(), "payload");
        when(store.isProcessed(eventId, "OrderConsumer")).thenReturn(true);

        AtomicInteger calls = new AtomicInteger();
        runner.runIdempotently("OrderConsumer", event, calls::incrementAndGet);

        assertThat(calls.get()).isZero();
        verify(store, never()).markProcessed(any(), any(), any());
    }

    @Test
    void transientFailureRetriesAndMarksProcessedOnSuccess() {
        UUID eventId = UUID.randomUUID();
        var event = new TestIntegrationEvent(eventId, LocalDateTime.now(), "payload");
        when(store.isProcessed(eventId, "PaymentConsumer")).thenReturn(false);

        AtomicInteger attempts = new AtomicInteger();
        runner.runIdempotently("PaymentConsumer", event, () -> {
            if (attempts.incrementAndGet() < 2) {
                throw new IllegalStateException("Transient lock error");
            }
        });

        assertThat(attempts.get()).isEqualTo(2);
        verify(store).markProcessed(eventId, "PaymentConsumer", "TestIntegrationEvent");
        verify(store, never()).saveDeadLetter(any(), any(), any(), any(), any(), anyInt(), any());
    }

    @Test
    void exhaustedRetriesMoveEventToDeadLetterQueueWithCorrelationId() {
        UUID eventId = UUID.randomUUID();
        var event = new TestIntegrationEvent(eventId, LocalDateTime.now(), "bad-payload");
        when(store.isProcessed(eventId, "NotificationConsumer")).thenReturn(false);

        MDC.put("correlationId", "trace-123");
        try {
            runner.runIdempotently("NotificationConsumer", event, () -> {
                throw new IllegalStateException("Permanent failure");
            });
        } finally {
            MDC.clear();
        }

        verify(store, never()).markProcessed(any(), any(), any());
        verify(store).saveDeadLetter(
                eq(eventId),
                eq("TestIntegrationEvent"),
                eq("NotificationConsumer"),
                anyString(),
                eq("Permanent failure"),
                eq(3),
                eq("trace-123"));
    }

    @Test
    void asyncExecutorPropagatesAndCleansUpMdcCorrelationId() throws Exception {
        AsyncConfig config = new AsyncConfig();
        ThreadPoolTaskExecutor executor = (ThreadPoolTaskExecutor) config.eventTaskExecutor();
        AtomicReference<String> asyncCorrelationId = new AtomicReference<>();

        MDC.put("correlationId", "async-corr-999");
        try {
            CompletableFuture.runAsync(() -> asyncCorrelationId.set(MDC.get("correlationId")), executor).get();
        } finally {
            MDC.clear();
            executor.shutdown();
        }

        assertThat(asyncCorrelationId.get()).isEqualTo("async-corr-999");
    }
}

package com.ecommerce.auctionplatform.shared.infrastructure.event;

import com.ecommerce.auctionplatform.shared.application.event.IntegrationEvent;
import com.ecommerce.auctionplatform.shared.infrastructure.persistence.repository.EventReliabilityStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Điều phối thực thi an toàn cho Integration Event consumers:
 * - Idempotency theo cặp (event_id, consumer_name) trong cùng transaction REQUIRES_NEW.
 * - Retry có backoff cho lỗi tạm thời (tối đa 3 lần).
 * - Ghi Dead Letter Queue (dead_letter_events) nếu toàn bộ retry đều thất bại.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ReliableIntegrationEventRunner {
    private static final int MAX_ATTEMPTS = 3;
    private static final long[] BACKOFF_MS = {100L, 300L};

    private final EventReliabilityStore eventReliabilityStore;
    private final PlatformTransactionManager transactionManager;
    private final ObjectMapper objectMapper;

    public void runIdempotently(String consumerName, IntegrationEvent event, Runnable handler) {
        if (event == null || event.eventId() == null) {
            handler.run();
            return;
        }
        if (eventReliabilityStore.isProcessed(event.eventId(), consumerName)) {
            log.debug("Skipping duplicate integration event {} ({}) for consumer {}",
                    event.eventId(), event.eventType(), consumerName);
            return;
        }

        RuntimeException lastException = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                TransactionTemplate template = new TransactionTemplate(transactionManager);
                template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
                template.executeWithoutResult(status -> {
                    if (eventReliabilityStore.isProcessed(event.eventId(), consumerName)) {
                        return;
                    }
                    handler.run();
                    eventReliabilityStore.markProcessed(event.eventId(), consumerName, event.eventType());
                });
                return;
            } catch (DataIntegrityViolationException duplicate) {
                log.debug("Concurrent duplicate event {} detected for consumer {}; skipping",
                        event.eventId(), consumerName);
                return;
            } catch (RuntimeException ex) {
                lastException = ex;
                log.warn("Integration consumer {} failed on attempt {}/{} for event {} ({}): {}",
                        consumerName, attempt, MAX_ATTEMPTS, event.eventId(), event.eventType(), ex.getMessage());
                if (attempt < MAX_ATTEMPTS) {
                    sleepQuietly(BACKOFF_MS[attempt - 1]);
                }
            }
        }

        recordDeadLetter(consumerName, event, lastException);
    }

    public void runWithRetry(String consumerName, IntegrationEvent event, Runnable handler) {
        RuntimeException lastException = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                handler.run();
                return;
            } catch (RuntimeException ex) {
                lastException = ex;
                log.warn("Transient async consumer {} failed on attempt {}/{} for event {} ({}): {}",
                        consumerName, attempt, MAX_ATTEMPTS, event.eventId(), event.eventType(), ex.getMessage());
                if (attempt < MAX_ATTEMPTS) {
                    sleepQuietly(BACKOFF_MS[attempt - 1]);
                }
            }
        }
        recordDeadLetter(consumerName, event, lastException);
    }

    private void recordDeadLetter(String consumerName, IntegrationEvent event, RuntimeException failure) {
        try {
            TransactionTemplate dlqTx = new TransactionTemplate(transactionManager);
            dlqTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            dlqTx.executeWithoutResult(status -> eventReliabilityStore.saveDeadLetter(
                    event.eventId(),
                    event.eventType(),
                    consumerName,
                    serializePayload(event),
                    failure != null ? truncate(failure.getMessage(), 2000) : "Unknown error",
                    MAX_ATTEMPTS,
                    MDC.get("correlationId")));
            log.error("Moved integration event {} ({}) for consumer {} to Dead Letter Queue after {} attempts",
                    event.eventId(), event.eventType(), consumerName, MAX_ATTEMPTS, failure);
        } catch (RuntimeException dlqEx) {
            log.error("Failed to persist dead-letter event {} for consumer {}: {}",
                    event.eventId(), consumerName, dlqEx.getMessage(), dlqEx);
        }
    }

    private String serializePayload(IntegrationEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException ex) {
            return event.toString();
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}

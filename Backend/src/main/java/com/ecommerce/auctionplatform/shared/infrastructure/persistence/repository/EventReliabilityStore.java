package com.ecommerce.auctionplatform.shared.infrastructure.persistence.repository;

import com.ecommerce.auctionplatform.shared.infrastructure.persistence.entity.DeadLetterEventEntity;
import com.ecommerce.auctionplatform.shared.infrastructure.persistence.entity.ProcessedEventEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EventReliabilityStore {
    private final ProcessedEventJpaRepository processedEventRepository;
    private final DeadLetterEventJpaRepository deadLetterEventRepository;

    public boolean isProcessed(UUID eventId, String consumerName) {
        return processedEventRepository.existsByEventIdAndConsumerName(eventId, consumerName);
    }

    public void markProcessed(UUID eventId, String consumerName, String eventType) {
        processedEventRepository.saveAndFlush(ProcessedEventEntity.builder()
                .eventId(eventId)
                .consumerName(consumerName)
                .eventType(eventType)
                .build());
    }

    public void saveDeadLetter(
            UUID eventId,
            String eventType,
            String consumerName,
            String payload,
            String errorMessage,
            int retryCount,
            String correlationId
    ) {
        deadLetterEventRepository.save(DeadLetterEventEntity.builder()
                .eventId(eventId)
                .eventType(eventType)
                .consumerName(consumerName)
                .payload(payload)
                .errorMessage(errorMessage)
                .retryCount(retryCount)
                .status("DEAD")
                .correlationId(correlationId)
                .build());
    }
}

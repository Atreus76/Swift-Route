package com.example.swiftroute.shared.infrastructure.persistence;

import com.example.swiftroute.shared.domain.OutboxEvent;
import com.example.swiftroute.shared.domain.OutboxStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;
@Component
public class OutboxEventFactory {
    private ObjectMapper objectMapper;

    public OutboxEventFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public OutboxEvent createOutboxEvent(
            String aggregateType,
            UUID aggregateId,
            Object event,
            Instant occurredAt) {
        String payload = objectMapper.writeValueAsString(event);

        return OutboxEvent.createOutboxEvent(
                UUID.randomUUID(),
                aggregateType,
                aggregateId,
                event.getClass().getName(),
                payload,
                OutboxStatus.PENDING,
                occurredAt,
                null,
                null
        );


    }
}

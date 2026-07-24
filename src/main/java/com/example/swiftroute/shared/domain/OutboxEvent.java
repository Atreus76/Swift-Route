package com.example.swiftroute.shared.domain;

import java.time.Instant;
import java.util.UUID;

public class OutboxEvent {
    private UUID id;
    private String aggregateType;
    private UUID aggregateId;
    private String eventType;
    private String payload;
    private OutboxStatus status;
    private Instant createdAt;
    private Instant processedAt;

    protected OutboxEvent(){

    }

    private OutboxEvent(UUID id, String aggregateType, UUID aggregateId,
                        String eventType, String payload, OutboxStatus status,
                        Instant createdAt, Instant processedAt){
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    public static OutboxEvent createOutboxEvent(UUID id, String aggregateType, UUID aggregateId,
                        String eventType, String payload, OutboxStatus status,
                        Instant createdAt, Instant processedAt){
        OutboxEvent event = new OutboxEvent();
        event.id = id;
        event.aggregateType = aggregateType;
        event.aggregateId = aggregateId;
        event.payload = payload;
        event.status = status;
        event.createdAt = createdAt;
        event.processedAt = processedAt;
        return event;
    }

    public static OutboxEvent reconstitute(UUID id, String aggregateType, UUID aggregateId,
                        String eventType, String payload, OutboxStatus status,
                        Instant createdAt, Instant processedAt){
        OutboxEvent event = new OutboxEvent();
        event.id = id;
        event.aggregateType = aggregateType;
        event.aggregateId = aggregateId;
        event.payload = payload;
        event.status = status;
        event.createdAt = createdAt;
        event.processedAt = processedAt;
        return event;
    }

    public UUID getId() {
        return id;
    }
    public String getAggregateType() {
        return aggregateType;
    }
    public UUID getAggregateId() {
        return aggregateId;
    }
    public String getEventType() {
        return eventType;
    }
    public String getPayload() {
        return payload;
    }
    public OutboxStatus getStatus() {
        return status;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
    public Instant getProcessedAt() {
        return processedAt;
    }
    
}

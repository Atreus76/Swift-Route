package com.example.swiftroute.shared.domain;

import java.time.Instant;
import java.util.UUID;

import com.example.swiftroute.order.domain.model.OrderStatus;
import com.example.swiftroute.shared.infrastructure.persistence.OutboxMapper;

public class OutboxEvent {
    private UUID id;
    private String aggregateType;
    private UUID aggregateId;
    private String eventType;
    private String payload;
    private OutboxStatus status;
    private Instant createdAt;
    private Instant processingAt;
    private Instant processedAt;

    protected OutboxEvent(){

    }

    private OutboxEvent(UUID id, String aggregateType, UUID aggregateId,
                        String eventType, String payload, OutboxStatus status,
                        Instant createdAt, Instant processingAt, Instant processedAt){
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
        this.processingAt = processingAt;
        this.processedAt = processedAt;
    }

    public static OutboxEvent createOutboxEvent(UUID id, String aggregateType, UUID aggregateId,
                        String eventType, String payload, OutboxStatus status,
                        Instant createdAt, Instant processingAt, Instant processedAt) {
        OutboxEvent event = new OutboxEvent();
        event.id = id;
        event.aggregateType = aggregateType;
        event.aggregateId = aggregateId;
        event.eventType = eventType;
        event.payload = payload;
        event.status = status;
        event.createdAt = createdAt;
        event.processingAt = processingAt;
        event.processedAt = processedAt;
        return event;
    }

    public static OutboxEvent reconstitute(UUID id, String aggregateType, UUID aggregateId,
                        String eventType, String payload, OutboxStatus status,
                        Instant createdAt, Instant processingAt, Instant processedAt){
        OutboxEvent event = new OutboxEvent();
        event.id = id;
        event.aggregateType = aggregateType;
        event.aggregateId = aggregateId;
        event.eventType = eventType;
        event.payload = payload;
        event.status = status;
        event.createdAt = createdAt;
        event.processingAt = processingAt;
        event.processedAt = processedAt;
        return event;
    }

    public void markProcessing(){
        if(!status.canTransitionTo(OutboxStatus.PROCESSING)) {
            throw new IllegalStateException("Cannot transition from " + status + " to PROCESSING");
        }
        this.status = OutboxStatus.PROCESSING;
        this.processingAt = Instant.now();
    }

    public void markProcessed(){
        if(!status.canTransitionTo(OutboxStatus.PROCESSED)) {
            throw new IllegalStateException("Cannot transition from " + status + " to PROCESSED");
        }
        this.status = OutboxStatus.PROCESSED;
        this.processedAt = Instant.now();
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
    public Instant getProcessingAt() {
        return processingAt;
    }
    public Instant getProcessedAt() {
        return processedAt;
    }
    
}

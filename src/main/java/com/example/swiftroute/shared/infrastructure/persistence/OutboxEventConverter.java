package com.example.swiftroute.shared.infrastructure.persistence;

import com.example.swiftroute.shared.domain.OutboxEvent;
import com.example.swiftroute.shared.domain.OutboxStatus;
import org.springframework.stereotype.Component;

@Component
public class OutboxEventConverter {
    public OutboxEvent toDomain(OutboxEventPersistence persistence){
        if(persistence == null){
            return null;
        }

        return OutboxEvent.reconstitute(
            persistence.getId(),
            persistence.getAggregateType(), 
            persistence.getAggregateId(), 
            persistence.getEventType(), 
            persistence.getPayload(), 
            OutboxStatus.valueOf(persistence.getStatus()),
            persistence.getCreatedAt(),
            persistence.getProcessingAt(),
            persistence.getProcessedAt());
    }

    public OutboxEventPersistence toPersistence(OutboxEvent event){
        if(event == null){
            return null;
        }

        OutboxEventPersistence persistence = new OutboxEventPersistence();
        persistence.setId(event.getId());
        persistence.setAggregateType(event.getAggregateType());
        persistence.setAggregateId(event.getAggregateId());
        persistence.setEventType(event.getEventType());
        persistence.setPayload(event.getPayload());
        persistence.setStatus(event.getStatus().name());
        persistence.setCreatedAt(event.getCreatedAt());
        persistence.setProcessingAt(event.getProcessingAt());
        persistence.setProcessedAt(event.getProcessedAt());

        return persistence;
    }


}

package com.example.swiftroute.shared.infrastructure.persistence;

import java.util.List;

import com.example.swiftroute.dispatch.domain.model.RouteDispatchedEvent;
import com.example.swiftroute.dispatch.domain.model.RouteStopCompletedEvent;
import com.example.swiftroute.order.domain.model.OrderCancelledEvent;
import com.example.swiftroute.order.domain.model.OrderConfirmedEvent;
import com.example.swiftroute.order.domain.model.OrderDispatchedEvent;
import com.example.swiftroute.order.domain.model.OrderPlacedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.domain.OutboxEvent;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
public class OutboxPoller {

    private ApplicationEventPublisher eventPublisher;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    public OutboxPoller( ApplicationEventPublisher eventPublisher,
            OutboxRepository outboxRepository, ObjectMapper objectMapper){
        this.eventPublisher = eventPublisher;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 5000)
    public void poll(){
        outboxRepository.resetStuck();
        int batchSize = 1;
        List<OutboxEvent> events = outboxRepository.findPending(batchSize);
        log.info("Found {} pending events", events.size());
        for (OutboxEvent event: events){
            try {
                log.info(
                        "Processing outbox event id={}, type={}, status={}",
                        event.getId(),
                        event.getEventType(),
                        event.getStatus()
                );
                outboxRepository.markProcessing(event.getId());
                Class<?> eventClass = Class.forName(event.getEventType());
                log.info("Event class name: {}", OrderConfirmedEvent.class.getName());
                Object domainEvent =
                        objectMapper.readValue(
                                event.getPayload(),
                                eventClass
                        );

                eventPublisher.publishEvent(domainEvent);

                outboxRepository.markProcessed(event.getId());

            } catch (Exception e) {
                log.error(
                        "Failed to process event id={}",
                        event.getId(),
                        e
                );
            }
        }
    }


    private Object deserializeEvent(OutboxEvent event) {
        return switch (event.getEventType()) {
            case "OrderPlacedEvent" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            OrderPlacedEvent.class
                    );

            case "OrderConfirmedEvent" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            OrderConfirmedEvent.class
                    );

            case "OrderCanceledEvent" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            OrderCancelledEvent.class
                    );

            case "OrderDispatchedEvent" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            OrderDispatchedEvent.class
                    );

            case "RouteDispatchedEvent" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            RouteDispatchedEvent.class
                    );

            case "RouteStopCompletedEvent" ->
                    objectMapper.readValue(
                            event.getPayload(),
                            RouteStopCompletedEvent.class
                    );

            default ->
                    throw new IllegalArgumentException(
                            "Unknown event type: " + event.getEventType()
                    );
        };
    }

}

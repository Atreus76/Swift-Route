package com.example.swiftroute.shared.infrastructure.persistence;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.domain.OutboxEvent;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class OutboxPoller {
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    private final OutboxRepository outboxRepository;

    public OutboxPoller(OutboxRepository outboxRepository){
        this.outboxRepository = outboxRepository;
    }

    @Scheduled(fixedDelay = 5000)
    public void poll(){
        outboxRepository.resetStuck();
        int batchSize = 4;
        List<OutboxEvent> events = outboxRepository.findPending(batchSize);

        for (OutboxEvent event: events){
            try{
                outboxRepository.markProcessing(event.getId());

                eventPublisher.publishEvent(event.getEventType());

                outboxRepository.markProcessed(event.getId());
            }catch(Exception e){
                log.error("Failed to process event id={}", event.getId(), e);
            }
        }
    }


}

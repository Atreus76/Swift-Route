package com.example.swiftroute.shared.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.domain.OutboxEvent;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class OutboxRepositoryAdapter implements OutboxRepository{
    @Value("${outbox.stuck-threshold-minutes:10}")
    private int stuckThresholdMinutes;
    private final OutboxMapper outboxMapper;
    private final OutboxEventConverter outboxEventConverter;

    public OutboxRepositoryAdapter(OutboxMapper outboxMapper, OutboxEventConverter outboxEventConverter){
        this.outboxMapper = outboxMapper;
        this.outboxEventConverter = outboxEventConverter;
    }

    @Override
    @Transactional
    public void save(OutboxEvent event) {
        OutboxEventPersistence persistence = outboxEventConverter.toPersistence(event);
        if(outboxMapper.existById(event.getId())){
            outboxMapper.update(persistence);
        }else {
            outboxMapper.insert(persistence);
        }
    }

    @Override
    public Optional<OutboxEvent> findById(UUID id) {
        return outboxMapper.findById(id)
            .map(outboxEventConverter::toDomain);
    }

    @Override
    @Transactional
    public void resetStuck() {
        outboxMapper.resetStuckEvent(stuckThresholdMinutes);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> findPending(int batchSize) {
        return outboxMapper.findPending(batchSize)
                .stream()
                .map(outboxEventConverter::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void markProcessing(UUID id) {

        outboxMapper.markProcessing(id);
    }

    @Override
    @Transactional
    public void markProcessed(UUID id) {

        outboxMapper.markProcessed(id);
    }
}

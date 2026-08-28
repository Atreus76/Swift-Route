package com.example.swiftroute.shared.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.example.swiftroute.shared.application.port.OutboxRepository;
import com.example.swiftroute.shared.domain.OutboxEvent;

@Repository
public class OutboxRepositoryAdapter implements OutboxRepository{
    private final OutboxMapper outboxMapper;
    private final OutboxEventConverter outboxEventConverter;

    public OutboxRepositoryAdapter(OutboxMapper outboxMapper, OutboxEventConverter outboxEventConverter){
        this.outboxMapper = outboxMapper;
        this.outboxEventConverter = outboxEventConverter;
    }

    @Override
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
    public void resetStuck() {
        outboxMapper.resetStuckEvent();
        throw new UnsupportedOperationException("Unimplemented method 'resetStuck'");
    }

    @Override
    public List<OutboxEvent> findPending(int batchSize) {
        return outboxMapper.findPending(batchSize)
                .stream()
                .map(outboxEventConverter::toDomain)
                .toList();
//        throw new UnsupportedOperationException("Unimplemented method 'findPending'");
    }

    @Override
    public void markProcessing(UUID id) {
        outboxMapper.markProcessing(id);
    }

    @Override
    public void markProcessed(UUID id) {
        outboxMapper.markProcessed(id);
    }
}

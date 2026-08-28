package com.example.swiftroute.shared.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.swiftroute.shared.domain.OutboxEvent;

public interface OutboxRepository {
    void save(OutboxEvent event);
    Optional<OutboxEvent> findById(UUID id);
    void resetStuck();
    List<OutboxEvent> findPending(int batchSize);
    void markProcessing(UUID id);
    void markProcessed(UUID id);
}

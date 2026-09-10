package com.example.swiftroute.shared.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OutboxMapper {
    void insert(OutboxEventPersistence event);
    int update(OutboxEventPersistence event);
    Optional<OutboxEventPersistence> findById(@Param("id") UUID id);
    boolean existById(@Param("id") UUID id);
    void resetStuckEvent(int stuckThresholdMinutes);
    List<OutboxEventPersistence> findPending(@Param("batchSize") int batchSize);
    int markProcessing(@Param("id") UUID id);
    int markProcessed(@Param("id") UUID id);
}

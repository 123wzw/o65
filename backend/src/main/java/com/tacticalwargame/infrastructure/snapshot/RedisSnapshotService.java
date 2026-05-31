package com.tacticalwargame.infrastructure.snapshot;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class RedisSnapshotService {

    private final RedisSnapshotRepository snapshotRepository;
    private final ObjectMapper objectMapper;

    @Autowired
    public RedisSnapshotService(RedisSnapshotRepository snapshotRepository, ObjectMapper objectMapper) {
        this.snapshotRepository = snapshotRepository;
        this.objectMapper = objectMapper;
    }

    public <T> void saveSnapshot(UUID aggregateId, T aggregate, Long version) {
        try {
            String payload = objectMapper.writeValueAsString(aggregate);
            String id = aggregateId.toString() + ":" + version;

            SnapshotEntity entity = SnapshotEntity.builder()
                    .id(id)
                    .aggregateId(aggregateId)
                    .version(version)
                    .aggregateType(aggregate.getClass().getSimpleName())
                    .payload(payload)
                    .createdAt(LocalDateTime.now())
                    .ttl(7L)
                    .build();

            snapshotRepository.save(entity);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize snapshot", e);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T loadSnapshot(UUID aggregateId, Class<T> aggregateType) {
        SnapshotEntity entity = snapshotRepository.findTopByAggregateIdOrderByVersionDesc(aggregateId);
        if (entity == null) {
            return null;
        }

        try {
            return objectMapper.readValue(entity.getPayload(), aggregateType);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize snapshot", e);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> Optional<T> loadSnapshotAtVersion(UUID aggregateId, Long version, Class<T> aggregateType) {
        String id = aggregateId.toString() + ":" + version;
        Optional<SnapshotEntity> entityOpt = snapshotRepository.findById(id);

        if (entityOpt.isEmpty()) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(entityOpt.get().getPayload(), aggregateType));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize snapshot", e);
        }
    }

    public Long getLatestSnapshotVersion(UUID aggregateId) {
        SnapshotEntity entity = snapshotRepository.findTopByAggregateIdOrderByVersionDesc(aggregateId);
        return entity != null ? entity.getVersion() : 0L;
    }

    public boolean hasSnapshot(UUID aggregateId) {
        return snapshotRepository.findTopByAggregateIdOrderByVersionDesc(aggregateId) != null;
    }

    public void deleteSnapshot(UUID aggregateId) {
        snapshotRepository.deleteByAggregateId(aggregateId);
    }

    public void deleteSnapshotAtVersion(UUID aggregateId, Long version) {
        String id = aggregateId.toString() + ":" + version;
        snapshotRepository.deleteById(id);
    }
}

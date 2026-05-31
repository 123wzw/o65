package com.tacticalwargame.infrastructure.snapshot;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RedisSnapshotRepository extends CrudRepository<SnapshotEntity, String> {

    List<SnapshotEntity> findByAggregateIdOrderByVersionDesc(UUID aggregateId);

    SnapshotEntity findTopByAggregateIdOrderByVersionDesc(UUID aggregateId);

    void deleteByAggregateId(UUID aggregateId);
}

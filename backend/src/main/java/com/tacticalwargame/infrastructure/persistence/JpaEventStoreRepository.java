package com.tacticalwargame.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JpaEventStoreRepository extends JpaRepository<EventEntity, UUID> {

    List<EventEntity> findByAggregateIdOrderByVersionAsc(UUID aggregateId);

    @Query("SELECT e FROM EventEntity e WHERE e.aggregateId = :aggregateId AND e.version > :fromVersion ORDER BY e.version ASC")
    List<EventEntity> findByAggregateIdAndVersionGreaterThanOrderByVersionAsc(
            @Param("aggregateId") UUID aggregateId,
            @Param("fromVersion") Long fromVersion);

    List<EventEntity> findByGameIdOrderBySequenceNumberAsc(UUID gameId);

    @Query("SELECT e FROM EventEntity e WHERE e.gameId = :gameId AND e.sequenceNumber > :fromSequence ORDER BY e.sequenceNumber ASC")
    List<EventEntity> findByGameIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
            @Param("gameId") UUID gameId,
            @Param("fromSequence") Long fromSequence);

    @Query("SELECT COALESCE(MAX(e.version), 0) FROM EventEntity e WHERE e.aggregateId = :aggregateId")
    Long findMaxVersionByAggregateId(@Param("aggregateId") UUID aggregateId);

    @Query("SELECT COALESCE(MAX(e.sequenceNumber), 0) FROM EventEntity e WHERE e.gameId = :gameId")
    Long findMaxSequenceNumberByGameId(@Param("gameId") UUID gameId);

    boolean existsByAggregateId(UUID aggregateId);

    @Query("SELECT COUNT(e) > 0 FROM EventEntity e WHERE e.aggregateId = :aggregateId")
    boolean hasEventsForAggregate(@Param("aggregateId") UUID aggregateId);
}

package com.tacticalwargame.domain.event;

import java.util.List;
import java.util.UUID;

public interface EventStore {

    void saveEvents(UUID aggregateId, List<DomainEvent> events, Long expectedVersion);

    List<DomainEvent> getEventsForAggregate(UUID aggregateId);

    List<DomainEvent> getEventsForAggregate(UUID aggregateId, Long fromVersion);

    List<DomainEvent> getEventsForGame(UUID gameId);

    List<DomainEvent> getEventsForGame(UUID gameId, Long fromSequence);

    Long getNextSequenceNumber(UUID aggregateId);

    boolean exists(UUID aggregateId);
}

package com.tacticalwargame.domain.repository;

import com.tacticalwargame.domain.aggregate.AbstractAggregateRoot;
import com.tacticalwargame.domain.event.DomainEvent;
import com.tacticalwargame.domain.event.EventStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Component
public class EventSourcingRepository<T extends AbstractAggregateRoot> {

    private final EventStore eventStore;

    @Autowired
    public EventSourcingRepository(EventStore eventStore) {
        this.eventStore = eventStore;
    }

    public void save(T aggregate) {
        List<DomainEvent> events = aggregate.getUncommittedEvents();
        if (events.isEmpty()) {
            return;
        }

        Long expectedVersion = aggregate.getVersion() - events.size();
        eventStore.saveEvents(aggregate.getId(), events, expectedVersion);
        aggregate.markEventsAsCommitted();
    }

    public T findById(UUID id, Supplier<T> aggregateFactory) {
        T aggregate = aggregateFactory.get();
        aggregate.setId(id);

        List<DomainEvent> events = eventStore.getEventsForAggregate(id);
        if (events.isEmpty()) {
            return null;
        }

        aggregate.loadFromHistory(events);
        aggregate.setVersion((long) events.size());
        return aggregate;
    }

    public boolean exists(UUID id) {
        return eventStore.exists(id);
    }
}

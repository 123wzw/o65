package com.tacticalwargame.domain.aggregate;

import com.tacticalwargame.domain.event.DomainEvent;
import lombok.Getter;
import lombok.Setter;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public abstract class AbstractAggregateRoot {

    protected UUID id;
    protected Long version = 0L;
    protected final List<DomainEvent> uncommittedEvents = new ArrayList<>();

    public void apply(DomainEvent event) {
        apply(event, true);
    }

    private void apply(DomainEvent event, boolean isNew) {
        try {
            Method method = getClass().getDeclaredMethod("handle", event.getClass());
            method.setAccessible(true);
            method.invoke(this, event);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException("No handler found for event: " + event.getClass().getSimpleName(), e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to apply event: " + event.getClass().getSimpleName(), e);
        }

        if (isNew) {
            uncommittedEvents.add(event);
        }
    }

    public void loadFromHistory(List<DomainEvent> events) {
        events.forEach(event -> apply(event, false));
    }

    public List<DomainEvent> getUncommittedEvents() {
        return new ArrayList<>(uncommittedEvents);
    }

    public void markEventsAsCommitted() {
        uncommittedEvents.clear();
    }

    protected void incrementVersion() {
        this.version++;
    }
}

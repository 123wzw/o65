package com.tacticalwargame.domain.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public abstract class DomainEvent {

    private UUID eventId;
    private UUID aggregateId;
    private Long version;
    private LocalDateTime occurredAt;
    private String eventType;
    private UUID gameId;
    private Long sequenceNumber;

    public DomainEvent(UUID aggregateId, Long version, UUID gameId) {
        this.eventId = UUID.randomUUID();
        this.aggregateId = aggregateId;
        this.version = version;
        this.occurredAt = LocalDateTime.now();
        this.eventType = this.getClass().getSimpleName();
        this.gameId = gameId;
    }
}

package com.tacticalwargame.domain.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class GameStartedEvent extends DomainEvent {

    public GameStartedEvent(UUID aggregateId, Long version, UUID gameId) {
        super(aggregateId, version, gameId);
    }
}

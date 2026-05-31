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
public class TurnStartedEvent extends DomainEvent {

    private int turnNumber;
    private UUID currentPlayerId;

    public TurnStartedEvent(UUID aggregateId, Long version, UUID gameId,
                            int turnNumber, UUID currentPlayerId) {
        super(aggregateId, version, gameId);
        this.turnNumber = turnNumber;
        this.currentPlayerId = currentPlayerId;
    }
}

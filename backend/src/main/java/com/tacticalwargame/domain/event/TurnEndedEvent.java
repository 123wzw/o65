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
public class TurnEndedEvent extends DomainEvent {

    private int turnNumber;
    private UUID playerId;

    public TurnEndedEvent(UUID aggregateId, Long version, UUID gameId,
                          int turnNumber, UUID playerId) {
        super(aggregateId, version, gameId);
        this.turnNumber = turnNumber;
        this.playerId = playerId;
    }
}

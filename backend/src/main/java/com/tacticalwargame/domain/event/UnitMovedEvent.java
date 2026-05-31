package com.tacticalwargame.domain.event;

import com.tacticalwargame.domain.model.Position;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class UnitMovedEvent extends DomainEvent {

    private Position oldPosition;
    private Position newPosition;

    public UnitMovedEvent(UUID aggregateId, Long version, UUID gameId,
                          Position oldPosition, Position newPosition) {
        super(aggregateId, version, gameId);
        this.oldPosition = oldPosition;
        this.newPosition = newPosition;
    }
}

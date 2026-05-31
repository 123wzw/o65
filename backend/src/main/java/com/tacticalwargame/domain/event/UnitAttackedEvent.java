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
public class UnitAttackedEvent extends DomainEvent {

    private UUID targetUnitId;
    private int damage;

    public UnitAttackedEvent(UUID aggregateId, Long version, UUID gameId,
                             UUID targetUnitId, int damage) {
        super(aggregateId, version, gameId);
        this.targetUnitId = targetUnitId;
        this.damage = damage;
    }
}

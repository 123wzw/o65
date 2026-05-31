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
public class UnitDestroyedEvent extends DomainEvent {

    private int finalDamage;

    public UnitDestroyedEvent(UUID aggregateId, Long version, UUID gameId,
                              int finalDamage) {
        super(aggregateId, version, gameId);
        this.finalDamage = finalDamage;
    }
}

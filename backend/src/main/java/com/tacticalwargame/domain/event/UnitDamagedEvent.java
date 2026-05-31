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
public class UnitDamagedEvent extends DomainEvent {

    private int damageDealt;
    private int newHealth;

    public UnitDamagedEvent(UUID aggregateId, Long version, UUID gameId,
                            int damageDealt, int newHealth) {
        super(aggregateId, version, gameId);
        this.damageDealt = damageDealt;
        this.newHealth = newHealth;
    }
}

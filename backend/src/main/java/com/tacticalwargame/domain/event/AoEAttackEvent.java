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
public class AoEAttackEvent extends DomainEvent {

    private Position centerPosition;
    private int radius;
    private int baseDamage;
    private boolean ignoreCover;

    public AoEAttackEvent(UUID aggregateId, Long version, UUID gameId,
                          Position centerPosition, int radius, int baseDamage, boolean ignoreCover) {
        super(aggregateId, version, gameId);
        this.centerPosition = centerPosition;
        this.radius = radius;
        this.baseDamage = baseDamage;
        this.ignoreCover = ignoreCover;
    }
}

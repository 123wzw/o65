package com.tacticalwargame.domain.event;

import com.tacticalwargame.domain.model.Position;
import com.tacticalwargame.domain.model.Unit;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class UnitCreatedEvent extends DomainEvent {

    private String name;
    private Unit.UnitType type;
    private Position position;
    private int health;
    private int maxHealth;
    private int attack;
    private int defense;
    private int moveRange;
    private int attackRange;
    private UUID ownerId;

    public UnitCreatedEvent(UUID aggregateId, Long version, UUID gameId,
                            String name, Unit.UnitType type, Position position,
                            int health, int maxHealth, int attack, int defense,
                            int moveRange, int attackRange, UUID ownerId) {
        super(aggregateId, version, gameId);
        this.name = name;
        this.type = type;
        this.position = position;
        this.health = health;
        this.maxHealth = maxHealth;
        this.attack = attack;
        this.defense = defense;
        this.moveRange = moveRange;
        this.attackRange = attackRange;
        this.ownerId = ownerId;
    }
}

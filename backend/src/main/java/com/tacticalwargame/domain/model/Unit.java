package com.tacticalwargame.domain.model;

import com.tacticalwargame.domain.aggregate.AbstractAggregateRoot;
import com.tacticalwargame.domain.annotation.Aggregate;
import com.tacticalwargame.domain.annotation.EventHandler;
import com.tacticalwargame.domain.event.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Aggregate("unit")
public class Unit extends AbstractAggregateRoot {

    private String name;
    private UnitType type;
    private Position position;
    private int health;
    private int maxHealth;
    private int attack;
    private int defense;
    private int moveRange;
    private int attackRange;
    private UUID ownerId;
    private UnitStatus status;
    private UUID gameId;
    private boolean hasMoved;
    private boolean hasAttacked;

    public enum UnitType {
        INFANTRY,
        TANK,
        ARTILLERY,
        RECON,
        AIR_SUPPORT
    }

    public enum UnitStatus {
        ACTIVE,
        DESTROYED,
        DISABLED,
        FORTIFIED
    }

    public void move(Position newPosition, UUID gameId) {
        if (status == UnitStatus.DESTROYED || status == UnitStatus.DISABLED) {
            throw new IllegalStateException("Unit cannot move in current status: " + status);
        }
        if (hasMoved) {
            throw new IllegalStateException("Unit has already moved this turn");
        }

        UnitMovedEvent event = new UnitMovedEvent(
                this.id,
                this.version + 1,
                gameId,
                this.position,
                newPosition
        );
        apply(event);
    }

    public void attack(UUID targetUnitId, int damage, UUID gameId) {
        if (status == UnitStatus.DESTROYED || status == UnitStatus.DISABLED) {
            throw new IllegalStateException("Unit cannot attack in current status: " + status);
        }
        if (hasAttacked) {
            throw new IllegalStateException("Unit has already attacked this turn");
        }

        UnitAttackedEvent event = new UnitAttackedEvent(
                this.id,
                this.version + 1,
                gameId,
                targetUnitId,
                damage
        );
        apply(event);
    }

    public void aoeAttack(Position centerPosition, UUID gameId) {
        if (status == UnitStatus.DESTROYED || status == UnitStatus.DISABLED) {
            throw new IllegalStateException("Unit cannot attack in current status: " + status);
        }
        if (hasAttacked) {
            throw new IllegalStateException("Unit has already attacked this turn");
        }

        AoEAttackEvent event = new AoEAttackEvent(
                this.id,
                this.version + 1,
                gameId,
                centerPosition,
                0,
                0,
                false
        );
        apply(event);
    }

    public void takeDamage(int damage, UUID gameId) {
        if (status == UnitStatus.DESTROYED) {
            return;
        }

        int newHealth = this.health - damage;
        if (newHealth <= 0) {
            UnitDestroyedEvent event = new UnitDestroyedEvent(
                    this.id,
                    this.version + 1,
                    gameId,
                    damage
            );
            apply(event);
        } else {
            UnitDamagedEvent event = new UnitDamagedEvent(
                    this.id,
                    this.version + 1,
                    gameId,
                    damage,
                    newHealth
            );
            apply(event);
        }
    }

    public void resetTurnActions() {
        this.hasMoved = false;
        this.hasAttacked = false;
    }

    @EventHandler
    private void handle(UnitCreatedEvent event) {
        this.id = event.getAggregateId();
        this.name = event.getName();
        this.type = event.getType();
        this.position = event.getPosition();
        this.health = event.getHealth();
        this.maxHealth = event.getMaxHealth();
        this.attack = event.getAttack();
        this.defense = event.getDefense();
        this.moveRange = event.getMoveRange();
        this.attackRange = event.getAttackRange();
        this.ownerId = event.getOwnerId();
        this.status = UnitStatus.ACTIVE;
        this.gameId = event.getGameId();
        this.hasMoved = false;
        this.hasAttacked = false;
        incrementVersion();
    }

    @EventHandler
    private void handle(UnitMovedEvent event) {
        this.position = event.getNewPosition();
        this.hasMoved = true;
        incrementVersion();
    }

    @EventHandler
    private void handle(UnitAttackedEvent event) {
        this.hasAttacked = true;
        incrementVersion();
    }

    @EventHandler
    private void handle(AoEAttackEvent event) {
        this.hasAttacked = true;
        incrementVersion();
    }

    @EventHandler
    private void handle(UnitDamagedEvent event) {
        this.health = event.getNewHealth();
        incrementVersion();
    }

    @EventHandler
    private void handle(UnitDestroyedEvent event) {
        this.health = 0;
        this.status = UnitStatus.DESTROYED;
        incrementVersion();
    }
}

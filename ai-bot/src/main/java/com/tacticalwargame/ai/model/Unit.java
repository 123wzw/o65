package com.tacticalwargame.ai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Unit {
    private String id;
    private String type;
    private String playerId;
    private Position position;
    private int currentHealth;
    private int maxHealth;
    private int attackPower;
    private int defense;
    private int moveRange;
    private int attackRange;
    private boolean hasMoved;
    private boolean hasAttacked;

    public boolean isAlive() {
        return currentHealth > 0;
    }

    public double getHealthRatio() {
        return maxHealth > 0 ? (double) currentHealth / maxHealth : 0.0;
    }

    public boolean canMove() {
        return isAlive() && !hasMoved && moveRange > 0;
    }

    public boolean canAttack() {
        return isAlive() && !hasAttacked && attackPower > 0;
    }
}

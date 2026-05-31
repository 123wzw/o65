package com.tacticalwargame.ai.model;

import lombok.Getter;

@Getter
public enum TerrainType {
    PLAIN(1.0, 0, 0),
    FOREST(1.5, 1, 20),
    MOUNTAIN(2.0, 2, 30),
    WATER(Double.MAX_VALUE, 0, 0),
    ROAD(0.5, 0, 0),
    BUILDING(1.2, 3, 40);

    private final double moveCost;
    private final int defenseBonus;
    private final int coverBonus;

    TerrainType(double moveCost, int defenseBonus, int coverBonus) {
        this.moveCost = moveCost;
        this.defenseBonus = defenseBonus;
        this.coverBonus = coverBonus;
    }

    public boolean isPassable() {
        return moveCost < Double.MAX_VALUE;
    }
}

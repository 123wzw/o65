package com.tacticalwargame.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Terrain {

    private UUID id;
    private TerrainType type;
    private Position position;
    private double movementCost;
    private int defenseBonus;
    private int coverBonus;
    private boolean blocksMovement;
    private boolean blocksVision;

    public enum TerrainType {
        PLAIN,
        FOREST,
        MOUNTAIN,
        WATER,
        BUILDING,
        ROAD,
        RAILROAD
    }

    public static Terrain createPlain(Position position) {
        return Terrain.builder()
                .id(UUID.randomUUID())
                .type(TerrainType.PLAIN)
                .position(position)
                .movementCost(1.0)
                .defenseBonus(0)
                .coverBonus(0)
                .blocksMovement(false)
                .blocksVision(false)
                .build();
    }

    public static Terrain createForest(Position position) {
        return Terrain.builder()
                .id(UUID.randomUUID())
                .type(TerrainType.FOREST)
                .position(position)
                .movementCost(1.5)
                .defenseBonus(2)
                .coverBonus(3)
                .blocksMovement(false)
                .blocksVision(true)
                .build();
    }

    public static Terrain createMountain(Position position) {
        return Terrain.builder()
                .id(UUID.randomUUID())
                .type(TerrainType.MOUNTAIN)
                .position(position)
                .movementCost(2.5)
                .defenseBonus(4)
                .coverBonus(5)
                .blocksMovement(false)
                .blocksVision(true)
                .build();
    }

    public static Terrain createWater(Position position) {
        return Terrain.builder()
                .id(UUID.randomUUID())
                .type(TerrainType.WATER)
                .position(position)
                .movementCost(Double.MAX_VALUE)
                .defenseBonus(0)
                .coverBonus(0)
                .blocksMovement(true)
                .blocksVision(false)
                .build();
    }

    public static Terrain createBuilding(Position position) {
        return Terrain.builder()
                .id(UUID.randomUUID())
                .type(TerrainType.BUILDING)
                .position(position)
                .movementCost(Double.MAX_VALUE)
                .defenseBonus(5)
                .coverBonus(8)
                .blocksMovement(true)
                .blocksVision(true)
                .build();
    }

    public static Terrain createRoad(Position position) {
        return Terrain.builder()
                .id(UUID.randomUUID())
                .type(TerrainType.ROAD)
                .position(position)
                .movementCost(0.5)
                .defenseBonus(-1)
                .coverBonus(0)
                .blocksMovement(false)
                .blocksVision(false)
                .build();
    }
}

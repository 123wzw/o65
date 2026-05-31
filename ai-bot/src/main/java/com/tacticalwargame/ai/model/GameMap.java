package com.tacticalwargame.ai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameMap {
    private int width;
    private int height;
    private TerrainType[][] terrain;

    public TerrainType getTerrainAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            return TerrainType.WATER;
        }
        return terrain[y][x];
    }

    public TerrainType getTerrainAt(Position position) {
        return getTerrainAt(position.getX(), position.getY());
    }

    public boolean isValidPosition(Position position) {
        return position.getX() >= 0 && position.getX() < width &&
               position.getY() >= 0 && position.getY() < height;
    }

    public boolean isPassable(Position position) {
        return isValidPosition(position) && getTerrainAt(position).isPassable();
    }

    public double getMovementCost(Position position) {
        if (!isValidPosition(position)) {
            return Double.MAX_VALUE;
        }
        return getTerrainAt(position).getMoveCost();
    }
}

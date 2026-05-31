package com.tacticalwargame.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameMap {

    private UUID id;
    private int width;
    private int height;
    private Map<Position, Terrain> terrainMap;

    public GameMap(int width, int height) {
        this.id = UUID.randomUUID();
        this.width = width;
        this.height = height;
        this.terrainMap = new HashMap<>();
        initializeMap();
    }

    private void initializeMap() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                Position position = new Position(x, y);
                terrainMap.put(position, Terrain.createPlain(position));
            }
        }
    }

    public Terrain getTerrainAt(Position position) {
        return terrainMap.get(position);
    }

    public void setTerrainAt(Position position, Terrain terrain) {
        terrainMap.put(position, terrain);
    }

    public boolean isValidPosition(Position position) {
        return position.getX() >= 0 && position.getX() < width
                && position.getY() >= 0 && position.getY() < height;
    }

    public boolean isPassable(Position position) {
        Terrain terrain = terrainMap.get(position);
        return terrain != null && !terrain.isBlocksMovement();
    }

    public boolean blocksVision(Position position) {
        Terrain terrain = terrainMap.get(position);
        return terrain != null && terrain.isBlocksVision();
    }
}

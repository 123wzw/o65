package com.tacticalwargame.ai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameState {
    private String gameId;
    private int turnNumber;
    private String currentPlayerId;
    private GameMap gameMap;
    private List<Unit> units = new ArrayList<>();

    public List<Unit> getUnitsForPlayer(String playerId) {
        return units.stream()
                .filter(unit -> playerId.equals(unit.getPlayerId()))
                .collect(Collectors.toList());
    }

    public List<Unit> getEnemyUnits(String playerId) {
        return units.stream()
                .filter(unit -> !playerId.equals(unit.getPlayerId()))
                .filter(Unit::isAlive)
                .collect(Collectors.toList());
    }

    public List<Unit> getAliveUnits() {
        return units.stream()
                .filter(Unit::isAlive)
                .collect(Collectors.toList());
    }

    public Unit getUnitById(String unitId) {
        return units.stream()
                .filter(unit -> unitId.equals(unit.getId()))
                .findFirst()
                .orElse(null);
    }
}

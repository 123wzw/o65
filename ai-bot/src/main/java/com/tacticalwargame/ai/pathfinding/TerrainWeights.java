package com.tacticalwargame.ai.pathfinding;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.GameMap;
import com.tacticalwargame.ai.model.Position;
import com.tacticalwargame.ai.model.TerrainType;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class TerrainWeights {

    private final AIBotProperties properties;

    private final Map<TerrainType, Double> terrainValueWeights = new EnumMap<>(TerrainType.class);
    private final Map<TerrainType, Double> attackBonusWeights = new EnumMap<>(TerrainType.class);
    private final Map<TerrainType, Double> defenseBonusWeights = new EnumMap<>(TerrainType.class);

    {
        terrainValueWeights.put(TerrainType.PLAIN, 1.0);
        terrainValueWeights.put(TerrainType.FOREST, 1.5);
        terrainValueWeights.put(TerrainType.MOUNTAIN, 2.0);
        terrainValueWeights.put(TerrainType.WATER, 0.0);
        terrainValueWeights.put(TerrainType.ROAD, 0.8);
        terrainValueWeights.put(TerrainType.BUILDING, 1.8);

        attackBonusWeights.put(TerrainType.PLAIN, 0.0);
        attackBonusWeights.put(TerrainType.FOREST, 0.05);
        attackBonusWeights.put(TerrainType.MOUNTAIN, 0.1);
        attackBonusWeights.put(TerrainType.WATER, -0.5);
        attackBonusWeights.put(TerrainType.ROAD, 0.0);
        attackBonusWeights.put(TerrainType.BUILDING, 0.15);

        defenseBonusWeights.put(TerrainType.PLAIN, 0.0);
        defenseBonusWeights.put(TerrainType.FOREST, 0.1);
        defenseBonusWeights.put(TerrainType.MOUNTAIN, 0.2);
        defenseBonusWeights.put(TerrainType.WATER, 0.0);
        defenseBonusWeights.put(TerrainType.ROAD, -0.05);
        defenseBonusWeights.put(TerrainType.BUILDING, 0.3);
    }

    public double getTerrainValue(Position position, GameMap gameMap) {
        TerrainType terrain = gameMap.getTerrainAt(position);
        return terrainValueWeights.getOrDefault(terrain, 1.0);
    }

    public double getAttackBonus(Position position, GameMap gameMap) {
        TerrainType terrain = gameMap.getTerrainAt(position);
        return attackBonusWeights.getOrDefault(terrain, 0.0);
    }

    public double getDefenseBonus(Position position, GameMap gameMap) {
        TerrainType terrain = gameMap.getTerrainAt(position);
        return defenseBonusWeights.getOrDefault(terrain, 0.0);
    }

    public double getMovementCost(Position position, GameMap gameMap) {
        TerrainType terrain = gameMap.getTerrainAt(position);
        return terrain.getMoveCost();
    }

    public double evaluatePositionForUnit(Position position, Unit unit, GameMap gameMap) {
        double terrainValue = getTerrainValue(position, gameMap);
        double attackBonus = getAttackBonus(position, gameMap);
        double defenseBonus = getDefenseBonus(position, gameMap);
        double moveCost = getMovementCost(position, gameMap);

        double attackWeight = unit.getAttackPower() > unit.getDefense() ? 0.4 : 0.2;
        double defenseWeight = unit.getDefense() >= unit.getAttackPower() ? 0.4 : 0.2;

        double total = terrainValue * 0.3 +
                       attackBonus * attackWeight +
                       defenseBonus * defenseWeight;

        if (moveCost > 1.0) {
            total *= (1.0 / moveCost);
        }

        return total * properties.getHeuristic().getTerrainAdvantageWeight();
    }

    public double calculateDamageModifier(Position attackerPos, Position defenderPos, GameMap gameMap) {
        double attackBonus = getAttackBonus(attackerPos, gameMap);
        double defenseBonus = getDefenseBonus(defenderPos, gameMap);
        return 1.0 + attackBonus - defenseBonus;
    }

    public boolean isAdvantageousTerrain(Position position, Unit unit, GameMap gameMap) {
        double score = evaluatePositionForUnit(position, unit, gameMap);
        return score > 1.0;
    }

    public double getHeightAdvantage(Position attacker, Position defender, GameMap gameMap) {
        TerrainType attackerTerrain = gameMap.getTerrainAt(attacker);
        TerrainType defenderTerrain = gameMap.getTerrainAt(defender);

        int attackerHeight = getTerrainHeight(attackerTerrain);
        int defenderHeight = getTerrainHeight(defenderTerrain);

        return (attackerHeight - defenderHeight) * 0.05;
    }

    private int getTerrainHeight(TerrainType terrain) {
        return switch (terrain) {
            case MOUNTAIN -> 3;
            case BUILDING -> 2;
            case FOREST -> 1;
            case PLAIN, ROAD -> 0;
            case WATER -> -1;
        };
    }
}

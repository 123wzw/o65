package com.tacticalwargame.ai.decision;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class HeuristicEvaluator {

    private final AIBotProperties properties;

    public double evaluateUnitValue(Unit unit, GameState gameState) {
        double baseValue = unit.getAttackPower() * 2 + unit.getDefense() + unit.getMaxHealth() * 0.5;
        double healthFactor = unit.getHealthRatio();
        return baseValue * healthFactor * properties.getHeuristic().getUnitValueWeight();
    }

    public double evaluateTerrainAdvantage(Position position, GameMap gameMap) {
        TerrainType terrain = gameMap.getTerrainAt(position);
        double defenseBonus = terrain.getDefenseBonus() * 0.1;
        double coverBonus = terrain.getCoverBonus() * 0.01;
        double movePenalty = terrain.getMoveCost() > 1.0 ? -0.1 : 0.0;
        return (defenseBonus + coverBonus + movePenalty) * properties.getHeuristic().getTerrainAdvantageWeight();
    }

    public double evaluateDistanceFactor(Position from, Position to, int maxRange) {
        double distance = from.manhattanDistanceTo(to);
        if (distance <= maxRange) {
            return (1.0 - distance / maxRange) * properties.getHeuristic().getDistanceWeight();
        }
        return -distance * 0.1 * properties.getHeuristic().getDistanceWeight();
    }

    public double evaluateHealthFactor(Unit unit) {
        return unit.getHealthRatio() * properties.getHeuristic().getHealthWeight();
    }

    public double evaluateTeamCoordination(Unit unit, List<Unit> allies, GameState gameState) {
        if (allies.isEmpty()) return 0.0;

        double totalDistance = 0.0;
        int count = 0;
        for (Unit ally : allies) {
            if (!ally.getId().equals(unit.getId()) && ally.isAlive()) {
                totalDistance += unit.getPosition().distanceTo(ally.getPosition());
                count++;
            }
        }

        if (count == 0) return 0.0;

        double avgDistance = totalDistance / count;
        double optimalDistance = 3.0;
        double coordination = 1.0 - Math.abs(avgDistance - optimalDistance) / optimalDistance;
        return Math.max(0, coordination) * properties.getHeuristic().getTeamCoordinationWeight();
    }

    public double evaluatePosition(Position position, Unit unit, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(unit.getPlayerId());
        List<Unit> allies = gameState.getUnitsForPlayer(unit.getPlayerId());

        double terrainScore = evaluateTerrainAdvantage(position, gameState.getGameMap());
        double healthScore = evaluateHealthFactor(unit);
        double teamScore = evaluateTeamCoordination(unit, allies, gameState);

        double enemyScore = 0.0;
        for (Unit enemy : enemies) {
            enemyScore += evaluateDistanceFactor(position, enemy.getPosition(), unit.getAttackRange());
        }
        if (!enemies.isEmpty()) {
            enemyScore /= enemies.size();
        }

        return terrainScore + healthScore + teamScore + enemyScore;
    }

    public double evaluateTarget(Unit attacker, Unit target, GameState gameState) {
        double unitValue = evaluateUnitValue(target, gameState);
        double healthFactor = 1.0 - target.getHealthRatio();
        double distanceFactor = evaluateDistanceFactor(
                attacker.getPosition(), target.getPosition(), attacker.getAttackRange());

        double killProbability = calculateKillProbability(attacker, target, gameState);

        return unitValue * 0.4 + healthFactor * 0.3 + distanceFactor * 0.2 + killProbability * 0.3;
    }

    public double calculateKillProbability(Unit attacker, Unit target, GameState gameState) {
        TerrainType targetTerrain = gameState.getGameMap().getTerrainAt(target.getPosition());
        int totalDefense = target.getDefense() + targetTerrain.getDefenseBonus();
        
        double damage = Math.max(1, attacker.getAttackPower() - totalDefense * 0.5);
        double healthRatio = (double) target.getCurrentHealth() / target.getMaxHealth();
        
        if (damage >= target.getCurrentHealth()) {
            return 1.0;
        }
        
        return Math.min(1.0, damage / target.getCurrentHealth() * (1 - healthRatio * 0.5));
    }

    public double calculateThreatLevel(Unit target, List<Unit> enemies, GameState gameState) {
        double threat = 0.0;
        for (Unit enemy : enemies) {
            if (enemy.isAlive() && enemy.canAttack()) {
                int distance = enemy.getPosition().manhattanDistanceTo(target.getPosition());
                if (distance <= enemy.getAttackRange()) {
                    double killProb = calculateKillProbability(enemy, target, gameState);
                    double unitValue = evaluateUnitValue(enemy, gameState);
                    threat += killProb * unitValue;
                } else if (distance <= enemy.getAttackRange() + enemy.getMoveRange()) {
                    double killProb = calculateKillProbability(enemy, target, gameState) * 0.5;
                    double unitValue = evaluateUnitValue(enemy, gameState);
                    threat += killProb * unitValue;
                }
            }
        }
        return Math.min(1.0, threat);
    }
}

package com.tacticalwargame.ai.decision;

import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ThreatAssessor {

    private final HeuristicEvaluator heuristicEvaluator;

    public boolean isUnderThreat(Unit unit, GameState gameState) {
        return calculateThreatLevel(unit, gameState) > 0.3;
    }

    public double calculateThreatLevel(Unit unit, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(unit.getPlayerId());
        return heuristicEvaluator.calculateThreatLevel(unit, enemies, gameState);
    }

    public double calculateThreatLevel(Unit target, List<Unit> enemies, GameState gameState) {
        return heuristicEvaluator.calculateThreatLevel(target, enemies, gameState);
    }

    public Unit findMostThreateningEnemy(Unit unit, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(unit.getPlayerId());
        
        double maxThreat = 0;
        Unit mostThreatening = null;

        for (Unit enemy : enemies) {
            if (enemy.isAlive() && enemy.canAttack()) {
                int distance = enemy.getPosition().manhattanDistanceTo(unit.getPosition());
                if (distance <= enemy.getAttackRange() + enemy.getMoveRange()) {
                    double threat = heuristicEvaluator.calculateKillProbability(enemy, unit, gameState) *
                                    heuristicEvaluator.evaluateUnitValue(enemy, gameState);
                    if (threat > maxThreat) {
                        maxThreat = threat;
                        mostThreatening = enemy;
                    }
                }
            }
        }

        return mostThreatening;
    }

    public boolean isCriticalThreat(Unit unit, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(unit.getPlayerId());
        
        for (Unit enemy : enemies) {
            if (enemy.isAlive() && enemy.canAttack()) {
                int distance = enemy.getPosition().manhattanDistanceTo(unit.getPosition());
                if (distance <= enemy.getAttackRange()) {
                    double killProb = heuristicEvaluator.calculateKillProbability(enemy, unit, gameState);
                    if (killProb > 0.7) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }
}

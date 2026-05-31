package com.tacticalwargame.ai.decision;

import com.tacticalwargame.ai.model.Action;
import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AttackDecisionMaker {

    private final TargetEvaluator targetEvaluator;
    private final HeuristicEvaluator heuristicEvaluator;

    public Action decideAttack(Unit attacker, GameState gameState) {
        if (!attacker.canAttack()) {
            return null;
        }

        List<Unit> enemies = gameState.getEnemyUnits(attacker.getPlayerId());
        List<Unit> inRangeEnemies = enemies.stream()
                .filter(Unit::isAlive)
                .filter(enemy -> isInAttackRange(attacker, enemy))
                .toList();

        if (inRangeEnemies.isEmpty()) {
            return null;
        }

        Unit bestTarget = targetEvaluator.findBestTarget(attacker, inRangeEnemies, gameState);
        if (bestTarget == null) {
            return null;
        }

        return Action.attack(attacker.getId(), bestTarget.getId(), bestTarget.getPosition());
    }

    public double calculateKillProbability(Unit attacker, Unit target, GameState gameState) {
        return heuristicEvaluator.calculateKillProbability(attacker, target, gameState);
    }

    public boolean shouldAttack(Unit attacker, Unit target, GameState gameState) {
        if (!attacker.canAttack() || !isInAttackRange(attacker, target)) {
            return false;
        }

        double killProb = calculateKillProbability(attacker, target, gameState);
        double targetValue = targetEvaluator.getUnitValue(target, gameState);
        double attackerValue = targetEvaluator.getUnitValue(attacker, gameState);

        if (killProb > 0.8) {
            return true;
        }

        if (killProb > 0.5 && targetValue > attackerValue * 0.8) {
            return true;
        }

        return target.getHealthRatio() < 0.3 && killProb > 0.3;
    }

    public Unit findBestTargetInRange(Unit attacker, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(attacker.getPlayerId());
        
        Optional<Unit> bestTarget = enemies.stream()
                .filter(Unit::isAlive)
                .filter(enemy -> isInAttackRange(attacker, enemy))
                .max(Comparator.comparingDouble(enemy -> 
                        targetEvaluator.evaluateTarget(attacker, enemy, gameState)));

        return bestTarget.orElse(null);
    }

    private boolean isInAttackRange(Unit attacker, Unit target) {
        int distance = attacker.getPosition().manhattanDistanceTo(target.getPosition());
        return distance <= attacker.getAttackRange();
    }
}

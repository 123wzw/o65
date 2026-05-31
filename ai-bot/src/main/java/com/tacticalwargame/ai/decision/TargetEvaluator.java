package com.tacticalwargame.ai.decision;

import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TargetEvaluator {

    private final HeuristicEvaluator heuristicEvaluator;

    public Unit findBestTarget(Unit attacker, List<Unit> enemies, GameState gameState) {
        if (enemies == null || enemies.isEmpty()) {
            return null;
        }

        Optional<Unit> bestTarget = enemies.stream()
                .filter(Unit::isAlive)
                .max(Comparator.comparingDouble(enemy -> evaluateTarget(attacker, enemy, gameState)));

        return bestTarget.orElse(null);
    }

    public double evaluateTarget(Unit attacker, Unit target, GameState gameState) {
        return heuristicEvaluator.evaluateTarget(attacker, target, gameState);
    }

    public double getUnitValue(Unit unit, GameState gameState) {
        return heuristicEvaluator.evaluateUnitValue(unit, gameState);
    }

    public List<Unit> prioritizeTargets(Unit attacker, List<Unit> enemies, GameState gameState) {
        return enemies.stream()
                .filter(Unit::isAlive)
                .sorted(Comparator.comparingDouble(enemy -> -evaluateTarget(attacker, enemy, gameState)))
                .toList();
    }
}

package com.tacticalwargame.ai.decision;

import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.model.Position;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MovementDecisionMaker {

    private final PositionEvaluator positionEvaluator;
    private final ThreatAssessor threatAssessor;
    private final HeuristicEvaluator heuristicEvaluator;

    public Position findBestMovePosition(Unit unit, Unit target, 
                                          List<Position> reachablePositions, GameState gameState) {
        if (reachablePositions == null || reachablePositions.isEmpty()) {
            return null;
        }

        Optional<Position> bestPosition = reachablePositions.stream()
                .max(Comparator.comparingDouble(pos -> 
                        evaluateMovePosition(pos, unit, target, gameState)));

        return bestPosition.orElse(null);
    }

    public Position findBestAttackPosition(Unit unit, Unit target,
                                            List<Position> reachablePositions, GameState gameState) {
        if (reachablePositions == null || reachablePositions.isEmpty()) {
            return null;
        }

        List<Unit> enemies = gameState.getEnemyUnits(unit.getPlayerId());

        Optional<Position> bestAttackPos = reachablePositions.stream()
                .filter(pos -> isInAttackRangeFromPosition(unit, target, pos))
                .max(Comparator.comparingDouble(pos -> 
                        evaluateAttackPosition(pos, unit, target, enemies, gameState)));

        if (bestAttackPos.isPresent()) {
            return bestAttackPos.get();
        }

        return reachablePositions.stream()
                .max(Comparator.comparingDouble(pos -> 
                        getClosenessScore(pos, target.getPosition(), unit.getAttackRange())))
                .orElse(null);
    }

    public Position findBestRetreatPosition(Unit unit, List<Unit> enemies,
                                             List<Position> reachablePositions, GameState gameState) {
        if (reachablePositions == null || reachablePositions.isEmpty()) {
            return null;
        }

        Optional<Position> bestRetreatPos = reachablePositions.stream()
                .max(Comparator.comparingDouble(pos -> 
                        evaluateRetreatPosition(pos, unit, enemies, gameState)));

        return bestRetreatPos.orElse(null);
    }

    private double evaluateMovePosition(Position pos, Unit unit, Unit target, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(unit.getPlayerId());
        
        double positionScore = positionEvaluator.evaluatePosition(pos, unit, enemies, gameState);
        double closenessScore = getClosenessScore(pos, target.getPosition(), unit.getAttackRange());
        double threatScore = -threatAssessor.calculateThreatLevel(unit, enemies, gameState) * 0.5;

        return positionScore * 0.4 + closenessScore * 0.4 + threatScore * 0.2;
    }

    private double evaluateAttackPosition(Position pos, Unit unit, Unit target,
                                           List<Unit> enemies, GameState gameState) {
        double positionScore = positionEvaluator.evaluatePosition(pos, unit, enemies, gameState);
        double killProb = heuristicEvaluator.calculateKillProbability(unit, target, gameState);
        double terrainBonus = heuristicEvaluator.evaluateTerrainAdvantage(pos, gameState.getGameMap());
        double threatScore = -threatAssessor.calculateThreatLevel(unit, enemies, gameState) * 0.3;

        return positionScore * 0.3 + killProb * 0.4 + terrainBonus * 0.2 + threatScore * 0.1;
    }

    private double evaluateRetreatPosition(Position pos, Unit unit, 
                                            List<Unit> enemies, GameState gameState) {
        double distanceScore = 0;
        for (Unit enemy : enemies) {
            if (enemy.isAlive()) {
                int distance = pos.manhattanDistanceTo(enemy.getPosition());
                distanceScore += Math.min(distance, 10) * 0.1;
            }
        }
        if (!enemies.isEmpty()) {
            distanceScore /= enemies.size();
        }

        double terrainScore = heuristicEvaluator.evaluateTerrainAdvantage(pos, gameState.getGameMap());
        double healthFactor = heuristicEvaluator.evaluateHealthFactor(unit);

        return distanceScore * 0.5 + terrainScore * 0.3 + healthFactor * 0.2;
    }

    private double getClosenessScore(Position from, Position to, int attackRange) {
        int distance = from.manhattanDistanceTo(to);
        if (distance <= attackRange) {
            return 1.0;
        }
        return Math.max(0, 1.0 - (distance - attackRange) * 0.1);
    }

    private boolean isInAttackRangeFromPosition(Unit attacker, Unit target, Position position) {
        int distance = position.manhattanDistanceTo(target.getPosition());
        return distance <= attacker.getAttackRange();
    }
}

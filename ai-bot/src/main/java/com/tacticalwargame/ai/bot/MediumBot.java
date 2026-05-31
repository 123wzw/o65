package com.tacticalwargame.ai.bot;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.decision.*;
import com.tacticalwargame.ai.model.*;
import com.tacticalwargame.ai.pathfinding.MovementRangeCalculator;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.DecisionHistory;
import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

@Slf4j
public class MediumBot extends BaseBot {

    private final Random random = new Random();

    public MediumBot(AIBotProperties properties,
                     MovementDecisionMaker movementDecisionMaker,
                     AttackDecisionMaker attackDecisionMaker,
                     TargetEvaluator targetEvaluator,
                     PositionEvaluator positionEvaluator,
                     ThreatAssessor threatAssessor,
                     MovementRangeCalculator movementRangeCalculator,
                     BotStateManager botStateManager,
                     DecisionHistory decisionHistory) {
        super(properties, movementDecisionMaker, attackDecisionMaker, targetEvaluator,
                positionEvaluator, threatAssessor, movementRangeCalculator, botStateManager, decisionHistory);
    }

    @Override
    public BotDifficulty getDifficulty() {
        return BotDifficulty.MEDIUM;
    }

    @Override
    protected AIBotProperties.DifficultyLevel getDifficultyConfig() {
        return properties.getDifficulty().getMedium();
    }

    @Override
    protected boolean applyRandomness() {
        return random.nextDouble() < getDifficultyConfig().getRandomnessFactor();
    }

    @Override
    protected Action decideUnitAction(Unit unit, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(playerId);

        if (enemies.isEmpty()) {
            return Action.defend(unit.getId());
        }

        Unit bestTarget = targetEvaluator.findBestTarget(unit, enemies, gameState);

        if (bestTarget == null) {
            return Action.defend(unit.getId());
        }

        if (unit.canAttack() && isInAttackRange(unit, bestTarget)) {
            return Action.attack(unit.getId(), bestTarget.getId(), bestTarget.getPosition());
        }

        if (unit.canMove()) {
            List<Position> reachablePositions = movementRangeCalculator.getReachablePositions(unit, gameState.getGameMap());
            
            Position bestPosition = movementDecisionMaker.findBestMovePosition(
                    unit, bestTarget, reachablePositions, gameState);

            if (bestPosition != null) {
                if (isInAttackRangeFromPosition(unit, bestTarget, bestPosition)) {
                    return Action.move(unit.getId(), bestPosition);
                }
                return Action.move(unit.getId(), bestPosition);
            }
        }

        if (threatAssessor.isUnderThreat(unit, gameState)) {
            return Action.defend(unit.getId());
        }

        return Action.skip(unit.getId());
    }

    private boolean isInAttackRange(Unit attacker, Unit target) {
        int distance = attacker.getPosition().manhattanDistanceTo(target.getPosition());
        return distance <= attacker.getAttackRange();
    }

    private boolean isInAttackRangeFromPosition(Unit attacker, Unit target, Position position) {
        int distance = position.manhattanDistanceTo(target.getPosition());
        return distance <= attacker.getAttackRange();
    }
}

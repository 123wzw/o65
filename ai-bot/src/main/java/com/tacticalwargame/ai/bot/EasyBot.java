package com.tacticalwargame.ai.bot;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.decision.*;
import com.tacticalwargame.ai.model.*;
import com.tacticalwargame.ai.pathfinding.MovementRangeCalculator;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.DecisionHistory;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Random;

@Slf4j
public class EasyBot extends BaseBot {

    private final Random random = new Random();

    public EasyBot(AIBotProperties properties,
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
        return BotDifficulty.EASY;
    }

    @Override
    protected AIBotProperties.DifficultyLevel getDifficultyConfig() {
        return properties.getDifficulty().getEasy();
    }

    @Override
    protected boolean applyRandomness() {
        return random.nextDouble() < getDifficultyConfig().getRandomnessFactor();
    }

    @Override
    protected Action decideUnitAction(Unit unit, GameState gameState) {
        List<Unit> enemies = gameState.getEnemyUnits(playerId);

        if (enemies.isEmpty()) {
            return Action.skip(unit.getId());
        }

        Unit target = enemies.get(random.nextInt(enemies.size()));

        if (unit.canAttack() && isInAttackRange(unit, target)) {
            return Action.attack(unit.getId(), target.getId(), target.getPosition());
        }

        if (unit.canMove()) {
            List<Position> reachablePositions = movementRangeCalculator.getReachablePositions(unit, gameState.getGameMap());
            if (!reachablePositions.isEmpty()) {
                Position randomPos = reachablePositions.get(random.nextInt(reachablePositions.size()));
                return Action.move(unit.getId(), randomPos);
            }
        }

        return Action.skip(unit.getId());
    }

    private boolean isInAttackRange(Unit attacker, Unit target) {
        int distance = attacker.getPosition().manhattanDistanceTo(target.getPosition());
        return distance <= attacker.getAttackRange();
    }
}

package com.tacticalwargame.ai.bot;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.decision.*;
import com.tacticalwargame.ai.model.*;
import com.tacticalwargame.ai.pathfinding.MovementRangeCalculator;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.DecisionHistory;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

@Slf4j
public class HardBot extends BaseBot {

    private final Random random = new Random();

    public HardBot(AIBotProperties properties,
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
        return BotDifficulty.HARD;
    }

    @Override
    protected AIBotProperties.DifficultyLevel getDifficultyConfig() {
        return properties.getDifficulty().getHard();
    }

    @Override
    protected boolean applyRandomness() {
        return random.nextDouble() < getDifficultyConfig().getRandomnessFactor();
    }

    @Override
    protected List<Action> generateActions(GameState gameState) {
        List<Action> actions = new ArrayList<>();
        List<Unit> myUnits = new ArrayList<>(gameState.getUnitsForPlayer(playerId));
        List<Unit> enemies = gameState.getEnemyUnits(playerId);

        if (enemies.isEmpty()) {
            for (Unit unit : myUnits) {
                if (unit.isAlive()) {
                    actions.add(Action.defend(unit.getId()));
                }
            }
            return actions;
        }

        myUnits.sort(Comparator.comparingDouble(u -> 
                -targetEvaluator.getUnitValue(u, gameState)));

        for (Unit unit : myUnits) {
            if (!unit.isAlive()) continue;

            if (applyRandomness()) {
                actions.add(Action.skip(unit.getId()));
                continue;
            }

            Action action = decideUnitActionWithLookAhead(unit, gameState, enemies);
            if (action != null) {
                actions.add(action);
                applyActionToState(unit, action, gameState);
            }
        }

        return actions;
    }

    private Action decideUnitActionWithLookAhead(Unit unit, GameState gameState, List<Unit> enemies) {
        AIBotProperties.DifficultyLevel config = getDifficultyConfig();
        double aggression = config.getAggressionLevel();
        double defense = config.getDefenseLevel();

        boolean isUnderThreat = threatAssessor.isUnderThreat(unit, gameState);
        double threatLevel = threatAssessor.calculateThreatLevel(unit, gameState);

        if (isUnderThreat && threatLevel > defense) {
            Position safePosition = movementDecisionMaker.findBestRetreatPosition(
                    unit, enemies, movementRangeCalculator.getReachablePositions(unit, gameState.getGameMap()), gameState);
            if (safePosition != null) {
                return Action.move(unit.getId(), safePosition);
            }
            return Action.defend(unit.getId());
        }

        Unit bestTarget = targetEvaluator.findBestTarget(unit, enemies, gameState);
        if (bestTarget == null) {
            return Action.defend(unit.getId());
        }

        if (unit.canAttack() && isInAttackRange(unit, bestTarget)) {
            double killProbability = attackDecisionMaker.calculateKillProbability(unit, bestTarget, gameState);
            if (killProbability > 0.5 || aggression > 0.7) {
                return Action.attack(unit.getId(), bestTarget.getId(), bestTarget.getPosition());
            }
        }

        if (unit.canMove()) {
            List<Position> reachablePositions = movementRangeCalculator.getReachablePositions(unit, gameState.getGameMap());
            
            if (aggression > 0.5 && !reachablePositions.isEmpty()) {
                Position bestAttackPosition = movementDecisionMaker.findBestAttackPosition(
                        unit, bestTarget, reachablePositions, gameState);
                if (bestAttackPosition != null) {
                    return Action.move(unit.getId(), bestAttackPosition);
                }
            }

            if (!reachablePositions.isEmpty()) {
                Position bestPosition = positionEvaluator.findBestStrategicPosition(
                        unit, reachablePositions, enemies, gameState);
                if (bestPosition != null) {
                    return Action.move(unit.getId(), bestPosition);
                }
            }
        }

        if (unit.canAttack()) {
            Optional<Unit> nearbyEnemy = enemies.stream()
                    .filter(e -> isInAttackRange(unit, e))
                    .max(Comparator.comparingDouble(e -> targetEvaluator.evaluateTarget(unit, e, gameState)));
            if (nearbyEnemy.isPresent()) {
                Unit target = nearbyEnemy.get();
                return Action.attack(unit.getId(), target.getId(), target.getPosition());
            }
        }

        return Action.defend(unit.getId());
    }

    @Override
    protected Action decideUnitAction(Unit unit, GameState gameState) {
        return decideUnitActionWithLookAhead(unit, gameState, gameState.getEnemyUnits(playerId));
    }

    private boolean isInAttackRange(Unit attacker, Unit target) {
        int distance = attacker.getPosition().manhattanDistanceTo(target.getPosition());
        return distance <= attacker.getAttackRange();
    }

    private void applyActionToState(Unit unit, Action action, GameState gameState) {
        switch (action.getType()) {
            case MOVE:
                unit.setPosition(action.getTargetPosition());
                unit.setHasMoved(true);
                break;
            case ATTACK:
                unit.setHasAttacked(true);
                break;
            case DEFEND:
            case SKIP:
                break;
        }
    }
}

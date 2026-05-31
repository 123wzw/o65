package com.tacticalwargame.application.game;

import com.tacticalwargame.application.combat.CombatEngine;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.domain.model.Position;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
public class ActionQueue {

    private final GameStateService gameStateService;
    private final CombatEngine combatEngine;
    private final Map<UUID, Queue<GameAction>> actionQueues = new ConcurrentHashMap<>();
    private final Map<UUID, List<GameAction>> processedActions = new ConcurrentHashMap<>();

    @Autowired
    public ActionQueue(GameStateService gameStateService, CombatEngine combatEngine) {
        this.gameStateService = gameStateService;
        this.combatEngine = combatEngine;
    }

    public void enqueueAction(UUID gameId, GameAction action) {
        actionQueues.computeIfAbsent(gameId, k -> new ConcurrentLinkedQueue<>()).add(action);
    }

    public boolean isEmpty(UUID gameId) {
        Queue<GameAction> queue = actionQueues.get(gameId);
        return queue == null || queue.isEmpty();
    }

    public int getQueueSize(UUID gameId) {
        Queue<GameAction> queue = actionQueues.get(gameId);
        return queue != null ? queue.size() : 0;
    }

    public GameActionResult processNext(UUID gameId) {
        Queue<GameAction> queue = actionQueues.get(gameId);
        if (queue == null || queue.isEmpty()) {
            return GameActionResult.builder()
                    .success(false)
                    .reason("No actions in queue")
                    .build();
        }

        GameAction action = queue.poll();
        GameActionResult result = executeAction(gameId, action);

        processedActions.computeIfAbsent(gameId, k -> new ArrayList<>()).add(action);
        action.setProcessed(true);
        action.setResult(result);

        return result;
    }

    public List<GameActionResult> processAll(UUID gameId) {
        List<GameActionResult> results = new ArrayList<>();
        while (!isEmpty(gameId)) {
            GameActionResult result = processNext(gameId);
            results.add(result);
            if (!result.isSuccess()) {
                break;
            }
        }
        return results;
    }

    private GameActionResult executeAction(UUID gameId, GameAction action) {
        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            return GameActionResult.builder()
                    .success(false)
                    .reason("Game not found")
                    .build();
        }

        try {
            switch (action.getActionType()) {
                case MOVE: return executeMoveAction(game, action);
                case ATTACK: return executeAttackAction(game, action);
                case END_TURN: return executeEndTurnAction(game, action);
                default: return GameActionResult.builder()
                        .success(false)
                        .reason("Unknown action type")
                        .build();
            }
        } catch (Exception e) {
            return GameActionResult.builder()
                    .success(false)
                    .reason(e.getMessage())
                    .build();
        }
    }

    private GameActionResult executeMoveAction(Game game, GameAction action) {
        UUID unitId = action.getUnitId();
        Position targetPosition = action.getTargetPosition();

        CombatEngine.CombatResult combatResult = combatEngine.moveUnit(game, unitId, targetPosition);

        return GameActionResult.builder()
                .success(combatResult.isSuccess())
                .actionType(ActionType.MOVE)
                .unitId(unitId)
                .combatResult(combatResult)
                .reason(combatResult.getReason())
                .build();
    }

    private GameActionResult executeAttackAction(Game game, GameAction action) {
        UUID attackerId = action.getUnitId();
        UUID targetId = action.getTargetUnitId();

        CombatEngine.CombatResult combatResult = combatEngine.attackUnit(game, attackerId, targetId);

        return GameActionResult.builder()
                .success(combatResult.isSuccess())
                .actionType(ActionType.ATTACK)
                .unitId(attackerId)
                .targetUnitId(targetId)
                .combatResult(combatResult)
                .reason(combatResult.getReason())
                .build();
    }

    private GameActionResult executeEndTurnAction(Game game, GameAction action) {
        return GameActionResult.builder()
                .success(true)
                .actionType(ActionType.END_TURN)
                .build();
    }

    public void clearQueue(UUID gameId) {
        actionQueues.remove(gameId);
    }

    public List<GameAction> getQueuedActions(UUID gameId) {
        Queue<GameAction> queue = actionQueues.get(gameId);
        return queue != null ? new ArrayList<>(queue) : Collections.emptyList();
    }

    public List<GameAction> getProcessedActions(UUID gameId) {
        List<GameAction> actions = processedActions.get(gameId);
        return actions != null ? new ArrayList<>(actions) : Collections.emptyList();
    }

    public void clearProcessedActions(UUID gameId) {
        processedActions.remove(gameId);
    }

    public enum ActionType {
        MOVE,
        ATTACK,
        DEFEND,
        SPECIAL,
        END_TURN
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GameAction {
        private UUID actionId;
        private ActionType actionType;
        private UUID playerId;
        private UUID unitId;
        private UUID targetUnitId;
        private Position targetPosition;
        private long timestamp;
        private boolean processed;
        private GameActionResult result;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GameActionResult {
        private boolean success;
        private ActionType actionType;
        private UUID unitId;
        private UUID targetUnitId;
        private CombatEngine.CombatResult combatResult;
        private String reason;
    }
}

package com.tacticalwargame.application.game;

import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.domain.model.Unit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TurnManager {

    private final GameStateService gameStateService;
    private final ActionQueue actionQueue;
    private final SynchronizationService synchronizationService;

    @Value("${game.turn.time-limit-seconds:120}")
    private int turnTimeLimitSeconds;

    private final Map<UUID, LocalDateTime> turnStartTime = new ConcurrentHashMap<>();
    private final Map<UUID, LocalDateTime> turnEndTime = new ConcurrentHashMap<>();

    @Autowired
    public TurnManager(GameStateService gameStateService,
                       ActionQueue actionQueue,
                       SynchronizationService synchronizationService) {
        this.gameStateService = gameStateService;
        this.actionQueue = actionQueue;
        this.synchronizationService = synchronizationService;
    }

    public void startTurn(UUID gameId) {
        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game not found");
        }

        if (game.getStatus() != Game.GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Game is not in progress");
        }

        turnStartTime.put(gameId, LocalDateTime.now());
        turnEndTime.put(gameId, LocalDateTime.now().plusSeconds(turnTimeLimitSeconds));

        synchronizationService.broadcastTurnStarted(game);
    }

    public void endTurn(UUID gameId, UUID playerId) {
        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game not found");
        }

        if (!game.getCurrentPlayerId().equals(playerId)) {
            throw new IllegalArgumentException("Not your turn");
        }

        if (!actionQueue.isEmpty(gameId)) {
            actionQueue.processAll(gameId);
        }

        game.endTurn();
        gameStateService.saveGame(game);

        turnStartTime.remove(gameId);
        turnEndTime.remove(gameId);

        synchronizationService.broadcastTurnEnded(game);

        startTurn(gameId);
    }

    public void forceEndTurn(UUID gameId) {
        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            return;
        }

        if (isTurnExpired(gameId)) {
            endTurn(gameId, game.getCurrentPlayerId());
        }
    }

    public boolean isTurnExpired(UUID gameId) {
        LocalDateTime endTime = turnEndTime.get(gameId);
        return endTime != null && LocalDateTime.now().isAfter(endTime);
    }

    public long getRemainingTimeSeconds(UUID gameId) {
        LocalDateTime endTime = turnEndTime.get(gameId);
        if (endTime == null) {
            return 0;
        }
        return Math.max(0, java.time.Duration.between(LocalDateTime.now(), endTime).getSeconds());
    }

    public TurnInfo getTurnInfo(UUID gameId) {
        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            return null;
        }

        return TurnInfo.builder()
                .gameId(gameId)
                .currentTurn(game.getCurrentTurn())
                .currentPlayerId(game.getCurrentPlayerId())
                .turnStartTime(turnStartTime.get(gameId))
                .turnEndTime(turnEndTime.get(gameId))
                .remainingSeconds(getRemainingTimeSeconds(gameId))
                .timeLimitSeconds(turnTimeLimitSeconds)
                .isExpired(isTurnExpired(gameId))
                .build();
    }

    public boolean isPlayerTurn(UUID gameId, UUID playerId) {
        Game game = gameStateService.getGame(gameId);
        return game != null && game.getCurrentPlayerId().equals(playerId);
    }

    public void checkTimeouts() {
        turnEndTime.forEach((gameId, endTime) -> {
            if (LocalDateTime.now().isAfter(endTime)) {
                forceEndTurn(gameId);
            }
        });
    }

    public void resetUnitActionsForNewTurn(Game game) {
        for (Unit unit : game.getUnits().values()) {
            if (unit.getOwnerId().equals(game.getCurrentPlayerId())) {
                unit.resetTurnActions();
            }
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TurnInfo {
        private UUID gameId;
        private int currentTurn;
        private UUID currentPlayerId;
        private LocalDateTime turnStartTime;
        private LocalDateTime turnEndTime;
        private long remainingSeconds;
        private int timeLimitSeconds;
        private boolean isExpired;
    }
}

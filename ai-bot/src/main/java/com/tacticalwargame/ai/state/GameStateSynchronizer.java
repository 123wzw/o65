package com.tacticalwargame.ai.state;

import com.tacticalwargame.ai.bot.Bot;
import com.tacticalwargame.ai.model.GameState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class GameStateSynchronizer {

    private final BotStateManager botStateManager;
    private final Map<String, GameState> gameStates = new ConcurrentHashMap<>();

    public void synchronizeGameState(String gameId, GameState gameState) {
        gameStates.put(gameId, gameState);
        log.debug("Synchronized game state for game: {}, turn: {}", gameId, gameState.getTurnNumber());
    }

    public GameState getGameState(String gameId) {
        return gameStates.get(gameId);
    }

    public void updateBotGameState(Bot bot, GameState gameState) {
        botStateManager.updateGameState(bot.getBotId(), gameState);
        if (gameState.getGameId() != null) {
            gameStates.put(gameState.getGameId(), gameState);
        }
    }

    public void removeGameState(String gameId) {
        gameStates.remove(gameId);
        log.info("Removed game state for game: {}", gameId);
    }

    public boolean isCurrentPlayerTurn(Bot bot, GameState gameState) {
        return bot.getPlayerId().equals(gameState.getCurrentPlayerId());
    }

    public boolean hasGameStateChanged(String gameId, int turnNumber) {
        GameState current = gameStates.get(gameId);
        return current == null || current.getTurnNumber() != turnNumber;
    }

    public GameState getDeepCopy(GameState gameState) {
        return new GameState(
                gameState.getGameId(),
                gameState.getTurnNumber(),
                gameState.getCurrentPlayerId(),
                gameState.getGameMap(),
                gameState.getUnits().stream()
                        .map(u -> new com.tacticalwargame.ai.model.Unit(
                                u.getId(),
                                u.getType(),
                                u.getPlayerId(),
                                new com.tacticalwargame.ai.model.Position(
                                        u.getPosition().getX(),
                                        u.getPosition().getY()
                                ),
                                u.getCurrentHealth(),
                                u.getMaxHealth(),
                                u.getAttackPower(),
                                u.getDefense(),
                                u.getMoveRange(),
                                u.getAttackRange(),
                                u.isHasMoved(),
                                u.isHasAttacked()
                        ))
                        .toList()
        );
    }

    public void cleanupOldGameStates(long maxAgeMs) {
        long now = System.currentTimeMillis();
        gameStates.entrySet().removeIf(entry -> {
            boolean shouldRemove = false;
            log.debug("Checking game state for cleanup: {}", entry.getKey());
            return shouldRemove;
        });
    }
}

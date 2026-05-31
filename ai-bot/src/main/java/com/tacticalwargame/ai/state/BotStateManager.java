package com.tacticalwargame.ai.state;

import com.tacticalwargame.ai.bot.Bot;
import com.tacticalwargame.ai.model.BotDifficulty;
import com.tacticalwargame.ai.model.GameState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class BotStateManager {

    private final Map<String, BotState> botStates = new ConcurrentHashMap<>();

    public void registerBot(Bot bot) {
        BotState state = new BotState(
                bot.getBotId(),
                bot.getPlayerId(),
                bot.getGameId(),
                bot.getDifficulty()
        );
        botStates.put(bot.getBotId(), state);
        log.info("Registered bot state: {}", bot.getBotId());
    }

    public void unregisterBot(String botId) {
        botStates.remove(botId);
        log.info("Unregistered bot state: {}", botId);
    }

    public BotState getBotState(String botId) {
        return botStates.get(botId);
    }

    public void updateGameState(String botId, GameState gameState) {
        BotState state = botStates.get(botId);
        if (state != null) {
            state.setLastGameState(gameState);
            state.setLastUpdateTime(System.currentTimeMillis());
        }
    }

    public void updateStatus(String botId, BotStatus status) {
        BotState state = botStates.get(botId);
        if (state != null) {
            state.setStatus(status);
            state.setLastStatusChange(System.currentTimeMillis());
            log.debug("Bot {} status updated to: {}", botId, status);
        }
    }

    public void incrementDecisionsMade(String botId) {
        BotState state = botStates.get(botId);
        if (state != null) {
            state.incrementDecisionsMade();
        }
    }

    public void recordDecisionTime(String botId, long decisionTimeMs) {
        BotState state = botStates.get(botId);
        if (state != null) {
            state.recordDecisionTime(decisionTimeMs);
        }
    }

    public boolean isBotActive(String botId) {
        BotState state = botStates.get(botId);
        return state != null && state.getStatus() == BotStatus.RUNNING;
    }

    public Map<String, BotState> getAllBotStates() {
        return new ConcurrentHashMap<>(botStates);
    }

    public void cleanupInactiveBots(long maxInactivityMs) {
        long now = System.currentTimeMillis();
        botStates.entrySet().removeIf(entry -> {
            BotState state = entry.getValue();
            boolean inactive = now - state.getLastUpdateTime() > maxInactivityMs;
            if (inactive) {
                log.info("Cleaning up inactive bot: {}", entry.getKey());
            }
            return inactive;
        });
    }

    public enum BotStatus {
        INITIALIZED,
        RUNNING,
        PAUSED,
        STOPPED,
        ERROR
    }

    public static class BotState {
        private final String botId;
        private final String playerId;
        private final String gameId;
        private final BotDifficulty difficulty;
        private BotStatus status;
        private GameState lastGameState;
        private long lastUpdateTime;
        private long lastStatusChange;
        private int decisionsMade;
        private long totalDecisionTime;
        private long maxDecisionTime;
        private long minDecisionTime = Long.MAX_VALUE;

        public BotState(String botId, String playerId, String gameId, BotDifficulty difficulty) {
            this.botId = botId;
            this.playerId = playerId;
            this.gameId = gameId;
            this.difficulty = difficulty;
            this.status = BotStatus.INITIALIZED;
            this.lastUpdateTime = System.currentTimeMillis();
            this.lastStatusChange = System.currentTimeMillis();
        }

        public void incrementDecisionsMade() {
            this.decisionsMade++;
        }

        public void recordDecisionTime(long decisionTimeMs) {
            this.totalDecisionTime += decisionTimeMs;
            this.maxDecisionTime = Math.max(this.maxDecisionTime, decisionTimeMs);
            this.minDecisionTime = Math.min(this.minDecisionTime, decisionTimeMs);
        }

        public double getAverageDecisionTime() {
            return decisionsMade > 0 ? (double) totalDecisionTime / decisionsMade : 0.0;
        }

        public String getBotId() { return botId; }
        public String getPlayerId() { return playerId; }
        public String getGameId() { return gameId; }
        public BotDifficulty getDifficulty() { return difficulty; }
        public BotStatus getStatus() { return status; }
        public void setStatus(BotStatus status) { this.status = status; }
        public GameState getLastGameState() { return lastGameState; }
        public void setLastGameState(GameState lastGameState) { this.lastGameState = lastGameState; }
        public long getLastUpdateTime() { return lastUpdateTime; }
        public void setLastUpdateTime(long lastUpdateTime) { this.lastUpdateTime = lastUpdateTime; }
        public long getLastStatusChange() { return lastStatusChange; }
        public void setLastStatusChange(long lastStatusChange) { this.lastStatusChange = lastStatusChange; }
        public int getDecisionsMade() { return decisionsMade; }
        public long getTotalDecisionTime() { return totalDecisionTime; }
        public long getMaxDecisionTime() { return maxDecisionTime; }
        public long getMinDecisionTime() { return minDecisionTime; }
    }
}

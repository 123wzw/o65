package com.tacticalwargame.ai.service;

import com.tacticalwargame.ai.bot.Bot;
import com.tacticalwargame.ai.bot.BotFactory;
import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.BotDifficulty;
import com.tacticalwargame.ai.state.BotStateManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotLifecycleManager {

    private final BotFactory botFactory;
    private final BotStateManager botStateManager;
    private final BotRegistrationService registrationService;
    private final AIBotProperties properties;

    private final Map<String, Bot> activeBots = new ConcurrentHashMap<>();

    public Bot createBot(BotDifficulty difficulty, String playerId, String gameId) {
        if (activeBots.size() >= properties.getBot().getMaxInstances()) {
            throw new IllegalStateException("Maximum number of bot instances reached: " + 
                    properties.getBot().getMaxInstances());
        }

        String botId = generateBotId();
        Bot bot = botFactory.createBot(difficulty, botId, playerId, gameId);
        
        activeBots.put(botId, bot);
        botStateManager.registerBot(bot);
        registrationService.registerBot(bot);

        return bot;
    }

    public void startBot(String botId) {
        Bot bot = activeBots.get(botId);
        if (bot != null) {
            bot.start();
            botStateManager.updateStatus(botId, BotStateManager.BotStatus.RUNNING);
            log.info("Bot started: {}", botId);
        } else {
            throw new IllegalArgumentException("Bot not found: " + botId);
        }
    }

    public void pauseBot(String botId) {
        Bot bot = activeBots.get(botId);
        if (bot != null) {
            bot.pause();
            botStateManager.updateStatus(botId, BotStateManager.BotStatus.PAUSED);
            log.info("Bot paused: {}", botId);
        }
    }

    public void resumeBot(String botId) {
        Bot bot = activeBots.get(botId);
        if (bot != null) {
            bot.resume();
            botStateManager.updateStatus(botId, BotStateManager.BotStatus.RUNNING);
            log.info("Bot resumed: {}", botId);
        }
    }

    public void stopBot(String botId) {
        Bot bot = activeBots.get(botId);
        if (bot != null) {
            bot.stop();
            botStateManager.updateStatus(botId, BotStateManager.BotStatus.STOPPED);
            log.info("Bot stopped: {}", botId);
        }
    }

    public void destroyBot(String botId) {
        Bot bot = activeBots.remove(botId);
        if (bot != null) {
            bot.stop();
            botStateManager.unregisterBot(botId);
            registrationService.unregisterBot(botId);
            log.info("Bot destroyed: {}", botId);
        }
    }

    public Bot getBot(String botId) {
        return activeBots.get(botId);
    }

    public Map<String, Bot> getAllActiveBots() {
        return new ConcurrentHashMap<>(activeBots);
    }

    public int getActiveBotCount() {
        return activeBots.size();
    }

    @Scheduled(fixedRateString = "${ai-bot.bot.cleanup-interval-ms:60000}")
    public void cleanupInactiveBots() {
        long maxInactivityMs = properties.getBot().getCleanupIntervalMs() * 2;
        botStateManager.cleanupInactiveBots(maxInactivityMs);
        
        activeBots.entrySet().removeIf(entry -> {
            String botId = entry.getKey();
            Bot bot = entry.getValue();
            if (!bot.isRunning() && !bot.isPaused()) {
                botStateManager.unregisterBot(botId);
                registrationService.unregisterBot(botId);
                log.info("Cleaned up bot: {}", botId);
                return true;
            }
            return false;
        });
    }

    @PreDestroy
    public void shutdownAllBots() {
        log.info("Shutting down all bots...");
        activeBots.keySet().forEach(this::destroyBot);
        log.info("All bots shut down");
    }

    private String generateBotId() {
        return "bot-" + UUID.randomUUID().toString().substring(0, 8);
    }
}

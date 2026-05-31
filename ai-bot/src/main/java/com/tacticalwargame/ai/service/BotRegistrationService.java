package com.tacticalwargame.ai.service;

import com.tacticalwargame.ai.bot.Bot;
import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.BotDifficulty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotRegistrationService {

    private final AIBotProperties properties;
    private final Map<String, Bot> registeredBots = new ConcurrentHashMap<>();
    private final Map<String, List<String>> gameBotMap = new ConcurrentHashMap<>();
    private final Map<String, List<String>> playerBotMap = new ConcurrentHashMap<>();

    public void registerBot(Bot bot) {
        registeredBots.put(bot.getBotId(), bot);
        
        gameBotMap.computeIfAbsent(bot.getGameId(), k -> Collections.synchronizedList(new ArrayList<>()))
                .add(bot.getBotId());
        
        playerBotMap.computeIfAbsent(bot.getPlayerId(), k -> Collections.synchronizedList(new ArrayList<>()))
                .add(bot.getBotId());

        log.info("Registered bot: {} for game: {}, player: {}", 
                bot.getBotId(), bot.getGameId(), bot.getPlayerId());
    }

    public void unregisterBot(String botId) {
        Bot bot = registeredBots.remove(botId);
        if (bot != null) {
            List<String> gameBots = gameBotMap.get(bot.getGameId());
            if (gameBots != null) {
                gameBots.remove(botId);
                if (gameBots.isEmpty()) {
                    gameBotMap.remove(bot.getGameId());
                }
            }

            List<String> playerBots = playerBotMap.get(bot.getPlayerId());
            if (playerBots != null) {
                playerBots.remove(botId);
                if (playerBots.isEmpty()) {
                    playerBotMap.remove(bot.getPlayerId());
                }
            }

            log.info("Unregistered bot: {}", botId);
        }
    }

    public Bot getBot(String botId) {
        return registeredBots.get(botId);
    }

    public List<Bot> getBotsForGame(String gameId) {
        List<String> botIds = gameBotMap.getOrDefault(gameId, Collections.emptyList());
        return botIds.stream()
                .map(registeredBots::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public List<Bot> getBotsForPlayer(String playerId) {
        List<String> botIds = playerBotMap.getOrDefault(playerId, Collections.emptyList());
        return botIds.stream()
                .map(registeredBots::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public List<Bot> getBotsByDifficulty(BotDifficulty difficulty) {
        return registeredBots.values().stream()
                .filter(bot -> bot.getDifficulty() == difficulty)
                .collect(Collectors.toList());
    }

    public List<Bot> getAllRegisteredBots() {
        return new ArrayList<>(registeredBots.values());
    }

    public int getRegisteredBotCount() {
        return registeredBots.size();
    }

    public int getGameBotCount(String gameId) {
        return gameBotMap.getOrDefault(gameId, Collections.emptyList()).size();
    }

    public int getPlayerBotCount(String playerId) {
        return playerBotMap.getOrDefault(playerId, Collections.emptyList()).size();
    }

    public boolean isBotRegistered(String botId) {
        return registeredBots.containsKey(botId);
    }

    public boolean canCreateMoreBots() {
        return registeredBots.size() < properties.getBot().getMaxInstances();
    }

    public Map<String, Integer> getDifficultyDistribution() {
        Map<String, Integer> distribution = new EnumMap<>(BotDifficulty.class);
        for (BotDifficulty difficulty : BotDifficulty.values()) {
            distribution.put(difficulty.name(), (int) registeredBots.values().stream()
                    .filter(b -> b.getDifficulty() == difficulty)
                    .count());
        }
        return distribution;
    }

    public Set<String> getActiveGameIds() {
        return new HashSet<>(gameBotMap.keySet());
    }

    public Set<String> getActivePlayerIds() {
        return new HashSet<>(playerBotMap.keySet());
    }
}

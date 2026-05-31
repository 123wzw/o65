package com.tacticalwargame.infrastructure.messaging;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PlayerSessionManager {

    private final Map<UUID, Set<String>> playerSessions = new ConcurrentHashMap<>();
    private final Map<String, UUID> sessionToPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> playerGames = new ConcurrentHashMap<>();

    public void registerSession(UUID playerId, String sessionId) {
        playerSessions.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet()).add(sessionId);
        sessionToPlayer.put(sessionId, playerId);
    }

    public void removeSession(String sessionId) {
        UUID playerId = sessionToPlayer.remove(sessionId);
        if (playerId != null) {
            Set<String> sessions = playerSessions.get(playerId);
            if (sessions != null) {
                sessions.remove(sessionId);
                if (sessions.isEmpty()) {
                    playerSessions.remove(playerId);
                    playerGames.remove(playerId);
                }
            }
        }
    }

    public Set<String> getSessionsForPlayer(UUID playerId) {
        return playerSessions.getOrDefault(playerId, Collections.emptySet());
    }

    public UUID getPlayerForSession(String sessionId) {
        return sessionToPlayer.get(sessionId);
    }

    public boolean isPlayerOnline(UUID playerId) {
        Set<String> sessions = playerSessions.get(playerId);
        return sessions != null && !sessions.isEmpty();
    }

    public void registerPlayerInGame(UUID playerId, UUID gameId) {
        playerGames.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet()).add(gameId);
    }

    public void removePlayerFromGame(UUID playerId, UUID gameId) {
        Set<UUID> games = playerGames.get(playerId);
        if (games != null) {
            games.remove(gameId);
            if (games.isEmpty()) {
                playerGames.remove(playerId);
            }
        }
    }

    public Set<UUID> getGamesForPlayer(UUID playerId) {
        return playerGames.getOrDefault(playerId, Collections.emptySet());
    }

    public Set<UUID> getAllOnlinePlayers() {
        return new HashSet<>(playerSessions.keySet());
    }

    public int getOnlinePlayerCount() {
        return playerSessions.size();
    }

    public void disconnectPlayer(UUID playerId) {
        Set<String> sessions = playerSessions.remove(playerId);
        if (sessions != null) {
            sessions.forEach(sessionToPlayer::remove);
        }
        playerGames.remove(playerId);
    }
}

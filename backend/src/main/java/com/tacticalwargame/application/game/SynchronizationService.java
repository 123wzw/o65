package com.tacticalwargame.application.game;

import com.tacticalwargame.application.combat.CombatEngine;
import com.tacticalwargame.domain.event.DomainEvent;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.infrastructure.messaging.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SynchronizationService {

    private final MessageService messageService;
    private final GameStateService gameStateService;

    @Autowired
    public SynchronizationService(MessageService messageService, GameStateService gameStateService) {
        this.messageService = messageService;
        this.gameStateService = gameStateService;
    }

    public void broadcastGameState(UUID gameId) {
        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            return;
        }

        GameStateMessage message = GameStateMessage.builder()
                .gameId(game.getId())
                .gameName(game.getGameName())
                .status(game.getStatus())
                .currentTurn(game.getCurrentTurn())
                .currentPlayerId(game.getCurrentPlayerId())
                .players(game.getPlayers())
                .units(game.getUnits())
                .weather(game.getCurrentWeather())
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(gameId, "/topic/game-state", message);
    }

    public void broadcastTurnStarted(Game game) {
        TurnEventMessage message = TurnEventMessage.builder()
                .gameId(game.getId())
                .eventType(TurnEventType.STARTED)
                .turnNumber(game.getCurrentTurn())
                .currentPlayerId(game.getCurrentPlayerId())
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(game.getId(), "/topic/turn-event", message);
        broadcastGameState(game.getId());
    }

    public void broadcastTurnEnded(Game game) {
        TurnEventMessage message = TurnEventMessage.builder()
                .gameId(game.getId())
                .eventType(TurnEventType.ENDED)
                .turnNumber(game.getCurrentTurn())
                .currentPlayerId(game.getCurrentPlayerId())
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(game.getId(), "/topic/turn-event", message);
    }

    public void broadcastCombatResult(UUID gameId, CombatEngine.CombatResult combatResult) {
        CombatEventMessage message = CombatEventMessage.builder()
                .gameId(gameId)
                .combatResult(combatResult)
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(gameId, "/topic/combat-event", message);
        broadcastGameState(gameId);
    }

    public void broadcastGameEvent(UUID gameId, DomainEvent event) {
        GameEventMessage message = GameEventMessage.builder()
                .gameId(gameId)
                .event(event)
                .eventType(event.getEventType())
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(gameId, "/topic/game-event", message);
    }

    public void sendGameEvents(UUID gameId, UUID playerId, List<DomainEvent> events) {
        GameEventMessage message = GameEventMessage.builder()
                .gameId(gameId)
                .events(events)
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.sendToPlayer(playerId, "/queue/game-events", message);
    }

    public void broadcastGameCreated(Game game) {
        GameStateMessage message = GameStateMessage.builder()
                .gameId(game.getId())
                .gameName(game.getGameName())
                .status(game.getStatus())
                .hostPlayerId(game.getHostPlayerId())
                .maxPlayers(game.getMaxPlayers())
                .players(game.getPlayers())
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcast("/topic/game-created", message);
    }

    public void broadcastPlayerJoined(Game game, UUID playerId) {
        PlayerEventMessage message = PlayerEventMessage.builder()
                .gameId(game.getId())
                .eventType(PlayerEventType.JOINED)
                .playerId(playerId)
                .playerInfo(game.getPlayers().get(playerId))
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(game.getId(), "/topic/player-event", message);
        broadcastGameState(game.getId());
    }

    public void broadcastGameStarted(Game game) {
        GameStateMessage message = GameStateMessage.builder()
                .gameId(game.getId())
                .status(Game.GameStatus.IN_PROGRESS)
                .currentTurn(game.getCurrentTurn())
                .currentPlayerId(game.getCurrentPlayerId())
                .units(game.getUnits())
                .timestamp(System.currentTimeMillis())
                .build();

        messageService.broadcastToGame(game.getId(), "/topic/game-started", message);
        broadcastGameState(game.getId());
    }

    public enum TurnEventType {
        STARTED,
        ENDED,
        TIME_WARNING,
        TIMEOUT
    }

    public enum PlayerEventType {
        JOINED,
        LEFT,
        READY,
        DISCONNECTED
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GameStateMessage {
        private UUID gameId;
        private String gameName;
        private Game.GameStatus status;
        private int currentTurn;
        private UUID currentPlayerId;
        private UUID hostPlayerId;
        private int maxPlayers;
        private java.util.Map<UUID, Game.PlayerInfo> players;
        private java.util.Map<UUID, com.tacticalwargame.domain.model.Unit> units;
        private com.tacticalwargame.domain.model.Weather weather;
        private long timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TurnEventMessage {
        private UUID gameId;
        private TurnEventType eventType;
        private int turnNumber;
        private UUID currentPlayerId;
        private long timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CombatEventMessage {
        private UUID gameId;
        private CombatEngine.CombatResult combatResult;
        private long timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class GameEventMessage {
        private UUID gameId;
        private DomainEvent event;
        private List<DomainEvent> events;
        private String eventType;
        private long timestamp;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PlayerEventMessage {
        private UUID gameId;
        private PlayerEventType eventType;
        private UUID playerId;
        private Game.PlayerInfo playerInfo;
        private long timestamp;
    }
}

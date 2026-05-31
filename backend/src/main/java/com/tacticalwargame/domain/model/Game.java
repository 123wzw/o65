package com.tacticalwargame.domain.model;

import com.tacticalwargame.domain.aggregate.AbstractAggregateRoot;
import com.tacticalwargame.domain.annotation.Aggregate;
import com.tacticalwargame.domain.annotation.EventHandler;
import com.tacticalwargame.domain.event.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.*;
import java.util.stream.Collectors;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Aggregate("game")
public class Game extends AbstractAggregateRoot {

    private String gameName;
    private UUID hostPlayerId;
    private int maxPlayers;
    private GameStatus status;
    private int currentTurn;
    private UUID currentPlayerId;
    private List<UUID> playerOrder;
    private Map<UUID, PlayerInfo> players;
    private GameMap gameMap;
    private Weather currentWeather;
    private Map<UUID, Unit> units;
    private int mapWidth;
    private int mapHeight;

    public enum GameStatus {
        WAITING,
        IN_PROGRESS,
        PAUSED,
        FINISHED
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlayerInfo {
        private UUID playerId;
        private String playerName;
        private int team;
        private boolean isReady;
    }

    public static Game create(String gameName, UUID hostPlayerId, String hostPlayerName,
                              int maxPlayers, int mapWidth, int mapHeight) {
        Game game = new Game();
        UUID gameId = UUID.randomUUID();

        GameCreatedEvent event = new GameCreatedEvent(
                gameId,
                1L,
                gameId,
                gameName,
                hostPlayerId,
                maxPlayers,
                mapWidth,
                mapHeight
        );
        game.apply(event);

        PlayerJoinedEvent joinEvent = new PlayerJoinedEvent(
                gameId,
                2L,
                gameId,
                hostPlayerId,
                hostPlayerName,
                1
        );
        game.apply(joinEvent);

        return game;
    }

    public void joinPlayer(UUID playerId, String playerName, int team) {
        if (status != GameStatus.WAITING) {
            throw new IllegalStateException("Cannot join game that is not in WAITING status");
        }
        if (players.size() >= maxPlayers) {
            throw new IllegalStateException("Game is full");
        }
        if (players.containsKey(playerId)) {
            throw new IllegalStateException("Player already joined");
        }

        PlayerJoinedEvent event = new PlayerJoinedEvent(
                this.id,
                this.version + 1,
                this.id,
                playerId,
                playerName,
                team
        );
        apply(event);
    }

    public void startGame() {
        if (status != GameStatus.WAITING) {
            throw new IllegalStateException("Game must be in WAITING status to start");
        }
        if (players.size() < 2) {
            throw new IllegalStateException("At least 2 players required to start");
        }

        GameStartedEvent startEvent = new GameStartedEvent(
                this.id,
                this.version + 1,
                this.id
        );
        apply(startEvent);

        initializeUnits();

        UUID firstPlayer = playerOrder.get(0);
        TurnStartedEvent turnEvent = new TurnStartedEvent(
                this.id,
                this.version + 1,
                this.id,
                1,
                firstPlayer
        );
        apply(turnEvent);
    }

    public void endTurn() {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("Game is not in progress");
        }

        TurnEndedEvent endEvent = new TurnEndedEvent(
                this.id,
                this.version + 1,
                this.id,
                currentTurn,
                currentPlayerId
        );
        apply(endEvent);

        int currentPlayerIndex = playerOrder.indexOf(currentPlayerId);
        int nextPlayerIndex = (currentPlayerIndex + 1) % playerOrder.size();

        if (nextPlayerIndex == 0) {
            currentTurn++;
            updateWeather();
        }

        UUID nextPlayer = playerOrder.get(nextPlayerIndex);
        TurnStartedEvent startEvent = new TurnStartedEvent(
                this.id,
                this.version + 1,
                this.id,
                currentTurn,
                nextPlayer
        );
        apply(startEvent);
    }

    private void initializeUnits() {
        int unitCounter = 0;
        for (Map.Entry<UUID, PlayerInfo> entry : players.entrySet()) {
            UUID playerId = entry.getKey();
            int team = entry.getValue().getTeam();

            int startX = team == 1 ? 1 : mapWidth - 2;
            int[] yPositions = {mapHeight / 3, mapHeight / 2, 2 * mapHeight / 3};

            for (int i = 0; i < 3; i++) {
                Position position = new Position(startX, yPositions[i % yPositions.length]);
                Unit unit = createUnitForPlayer(playerId, unitCounter++, position);
                units.put(unit.getId(), unit);
            }
        }
    }

    private Unit createUnitForPlayer(UUID playerId, int unitIndex, Position position) {
        Unit.UnitType[] types = Unit.UnitType.values();
        Unit.UnitType type = types[unitIndex % types.length];

        Unit unit = new Unit();
        UnitCreatedEvent event = new UnitCreatedEvent(
                UUID.randomUUID(),
                1L,
                this.id,
                "Unit-" + unitIndex,
                type,
                position,
                100,
                100,
                getAttackForType(type),
                getDefenseForType(type),
                getMoveRangeForType(type),
                getAttackRangeForType(type),
                playerId
        );
        unit.apply(event);
        return unit;
    }

    private int getAttackForType(Unit.UnitType type) {
        switch (type) {
            case INFANTRY: return 25;
            case TANK: return 50;
            case ARTILLERY: return 70;
            case RECON: return 20;
            case AIR_SUPPORT: return 60;
            default: return 0;
        }
    }

    private int getDefenseForType(Unit.UnitType type) {
        switch (type) {
            case INFANTRY: return 15;
            case TANK: return 40;
            case ARTILLERY: return 10;
            case RECON: return 10;
            case AIR_SUPPORT: return 20;
            default: return 0;
        }
    }

    private int getMoveRangeForType(Unit.UnitType type) {
        switch (type) {
            case INFANTRY: return 3;
            case TANK: return 5;
            case ARTILLERY: return 2;
            case RECON: return 6;
            case AIR_SUPPORT: return 8;
            default: return 0;
        }
    }

    private int getAttackRangeForType(Unit.UnitType type) {
        switch (type) {
            case INFANTRY: return 1;
            case TANK: return 3;
            case ARTILLERY: return 6;
            case RECON: return 2;
            case AIR_SUPPORT: return 4;
            default: return 0;
        }
    }

    private void updateWeather() {
        currentWeather.decrementTurn();
        if (currentWeather.isExpired()) {
            Weather.WeatherType[] types = Weather.WeatherType.values();
            Weather.WeatherType newType = types[new Random().nextInt(types.length)];

            WeatherChangedEvent event = new WeatherChangedEvent(
                    this.id,
                    this.version + 1,
                    this.id,
                    currentWeather.getType(),
                    newType
            );
            apply(event);
        }
    }

    public Unit getUnit(UUID unitId) {
        return units.get(unitId);
    }

    public List<Unit> getUnitsForPlayer(UUID playerId) {
        return units.values().stream()
                .filter(unit -> unit.getOwnerId().equals(playerId))
                .collect(Collectors.toList());
    }

    @EventHandler
    private void handle(GameCreatedEvent event) {
        this.id = event.getAggregateId();
        this.gameName = event.getGameName();
        this.hostPlayerId = event.getHostPlayerId();
        this.maxPlayers = event.getMaxPlayers();
        this.status = GameStatus.WAITING;
        this.currentTurn = 0;
        this.playerOrder = new ArrayList<>();
        this.players = new HashMap<>();
        this.units = new HashMap<>();
        this.mapWidth = event.getMapWidth();
        this.mapHeight = event.getMapHeight();
        this.gameMap = new GameMap(event.getMapWidth(), event.getMapHeight());
        this.currentWeather = Weather.createClear();
        incrementVersion();
    }

    @EventHandler
    private void handle(PlayerJoinedEvent event) {
        PlayerInfo playerInfo = PlayerInfo.builder()
                .playerId(event.getPlayerId())
                .playerName(event.getPlayerName())
                .team(event.getTeam())
                .isReady(false)
                .build();
        this.players.put(event.getPlayerId(), playerInfo);
        this.playerOrder.add(event.getPlayerId());
        incrementVersion();
    }

    @EventHandler
    private void handle(GameStartedEvent event) {
        this.status = GameStatus.IN_PROGRESS;
        this.currentTurn = 1;
        incrementVersion();
    }

    @EventHandler
    private void handle(TurnStartedEvent event) {
        this.currentTurn = event.getTurnNumber();
        this.currentPlayerId = event.getCurrentPlayerId();
        this.units.values().stream()
                .filter(u -> u.getOwnerId().equals(event.getCurrentPlayerId()))
                .forEach(Unit::resetTurnActions);
        incrementVersion();
    }

    @EventHandler
    private void handle(TurnEndedEvent event) {
        incrementVersion();
    }

    @EventHandler
    private void handle(WeatherChangedEvent event) {
        switch (event.getNewWeather()) {
            case CLEAR: this.currentWeather = Weather.createClear(); break;
            case RAIN: this.currentWeather = Weather.createRain(); break;
            case STORM: this.currentWeather = Weather.createStorm(); break;
            case FOG: this.currentWeather = Weather.createFog(); break;
            case SNOW: this.currentWeather = Weather.createSnow(); break;
            case HEAT_WAVE: this.currentWeather = Weather.createHeatWave(); break;
            default: this.currentWeather = Weather.createClear(); break;
        }
        incrementVersion();
    }
}

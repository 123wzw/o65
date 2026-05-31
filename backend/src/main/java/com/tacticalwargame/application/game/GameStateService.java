package com.tacticalwargame.application.game;

import com.tacticalwargame.domain.event.DomainEvent;
import com.tacticalwargame.domain.event.EventStore;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.domain.repository.EventSourcingRepository;
import com.tacticalwargame.infrastructure.snapshot.RedisSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameStateService {

    private final EventSourcingRepository<Game> gameRepository;
    private final EventStore eventStore;
    private final RedisSnapshotService snapshotService;
    private final Map<UUID, Game> gameCache = new ConcurrentHashMap<>();
    private final Map<UUID, LocalDateTime> lastSnapshotTime = new ConcurrentHashMap<>();
    private final Map<UUID, Long> eventCountSinceSnapshot = new ConcurrentHashMap<>();

    @Autowired
    public GameStateService(EventSourcingRepository<Game> gameRepository,
                            EventStore eventStore,
                            RedisSnapshotService snapshotService) {
        this.gameRepository = gameRepository;
        this.eventStore = eventStore;
        this.snapshotService = snapshotService;
    }

    public Game getGame(UUID gameId) {
        Game cachedGame = gameCache.get(gameId);
        if (cachedGame != null) {
            return cachedGame;
        }

        Game game = loadGameFromStore(gameId);
        if (game != null) {
            gameCache.put(gameId, game);
        }
        return game;
    }

    private Game loadGameFromStore(UUID gameId) {
        Game snapshot = snapshotService.loadSnapshot(gameId, Game.class);
        Long snapshotVersion = snapshot != null ? snapshot.getVersion() : 0L;

        Game game = snapshot != null ? snapshot : new Game();
        game.setId(gameId);

        List<DomainEvent> events = eventStore.getEventsForAggregate(gameId, snapshotVersion);
        if (events.isEmpty() && snapshot == null) {
            return null;
        }

        game.loadFromHistory(events);
        game.setVersion(snapshotVersion + events.size());

        return game;
    }

    public void saveGame(Game game) {
        gameRepository.save(game);
        gameCache.put(game.getId(), game);

        Long count = eventCountSinceSnapshot.merge(game.getId(), (long) game.getUncommittedEvents().size(), Long::sum);
        checkAndCreateSnapshot(game, count);
    }

    private void checkAndCreateSnapshot(Game game, Long eventCount) {
        int threshold = 50;
        if (eventCount >= threshold) {
            createSnapshot(game);
            eventCountSinceSnapshot.put(game.getId(), 0L);
            lastSnapshotTime.put(game.getId(), LocalDateTime.now());
        }
    }

    public void createSnapshot(Game game) {
        snapshotService.saveSnapshot(game.getId(), game, game.getVersion());
    }

    public void createTimedSnapshots() {
        int intervalMinutes = 10;
        LocalDateTime now = LocalDateTime.now();

        gameCache.forEach((gameId, game) -> {
            LocalDateTime lastSnapshot = lastSnapshotTime.get(gameId);
            if (lastSnapshot == null ||
                    java.time.Duration.between(lastSnapshot, now).toMinutes() >= intervalMinutes) {
                createSnapshot(game);
                lastSnapshotTime.put(gameId, now);
                eventCountSinceSnapshot.put(gameId, 0L);
            }
        });
    }

    public Game createGame(String gameName, UUID hostPlayerId, String hostPlayerName,
                           int maxPlayers, int mapWidth, int mapHeight) {
        Game game = Game.create(gameName, hostPlayerId, hostPlayerName, maxPlayers, mapWidth, mapHeight);
        saveGame(game);
        return game;
    }

    public Game joinGame(UUID gameId, UUID playerId, String playerName, int team) {
        Game game = getGame(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game not found");
        }
        game.joinPlayer(playerId, playerName, team);
        saveGame(game);
        return game;
    }

    public Game startGame(UUID gameId) {
        Game game = getGame(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Game not found");
        }
        game.startGame();
        saveGame(game);
        return game;
    }

    public void evictFromCache(UUID gameId) {
        gameCache.remove(gameId);
    }

    public void refreshGame(UUID gameId) {
        evictFromCache(gameId);
        getGame(gameId);
    }

    public boolean gameExists(UUID gameId) {
        return gameCache.containsKey(gameId) || gameRepository.exists(gameId);
    }

    public List<DomainEvent> getGameEvents(UUID gameId) {
        return eventStore.getEventsForGame(gameId);
    }

    public List<DomainEvent> getGameEvents(UUID gameId, Long fromSequence) {
        return eventStore.getEventsForGame(gameId, fromSequence);
    }
}

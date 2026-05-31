package com.tacticalwargame.replay.state;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalwargame.replay.event.EventDeserializer;
import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayStateSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class StateRebuilder {

    private final ObjectMapper objectMapper;
    private final EventDeserializer eventDeserializer;
    private final SnapshotManager snapshotManager;
    private final IncrementalStateUpdater incrementalStateUpdater;

    private final Map<String, GameState> stateCache = new ConcurrentHashMap<>();

    public GameState rebuildState(String gameId, int targetEventSequence) {
        log.debug("Rebuilding state for game: {}, target sequence: {}", gameId, targetEventSequence);

        ReplayStateSnapshot nearestSnapshot = snapshotManager.findNearestSnapshotBefore(
                gameId, targetEventSequence);

        GameState state;
        int startSequence;

        if (nearestSnapshot != null) {
            log.debug("Found snapshot at sequence: {}, using as base", nearestSnapshot.getEventSequence());
            state = deserializeSnapshot(nearestSnapshot);
            startSequence = nearestSnapshot.getEventSequence() + 1;
        } else {
            log.debug("No snapshot found, rebuilding from scratch");
            state = new GameState(gameId);
            startSequence = 0;
        }

        if (startSequence <= targetEventSequence) {
            List<ReplayEvent> events = snapshotManager.getEventsInRange(
                    gameId, startSequence, targetEventSequence);

            for (ReplayEvent event : events) {
                applyEvent(state, event);
            }
        }

        stateCache.put(gameId + ":" + targetEventSequence, state);
        return state;
    }

    public GameState rebuildStateAtTime(String gameId, long targetTimeMs) {
        List<ReplayEvent> events = snapshotManager.getEventsUpToTime(gameId, targetTimeMs);
        if (events.isEmpty()) {
            return new GameState(gameId);
        }

        return rebuildState(gameId, events.get(events.size() - 1).getEventSequence());
    }

    public GameState rebuildStateAtRound(String gameId, int roundNumber) {
        List<ReplayEvent> events = snapshotManager.getEventsUpToRound(gameId, roundNumber);
        if (events.isEmpty()) {
            return new GameState(gameId);
        }

        return rebuildState(gameId, events.get(events.size() - 1).getEventSequence());
    }

    public GameState reverseState(GameState currentState, int fromSequence, int toSequence) {
        log.debug("Reversing state from sequence: {} to: {}", fromSequence, toSequence);

        List<ReplayEvent> events = snapshotManager.getEventsInRange(
                currentState.getGameId(), toSequence + 1, fromSequence);

        GameState reversedState = currentState.copy();
        for (int i = events.size() - 1; i >= 0; i--) {
            reverseEvent(reversedState, events.get(i));
        }

        return reversedState;
    }

    private void applyEvent(GameState state, ReplayEvent event) {
        incrementalStateUpdater.applyEvent(state, event);
    }

    private void reverseEvent(GameState state, ReplayEvent event) {
        incrementalStateUpdater.reverseEvent(state, event);
    }

    private GameState deserializeSnapshot(ReplayStateSnapshot snapshot) {
        try {
            GameState state = objectMapper.readValue(snapshot.getSerializedState(), GameState.class);
            state.setValid(true);
            state.setLastUpdateSequence(snapshot.getEventSequence());
            state.setLastUpdateTime(snapshot.getSnapshotTimestamp());
            return state;
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize snapshot for game: {}", snapshot.getGameId(), e);
            return new GameState(snapshot.getGameId());
        }
    }

    public void clearCache(String gameId) {
        stateCache.keySet().removeIf(key -> key.startsWith(gameId + ":"));
    }

    public void clearAllCache() {
        stateCache.clear();
    }

    public static class GameState {
        private String gameId;
        private int lastUpdateSequence;
        private java.time.LocalDateTime lastUpdateTime;
        private boolean valid;
        private Map<String, Object> data;
        private Map<String, Object> units;
        private Map<String, Object> territories;
        private Map<String, Object> players;
        private Map<String, Object> resources;
        private int currentRound;
        private long currentTimeMs;

        public GameState() {
            this.data = new HashMap<>();
            this.units = new HashMap<>();
            this.territories = new HashMap<>();
            this.players = new HashMap<>();
            this.resources = new HashMap<>();
        }

        public GameState(String gameId) {
            this();
            this.gameId = gameId;
        }

        public GameState copy() {
            GameState copy = new GameState(this.gameId);
            copy.lastUpdateSequence = this.lastUpdateSequence;
            copy.lastUpdateTime = this.lastUpdateTime;
            copy.valid = this.valid;
            copy.currentRound = this.currentRound;
            copy.currentTimeMs = this.currentTimeMs;
            copy.data = new HashMap<>(this.data);
            copy.units = new HashMap<>(this.units);
            copy.territories = new HashMap<>(this.territories);
            copy.players = new HashMap<>(this.players);
            copy.resources = new HashMap<>(this.resources);
            return copy;
        }

        public String getGameId() {
            return gameId;
        }

        public void setGameId(String gameId) {
            this.gameId = gameId;
        }

        public int getLastUpdateSequence() {
            return lastUpdateSequence;
        }

        public void setLastUpdateSequence(int lastUpdateSequence) {
            this.lastUpdateSequence = lastUpdateSequence;
        }

        public java.time.LocalDateTime getLastUpdateTime() {
            return lastUpdateTime;
        }

        public void setLastUpdateTime(java.time.LocalDateTime lastUpdateTime) {
            this.lastUpdateTime = lastUpdateTime;
        }

        public boolean isValid() {
            return valid;
        }

        public void setValid(boolean valid) {
            this.valid = valid;
        }

        public Map<String, Object> getData() {
            return data;
        }

        public void setData(Map<String, Object> data) {
            this.data = data;
        }

        public Map<String, Object> getUnits() {
            return units;
        }

        public void setUnits(Map<String, Object> units) {
            this.units = units;
        }

        public Map<String, Object> getTerritories() {
            return territories;
        }

        public void setTerritories(Map<String, Object> territories) {
            this.territories = territories;
        }

        public Map<String, Object> getPlayers() {
            return players;
        }

        public void setPlayers(Map<String, Object> players) {
            this.players = players;
        }

        public Map<String, Object> getResources() {
            return resources;
        }

        public void setResources(Map<String, Object> resources) {
            this.resources = resources;
        }

        public int getCurrentRound() {
            return currentRound;
        }

        public void setCurrentRound(int currentRound) {
            this.currentRound = currentRound;
        }

        public long getCurrentTimeMs() {
            return currentTimeMs;
        }

        public void setCurrentTimeMs(long currentTimeMs) {
            this.currentTimeMs = currentTimeMs;
        }
    }
}

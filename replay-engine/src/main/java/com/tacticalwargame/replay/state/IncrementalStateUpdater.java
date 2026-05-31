package com.tacticalwargame.replay.state;

import com.tacticalwargame.replay.event.EventDeserializer;
import com.tacticalwargame.replay.model.ReplayEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

@Slf4j
@Component
@RequiredArgsConstructor
public class IncrementalStateUpdater {

    private final EventDeserializer eventDeserializer;

    private final Map<String, Stack<StateChange>> changeHistory = new HashMap<>();

    public void applyEvent(StateRebuilder.GameState state, ReplayEvent event) {
        Map<String, Object> payload = eventDeserializer.deserializeToMap(event);
        Map<String, Object> metadata = eventDeserializer.deserializeMetadata(event);

        StateChange change = new StateChange(event.getEventId(), event.getEventType());
        change.setPreviousState(captureStateSnapshot(state));

        try {
            switch (event.getEventType()) {
                case "UNIT_CREATED":
                    handleUnitCreated(state, payload, change);
                    break;
                case "UNIT_MOVED":
                    handleUnitMoved(state, payload, change);
                    break;
                case "UNIT_KILLED":
                    handleUnitKilled(state, payload, change);
                    break;
                case "UNIT_ATTACKED":
                    handleUnitAttacked(state, payload, change);
                    break;
                case "TERRITORY_CAPTURED":
                    handleTerritoryCaptured(state, payload, change);
                    break;
                case "RESOURCE_GAINED":
                    handleResourceGained(state, payload, change);
                    break;
                case "RESOURCE_SPENT":
                    handleResourceSpent(state, payload, change);
                    break;
                case "RESEARCH_COMPLETED":
                    handleResearchCompleted(state, payload, change);
                    break;
                case "BUILDING_CONSTRUCTED":
                    handleBuildingConstructed(state, payload, change);
                    break;
                case "OBJECTIVE_COMPLETED":
                    handleObjectiveCompleted(state, payload, change);
                    break;
                case "ROUND_STARTED":
                    handleRoundStarted(state, payload, change);
                    break;
                case "ROUND_ENDED":
                    handleRoundEnded(state, payload, change);
                    break;
                case "VICTORY_DECLARED":
                    handleVictoryDeclared(state, payload, change);
                    break;
                case "PLAYER_JOINED":
                    handlePlayerJoined(state, payload, change);
                    break;
                case "PLAYER_LEFT":
                    handlePlayerLeft(state, payload, change);
                    break;
                default:
                    handleGenericEvent(state, event, payload, change);
            }

            state.setLastUpdateSequence(event.getEventSequence());
            state.setLastUpdateTime(LocalDateTime.now());
            state.setCurrentTimeMs(event.getRelativeTimeMs());
            state.setCurrentRound(event.getRoundNumber());

            saveChangeHistory(state.getGameId(), change);

        } catch (Exception e) {
            log.error("Failed to apply event: {} type: {}", event.getEventId(), event.getEventType(), e);
            state.setValid(false);
        }
    }

    public void reverseEvent(StateRebuilder.GameState state, ReplayEvent event) {
        String key = state.getGameId() + ":" + event.getEventSequence();
        Stack<StateChange> history = changeHistory.get(state.getGameId());

        if (history != null && !history.isEmpty()) {
            StateChange lastChange = history.pop();
            if (lastChange.getEventId().equals(event.getEventId())) {
                restoreStateFromSnapshot(state, lastChange.getPreviousState());
                return;
            }
        }

        log.warn("No change history found for event: {}, performing heuristic reverse", event.getEventId());
        heuristicReverse(state, event);
    }

    private Map<String, Object> captureStateSnapshot(StateRebuilder.GameState state) {
        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("currentRound", state.getCurrentRound());
        snapshot.put("currentTimeMs", state.getCurrentTimeMs());
        snapshot.put("units", new HashMap<>(state.getUnits()));
        snapshot.put("territories", new HashMap<>(state.getTerritories()));
        snapshot.put("players", new HashMap<>(state.getPlayers()));
        snapshot.put("resources", new HashMap<>(state.getResources()));
        snapshot.put("data", new HashMap<>(state.getData()));
        return snapshot;
    }

    @SuppressWarnings("unchecked")
    private void restoreStateFromSnapshot(StateRebuilder.GameState state, Map<String, Object> snapshot) {
        state.setCurrentRound((int) snapshot.getOrDefault("currentRound", 0));
        state.setCurrentTimeMs((long) snapshot.getOrDefault("currentTimeMs", 0L));
        state.setUnits(new HashMap<>((Map<String, Object>) snapshot.getOrDefault("units", new HashMap<>())));
        state.setTerritories(new HashMap<>((Map<String, Object>) snapshot.getOrDefault("territories", new HashMap<>())));
        state.setPlayers(new HashMap<>((Map<String, Object>) snapshot.getOrDefault("players", new HashMap<>())));
        state.setResources(new HashMap<>((Map<String, Object>) snapshot.getOrDefault("resources", new HashMap<>())));
        state.setData(new HashMap<>((Map<String, Object>) snapshot.getOrDefault("data", new HashMap<>())));
    }

    private void handleUnitCreated(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String unitId = (String) payload.get("unitId");
        if (unitId != null) {
            state.getUnits().put(unitId, payload);
            change.addChangedField("units." + unitId, null, payload);
        }
    }

    private void handleUnitMoved(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String unitId = (String) payload.get("unitId");
        if (unitId != null) {
            Map<String, Object> unit = (Map<String, Object>) state.getUnits().get(unitId);
            if (unit != null) {
                Object oldPosition = unit.get("position");
                Object newPosition = payload.get("newPosition");
                unit.put("position", newPosition);
                change.addChangedField("units." + unitId + ".position", oldPosition, newPosition);
            }
        }
    }

    private void handleUnitKilled(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String unitId = (String) payload.get("unitId");
        if (unitId != null) {
            Object previousUnit = state.getUnits().remove(unitId);
            change.addChangedField("units." + unitId, previousUnit, null);
        }
    }

    private void handleUnitAttacked(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String targetUnitId = (String) payload.get("targetUnitId");
        if (targetUnitId != null) {
            Map<String, Object> targetUnit = (Map<String, Object>) state.getUnits().get(targetUnitId);
            if (targetUnit != null) {
                Object oldHealth = targetUnit.get("health");
                Object newHealth = payload.get("targetHealthAfter");
                targetUnit.put("health", newHealth);
                change.addChangedField("units." + targetUnitId + ".health", oldHealth, newHealth);
            }
        }
    }

    private void handleTerritoryCaptured(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String territoryId = (String) payload.get("territoryId");
        String newOwnerId = (String) payload.get("newOwnerId");
        if (territoryId != null) {
            Map<String, Object> territory = (Map<String, Object>) state.getTerritories().get(territoryId);
            if (territory == null) {
                territory = new HashMap<>();
                state.getTerritories().put(territoryId, territory);
            }
            Object oldOwner = territory.get("ownerId");
            territory.put("ownerId", newOwnerId);
            change.addChangedField("territories." + territoryId + ".ownerId", oldOwner, newOwnerId);
        }
    }

    private void handleResourceGained(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String playerId = (String) payload.get("playerId");
        String resourceType = (String) payload.get("resourceType");
        Number amount = (Number) payload.get("amount");

        if (playerId != null && resourceType != null && amount != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> playerResources = (Map<String, Object>) state.getResources().get(playerId);
            if (playerResources == null) {
                playerResources = new HashMap<>();
                state.getResources().put(playerId, playerResources);
            }

            Number oldAmount = (Number) playerResources.getOrDefault(resourceType, 0);
            Number newAmount = oldAmount.doubleValue() + amount.doubleValue();
            playerResources.put(resourceType, newAmount);
            change.addChangedField("resources." + playerId + "." + resourceType, oldAmount, newAmount);
        }
    }

    private void handleResourceSpent(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String playerId = (String) payload.get("playerId");
        String resourceType = (String) payload.get("resourceType");
        Number amount = (Number) payload.get("amount");

        if (playerId != null && resourceType != null && amount != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> playerResources = (Map<String, Object>) state.getResources().get(playerId);
            if (playerResources != null) {
                Number oldAmount = (Number) playerResources.getOrDefault(resourceType, 0);
                Number newAmount = Math.max(0, oldAmount.doubleValue() - amount.doubleValue());
                playerResources.put(resourceType, newAmount);
                change.addChangedField("resources." + playerId + "." + resourceType, oldAmount, newAmount);
            }
        }
    }

    private void handleResearchCompleted(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String playerId = (String) payload.get("playerId");
        String researchId = (String) payload.get("researchId");

        if (playerId != null && researchId != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> player = (Map<String, Object>) state.getPlayers().get(playerId);
            if (player == null) {
                player = new HashMap<>();
                state.getPlayers().put(playerId, player);
            }

            @SuppressWarnings("unchecked")
            java.util.List<String> completedResearch = (java.util.List<String>) player.get("completedResearch");
            if (completedResearch == null) {
                completedResearch = new java.util.ArrayList<>();
                player.put("completedResearch", completedResearch);
            }
            completedResearch.add(researchId);
            change.addChangedField("players." + playerId + ".completedResearch", null, researchId);
        }
    }

    private void handleBuildingConstructed(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String buildingId = (String) payload.get("buildingId");
        if (buildingId != null) {
            state.getData().put("building:" + buildingId, payload);
            change.addChangedField("data.building:" + buildingId, null, payload);
        }
    }

    private void handleObjectiveCompleted(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String objectiveId = (String) payload.get("objectiveId");
        if (objectiveId != null) {
            state.getData().put("objective:" + objectiveId, payload);
            change.addChangedField("data.objective:" + objectiveId, null, payload);
        }
    }

    private void handleRoundStarted(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        int roundNumber = payload.get("roundNumber") != null ?
                ((Number) payload.get("roundNumber")).intValue() : state.getCurrentRound() + 1;
        state.setCurrentRound(roundNumber);
        change.addChangedField("currentRound", state.getCurrentRound(), roundNumber);
    }

    private void handleRoundEnded(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        state.getData().put("roundEnded:" + state.getCurrentRound(), true);
        change.addChangedField("data.roundEnded:" + state.getCurrentRound(), null, true);
    }

    private void handleVictoryDeclared(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String winnerId = (String) payload.get("winnerId");
        state.getData().put("winner", winnerId);
        state.getData().put("gameEnded", true);
        change.addChangedField("data.winner", null, winnerId);
        change.addChangedField("data.gameEnded", null, true);
    }

    private void handlePlayerJoined(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String playerId = (String) payload.get("playerId");
        if (playerId != null) {
            Map<String, Object> player = new HashMap<>(payload);
            player.remove("playerId");
            state.getPlayers().put(playerId, player);
            change.addChangedField("players." + playerId, null, player);
        }
    }

    private void handlePlayerLeft(StateRebuilder.GameState state, Map<String, Object> payload, StateChange change) {
        String playerId = (String) payload.get("playerId");
        if (playerId != null) {
            Object previousPlayer = state.getPlayers().remove(playerId);
            change.addChangedField("players." + playerId, previousPlayer, null);
        }
    }

    private void handleGenericEvent(StateRebuilder.GameState state, ReplayEvent event,
                                    Map<String, Object> payload, StateChange change) {
        String key = "event:" + event.getEventType() + ":" + event.getEventId();
        state.getData().put(key, payload);
        change.addChangedField(key, null, payload);
    }

    private void heuristicReverse(StateRebuilder.GameState state, ReplayEvent event) {
        Map<String, Object> payload = eventDeserializer.deserializeToMap(event);

        switch (event.getEventType()) {
            case "UNIT_CREATED":
                String unitId = (String) payload.get("unitId");
                if (unitId != null) {
                    state.getUnits().remove(unitId);
                }
                break;
            case "UNIT_KILLED":
                unitId = (String) payload.get("unitId");
                if (unitId != null) {
                    state.getUnits().put(unitId, payload);
                }
                break;
            case "RESOURCE_GAINED":
                handleResourceSpent(state, payload, new StateChange(event.getEventId(), event.getEventType()));
                break;
            case "RESOURCE_SPENT":
                handleResourceGained(state, payload, new StateChange(event.getEventId(), event.getEventType()));
                break;
            default:
                log.debug("No heuristic reverse for event type: {}", event.getEventType());
        }

        state.setLastUpdateSequence(event.getEventSequence() - 1);
    }

    private void saveChangeHistory(String gameId, StateChange change) {
        changeHistory.computeIfAbsent(gameId, k -> new Stack<>()).push(change);
    }

    public void clearChangeHistory(String gameId) {
        changeHistory.remove(gameId);
    }

    public void clearAllChangeHistory() {
        changeHistory.clear();
    }

    public static class StateChange {
        private final String eventId;
        private final String eventType;
        private final Map<String, FieldChange> changedFields;
        private Map<String, Object> previousState;

        public StateChange(String eventId, String eventType) {
            this.eventId = eventId;
            this.eventType = eventType;
            this.changedFields = new HashMap<>();
        }

        public void addChangedField(String field, Object oldValue, Object newValue) {
            changedFields.put(field, new FieldChange(oldValue, newValue));
        }

        public String getEventId() {
            return eventId;
        }

        public String getEventType() {
            return eventType;
        }

        public Map<String, FieldChange> getChangedFields() {
            return changedFields;
        }

        public Map<String, Object> getPreviousState() {
            return previousState;
        }

        public void setPreviousState(Map<String, Object> previousState) {
            this.previousState = previousState;
        }

        public static class FieldChange {
            private final Object oldValue;
            private final Object newValue;

            public FieldChange(Object oldValue, Object newValue) {
                this.oldValue = oldValue;
                this.newValue = newValue;
            }

            public Object getOldValue() {
                return oldValue;
            }

            public Object getNewValue() {
                return newValue;
            }
        }
    }
}

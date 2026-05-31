package com.tacticalwargame.replay.repository;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReplayIndexService {

    private final ReplayRepository replayRepository;
    private final ReplayEngineProperties properties;

    @Transactional
    public ReplayIndex createIndex(ReplayEvent event) {
        ReplayIndex index = ReplayIndex.builder()
                .gameId(event.getGameId())
                .eventId(event.getEventId())
                .eventType(event.getEventType())
                .eventTimestamp(event.getEventTimestamp())
                .relativeTimeMs(event.getRelativeTimeMs())
                .roundNumber(event.getRoundNumber())
                .playerId(event.getPlayerId())
                .eventSequence(event.getEventSequence())
                .isKeyEvent(isKeyEventType(event.getEventType()))
                .keyEventDescription(event.getKeyEventDescription())
                .build();

        return replayRepository.saveIndex(index);
    }

    @Transactional
    public List<ReplayIndex> createIndicesForEvents(List<ReplayEvent> events) {
        List<ReplayIndex> indices = new ArrayList<>();

        for (ReplayEvent event : events) {
            ReplayIndex index = ReplayIndex.builder()
                    .gameId(event.getGameId())
                    .eventId(event.getEventId())
                    .eventType(event.getEventType())
                    .eventTimestamp(event.getEventTimestamp())
                    .relativeTimeMs(event.getRelativeTimeMs())
                    .roundNumber(event.getRoundNumber())
                    .playerId(event.getPlayerId())
                    .eventSequence(event.getEventSequence())
                    .isKeyEvent(isKeyEventType(event.getEventType()))
                    .keyEventDescription(event.getKeyEventDescription())
                    .build();
            indices.add(index);
        }

        return indices.stream()
                .map(replayRepository::saveIndex)
                .collect(Collectors.toList());
    }

    public List<ReplayIndex> getIndices(String gameId) {
        return replayRepository.findIndicesByGameId(gameId);
    }

    public List<ReplayIndex> getKeyIndices(String gameId) {
        return replayRepository.findKeyIndicesByGameId(gameId);
    }

    public List<KeyEventMarker> getKeyEventMarkers(String gameId) {
        List<ReplayIndex> keyIndices = getKeyIndices(gameId);
        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId).orElse(null);

        return keyIndices.stream()
                .map(index -> KeyEventMarker.builder()
                        .eventId(index.getEventId())
                        .eventType(index.getEventType())
                        .description(index.getKeyEventDescription())
                        .eventTimestamp(index.getEventTimestamp())
                        .relativeTimeMs(index.getRelativeTimeMs())
                        .roundNumber(index.getRoundNumber())
                        .playerId(index.getPlayerId())
                        .playerName(getPlayerName(metadata, index.getPlayerId()))
                        .category(categorizeKeyEvent(index.getEventType()))
                        .importance(calculateImportance(index.getEventType()))
                        .build())
                .collect(Collectors.toList());
    }

    public ReplayIndex findIndexBySequence(String gameId, int sequence) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .filter(i -> i.getEventSequence() == sequence)
                .findFirst()
                .orElse(null);
    }

    public ReplayIndex findIndexByTime(String gameId, long relativeTimeMs) {
        List<ReplayIndex> indices = getIndices(gameId);

        ReplayIndex nearest = null;
        long minDiff = Long.MAX_VALUE;

        for (ReplayIndex index : indices) {
            long diff = Math.abs(index.getRelativeTimeMs() - relativeTimeMs);
            if (diff < minDiff) {
                minDiff = diff;
                nearest = index;
            }
        }

        return nearest;
    }

    public ReplayIndex findIndexByRound(String gameId, int roundNumber) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .filter(i -> i.getRoundNumber() >= roundNumber)
                .findFirst()
                .orElse(indices.isEmpty() ? null : indices.get(indices.size() - 1));
    }

    public int findSequenceByTime(String gameId, long relativeTimeMs) {
        ReplayIndex index = findIndexByTime(gameId, relativeTimeMs);
        return index != null ? index.getEventSequence() : 0;
    }

    public int findSequenceByRound(String gameId, int roundNumber) {
        ReplayIndex index = findIndexByRound(gameId, roundNumber);
        return index != null ? index.getEventSequence() : 0;
    }

    public List<ReplayIndex> getIndicesInTimeRange(String gameId, long fromMs, long toMs) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .filter(i -> i.getRelativeTimeMs() >= fromMs && i.getRelativeTimeMs() <= toMs)
                .collect(Collectors.toList());
    }

    public List<ReplayIndex> getIndicesInRoundRange(String gameId, int fromRound, int toRound) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .filter(i -> i.getRoundNumber() >= fromRound && i.getRoundNumber() <= toRound)
                .collect(Collectors.toList());
    }

    public Map<Integer, List<ReplayIndex>> getIndicesByRound(String gameId) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .collect(Collectors.groupingBy(ReplayIndex::getRoundNumber,
                        LinkedHashMap::new,
                        Collectors.toList()));
    }

    public Map<String, List<ReplayIndex>> getIndicesByType(String gameId) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .collect(Collectors.groupingBy(ReplayIndex::getEventType));
    }

    public Map<String, List<ReplayIndex>> getIndicesByPlayer(String gameId) {
        List<ReplayIndex> indices = getIndices(gameId);
        return indices.stream()
                .filter(i -> i.getPlayerId() != null)
                .collect(Collectors.groupingBy(ReplayIndex::getPlayerId));
    }

    public long getTotalDuration(String gameId) {
        List<ReplayIndex> indices = getIndices(gameId);
        if (indices.isEmpty()) {
            return 0;
        }
        return indices.get(indices.size() - 1).getRelativeTimeMs();
    }

    public int getTotalRounds(String gameId) {
        List<ReplayIndex> indices = getIndices(gameId);
        if (indices.isEmpty()) {
            return 0;
        }
        return indices.get(indices.size() - 1).getRoundNumber();
    }

    public int getTotalEvents(String gameId) {
        return getIndices(gameId).size();
    }

    public Set<String> getEventTypes(String gameId) {
        return getIndices(gameId).stream()
                .map(ReplayIndex::getEventType)
                .collect(Collectors.toSet());
    }

    public Set<String> getPlayerIds(String gameId) {
        return getIndices(gameId).stream()
                .map(ReplayIndex::getPlayerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private boolean isKeyEventType(String eventType) {
        List<String> keyEventTypes = properties.getEngine().getKeyEventTypes();
        return keyEventTypes != null && keyEventTypes.contains(eventType);
    }

    private String getPlayerName(ReplayMetadata metadata, String playerId) {
        if (metadata == null || playerId == null) {
            return null;
        }

        List<String> playerIds = metadata.getPlayerIds();
        List<String> playerNames = metadata.getPlayerNames();

        if (playerIds == null || playerNames == null) {
            return playerId;
        }

        int index = playerIds.indexOf(playerId);
        return index >= 0 && index < playerNames.size() ? playerNames.get(index) : playerId;
    }

    private KeyEventMarker.KeyEventCategory categorizeKeyEvent(String eventType) {
        return switch (eventType) {
            case "UNIT_KILLED", "UNIT_ATTACKED" -> KeyEventMarker.KeyEventCategory.COMBAT;
            case "TERRITORY_CAPTURED", "OBJECTIVE_COMPLETED" -> KeyEventMarker.KeyEventCategory.STRATEGIC;
            case "RESOURCE_GAINED", "RESOURCE_SPENT", "BUILDING_CONSTRUCTED" -> KeyEventMarker.KeyEventCategory.ECONOMIC;
            case "VICTORY_DECLARED" -> KeyEventMarker.KeyEventCategory.VICTORY;
            default -> KeyEventMarker.KeyEventCategory.OTHER;
        };
    }

    private int calculateImportance(String eventType) {
        return switch (eventType) {
            case "VICTORY_DECLARED" -> 100;
            case "UNIT_KILLED" -> 80;
            case "TERRITORY_CAPTURED", "OBJECTIVE_COMPLETED" -> 70;
            case "UNIT_ATTACKED" -> 50;
            default -> 30;
        };
    }

    @Transactional
    public void markKeyEvent(String gameId, String eventId, String description) {
        List<ReplayIndex> indices = getIndices(gameId);
        for (ReplayIndex index : indices) {
            if (index.getEventId().equals(eventId)) {
                index.setIsKeyEvent(true);
                index.setKeyEventDescription(description);
                replayRepository.saveIndex(index);
                break;
            }
        }

        List<ReplayEvent> events = replayRepository.findEventsByGameId(gameId);
        for (ReplayEvent event : events) {
            if (event.getEventId().equals(eventId)) {
                event.setIsKeyEvent(true);
                event.setKeyEventDescription(description);
                replayRepository.saveEvent(event);
                break;
            }
        }
    }

    @Transactional
    public void unmarkKeyEvent(String gameId, String eventId) {
        List<ReplayIndex> indices = getIndices(gameId);
        for (ReplayIndex index : indices) {
            if (index.getEventId().equals(eventId)) {
                index.setIsKeyEvent(false);
                index.setKeyEventDescription(null);
                replayRepository.saveIndex(index);
                break;
            }
        }

        List<ReplayEvent> events = replayRepository.findEventsByGameId(gameId);
        for (ReplayEvent event : events) {
            if (event.getEventId().equals(eventId)) {
                event.setIsKeyEvent(false);
                event.setKeyEventDescription(null);
                replayRepository.saveEvent(event);
                break;
            }
        }
    }
}

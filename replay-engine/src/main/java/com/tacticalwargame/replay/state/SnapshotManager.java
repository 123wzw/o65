package com.tacticalwargame.replay.state;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayStateSnapshot;
import com.tacticalwargame.replay.repository.ReplayRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class SnapshotManager {

    private final ReplayRepository replayRepository;
    private final ObjectMapper objectMapper;
    private final ReplayEngineProperties properties;

    private final Map<String, List<ReplayStateSnapshot>> snapshotCache = new ConcurrentHashMap<>();
    private final Map<String, List<ReplayEvent>> eventCache = new ConcurrentHashMap<>();

    public ReplayStateSnapshot findNearestSnapshotBefore(String gameId, int eventSequence) {
        List<ReplayStateSnapshot> snapshots = getSnapshotsForGame(gameId);

        ReplayStateSnapshot nearest = null;
        for (ReplayStateSnapshot snapshot : snapshots) {
            if (snapshot.getEventSequence() <= eventSequence) {
                if (nearest == null || snapshot.getEventSequence() > nearest.getEventSequence()) {
                    nearest = snapshot;
                }
            } else {
                break;
            }
        }

        return nearest;
    }

    public ReplayStateSnapshot findNearestSnapshotAtTime(String gameId, long targetTimeMs) {
        List<ReplayStateSnapshot> snapshots = getSnapshotsForGame(gameId);

        ReplayStateSnapshot nearest = null;
        for (ReplayStateSnapshot snapshot : snapshots) {
            if (snapshot.getRelativeTimeMs() <= targetTimeMs) {
                nearest = snapshot;
            } else {
                break;
            }
        }

        return nearest;
    }

    public List<ReplayStateSnapshot> getSnapshotsForGame(String gameId) {
        return snapshotCache.computeIfAbsent(gameId, k -> {
            List<ReplayStateSnapshot> snapshots = replayRepository.findSnapshotsByGameId(gameId);
            snapshots.sort(Comparator.comparingInt(ReplayStateSnapshot::getEventSequence));
            return snapshots;
        });
    }

    public List<ReplayEvent> getEventsInRange(String gameId, int fromSequence, int toSequence) {
        List<ReplayEvent> allEvents = getAllEvents(gameId);

        int from = Math.max(0, fromSequence);
        int to = Math.min(allEvents.size() - 1, toSequence);

        if (from > to) {
            return Collections.emptyList();
        }

        return allEvents.subList(from, to + 1);
    }

    public List<ReplayEvent> getEventsUpToTime(String gameId, long targetTimeMs) {
        List<ReplayEvent> allEvents = getAllEvents(gameId);

        return allEvents.stream()
                .filter(e -> e.getRelativeTimeMs() <= targetTimeMs)
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> getEventsUpToRound(String gameId, int roundNumber) {
        List<ReplayEvent> allEvents = getAllEvents(gameId);

        List<ReplayEvent> result = new ArrayList<>();
        for (ReplayEvent event : allEvents) {
            if (event.getRoundNumber() <= roundNumber) {
                result.add(event);
            } else {
                break;
            }
        }

        return result;
    }

    public List<ReplayEvent> getAllEvents(String gameId) {
        return eventCache.computeIfAbsent(gameId, k -> {
            List<ReplayEvent> events = new ArrayList<>();
            int page = 0;
            int pageSize = properties.getEngine().getPageSize();

            while (true) {
                List<ReplayEvent> pageEvents = replayRepository.findEventsByGameIdPaged(
                        gameId, page, pageSize);
                if (pageEvents.isEmpty()) {
                    break;
                }
                events.addAll(pageEvents);
                if (pageEvents.size() < pageSize) {
                    break;
                }
                page++;
            }

            events.sort(Comparator.comparingInt(ReplayEvent::getEventSequence));
            return events;
        });
    }

    public ReplayStateSnapshot createSnapshot(String gameId, int eventSequence,
                                              StateRebuilder.GameState state) {
        try {
            String serializedState = objectMapper.writeValueAsString(state);

            ReplayStateSnapshot snapshot = ReplayStateSnapshot.builder()
                    .gameId(gameId)
                    .eventSequence(eventSequence)
                    .relativeTimeMs(state.getCurrentTimeMs())
                    .roundNumber(state.getCurrentRound())
                    .snapshotTimestamp(LocalDateTime.now())
                    .serializedState(serializedState)
                    .stateFormat("JSON")
                    .stateVersion("1.0")
                    .uncompressedSizeBytes((long) serializedState.getBytes().length)
                    .checksum(generateChecksum(serializedState))
                    .hashAlgorithm("SHA-256")
                    .isValid(true)
                    .build();

            return replayRepository.saveSnapshot(snapshot);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize state for snapshot", e);
            throw new RuntimeException("Failed to create snapshot", e);
        }
    }

    public void autoCreateSnapshots(String gameId) {
        List<ReplayEvent> events = getAllEvents(gameId);
        int interval = properties.getEngine().getSnapshotIntervalEvents();

        for (int i = interval - 1; i < events.size(); i += interval) {
            ReplayEvent event = events.get(i);

            ReplayStateSnapshot existing = findNearestSnapshotBefore(gameId, i);
            if (existing != null && existing.getEventSequence() == i) {
                continue;
            }

            try {
                StateRebuilder stateRebuilder = new StateRebuilder(objectMapper, null, this, null);
                StateRebuilder.GameState state = stateRebuilder.rebuildState(gameId, i);
                createSnapshot(gameId, i, state);
                log.debug("Created auto-snapshot for game {} at sequence {}", gameId, i);
            } catch (Exception e) {
                log.warn("Failed to create auto-snapshot at sequence {}", i, e);
            }
        }
    }

    private String generateChecksum(String data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    public boolean validateSnapshot(ReplayStateSnapshot snapshot) {
        if (snapshot.getChecksum() == null) {
            return true;
        }

        String currentChecksum = generateChecksum(snapshot.getSerializedState());
        return snapshot.getChecksum().equals(currentChecksum);
    }

    public void clearCache(String gameId) {
        snapshotCache.remove(gameId);
        eventCache.remove(gameId);
    }

    public void clearAllCache() {
        snapshotCache.clear();
        eventCache.clear();
    }
}

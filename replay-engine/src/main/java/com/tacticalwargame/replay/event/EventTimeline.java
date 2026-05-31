package com.tacticalwargame.replay.event;

import com.tacticalwargame.replay.model.KeyEventMarker;
import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayIndex;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public class EventTimeline {

    @Getter
    private final String gameId;

    @Getter
    private final List<ReplayEvent> events;

    @Getter
    private final List<ReplayIndex> indices;

    @Getter
    private final List<KeyEventMarker> keyEvents;

    private final Map<Integer, List<ReplayEvent>> eventsByRound;
    private final Map<String, List<ReplayEvent>> eventsByType;
    private final Map<String, List<ReplayEvent>> eventsByPlayer;
    private final NavigableMap<Long, ReplayEvent> eventsByTime;

    @Getter
    private final long totalDurationMs;

    @Getter
    private final int totalRounds;

    @Getter
    private final LocalDateTime startTime;

    @Getter
    private final LocalDateTime endTime;

    public EventTimeline(String gameId, List<ReplayEvent> events, List<ReplayIndex> indices) {
        this.gameId = gameId;
        this.events = Collections.unmodifiableList(new ArrayList<>(events));
        this.indices = Collections.unmodifiableList(new ArrayList<>(indices));

        this.eventsByRound = new ConcurrentHashMap<>();
        this.eventsByType = new ConcurrentHashMap<>();
        this.eventsByPlayer = new ConcurrentHashMap<>();
        this.eventsByTime = new TreeMap<>();
        this.keyEvents = new ArrayList<>();

        buildIndexes();

        if (!events.isEmpty()) {
            this.startTime = events.get(0).getEventTimestamp();
            this.endTime = events.get(events.size() - 1).getEventTimestamp();
            this.totalDurationMs = events.get(events.size() - 1).getRelativeTimeMs();
            this.totalRounds = events.get(events.size() - 1).getRoundNumber();
        } else {
            this.startTime = null;
            this.endTime = null;
            this.totalDurationMs = 0;
            this.totalRounds = 0;
        }
    }

    private void buildIndexes() {
        for (ReplayEvent event : events) {
            eventsByTime.put(event.getRelativeTimeMs(), event);

            eventsByRound.computeIfAbsent(event.getRoundNumber(), k -> new ArrayList<>())
                    .add(event);

            eventsByType.computeIfAbsent(event.getEventType(), k -> new ArrayList<>())
                    .add(event);

            if (event.getPlayerId() != null) {
                eventsByPlayer.computeIfAbsent(event.getPlayerId(), k -> new ArrayList<>())
                        .add(event);
            }

            if (event.getIsKeyEvent()) {
                keyEvents.add(KeyEventMarker.builder()
                        .eventId(event.getEventId())
                        .eventType(event.getEventType())
                        .description(event.getKeyEventDescription())
                        .eventTimestamp(event.getEventTimestamp())
                        .relativeTimeMs(event.getRelativeTimeMs())
                        .roundNumber(event.getRoundNumber())
                        .playerId(event.getPlayerId())
                        .build());
            }
        }
    }

    public ReplayEvent getEventAtTime(long relativeTimeMs) {
        Map.Entry<Long, ReplayEvent> entry = eventsByTime.floorEntry(relativeTimeMs);
        return entry != null ? entry.getValue() : null;
    }

    public List<ReplayEvent> getEventsInTimeRange(long fromMs, long toMs) {
        return eventsByTime.subMap(fromMs, true, toMs, true)
                .values()
                .stream()
                .collect(Collectors.toList());
    }

    public List<ReplayEvent> getEventsForRound(int roundNumber) {
        return Collections.unmodifiableList(
                eventsByRound.getOrDefault(roundNumber, Collections.emptyList()));
    }

    public List<ReplayEvent> getEventsForType(String eventType) {
        return Collections.unmodifiableList(
                eventsByType.getOrDefault(eventType, Collections.emptyList()));
    }

    public List<ReplayEvent> getEventsForPlayer(String playerId) {
        return Collections.unmodifiableList(
                eventsByPlayer.getOrDefault(playerId, Collections.emptyList()));
    }

    public ReplayEvent getEventBySequence(int sequence) {
        if (sequence >= 0 && sequence < events.size()) {
            return events.get(sequence);
        }
        return null;
    }

    public int getEventCount() {
        return events.size();
    }

    public Set<String> getEventTypes() {
        return Collections.unmodifiableSet(eventsByType.keySet());
    }

    public Set<String> getPlayerIds() {
        return Collections.unmodifiableSet(eventsByPlayer.keySet());
    }

    public Set<Integer> getRoundNumbers() {
        return Collections.unmodifiableSet(eventsByRound.keySet());
    }

    public List<KeyEventMarker> getKeyEventsInRange(long fromMs, long toMs) {
        return keyEvents.stream()
                .filter(e -> e.getRelativeTimeMs() >= fromMs && e.getRelativeTimeMs() <= toMs)
                .collect(Collectors.toList());
    }

    public KeyEventMarker getNextKeyEvent(long currentTimeMs) {
        for (KeyEventMarker keyEvent : keyEvents) {
            if (keyEvent.getRelativeTimeMs() > currentTimeMs) {
                return keyEvent;
            }
        }
        return null;
    }

    public KeyEventMarker getPreviousKeyEvent(long currentTimeMs) {
        KeyEventMarker previous = null;
        for (KeyEventMarker keyEvent : keyEvents) {
            if (keyEvent.getRelativeTimeMs() < currentTimeMs) {
                previous = keyEvent;
            } else {
                break;
            }
        }
        return previous;
    }

    public int getFirstEventSequenceForRound(int roundNumber) {
        List<ReplayEvent> roundEvents = eventsByRound.get(roundNumber);
        if (roundEvents == null || roundEvents.isEmpty()) {
            return -1;
        }
        return roundEvents.get(0).getEventSequence();
    }

    public int getLastEventSequenceForRound(int roundNumber) {
        List<ReplayEvent> roundEvents = eventsByRound.get(roundNumber);
        if (roundEvents == null || roundEvents.isEmpty()) {
            return -1;
        }
        return roundEvents.get(roundEvents.size() - 1).getEventSequence();
    }
}

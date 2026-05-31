package com.tacticalwargame.replay.core;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.control.FrameSynchronizer;
import com.tacticalwargame.replay.event.EventTimeline;
import com.tacticalwargame.replay.model.PlaybackState;
import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayMetadata;
import com.tacticalwargame.replay.state.StateRebuilder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@Slf4j
@Getter
@Setter
public class ReplaySession {

    private final String sessionId;
    private final String gameId;
    private final ReplayMetadata metadata;
    private final EventTimeline timeline;
    private final PlaybackState playbackState;
    private final ReplayEngineProperties properties;
    private final StateRebuilder stateRebuilder;
    private final FrameSynchronizer frameSynchronizer;

    private volatile boolean playing;
    private volatile boolean paused;
    private volatile boolean stopped;
    private volatile boolean reversePlayback;

    private StateRebuilder.GameState currentState;
    private int currentEventIndex;

    private final List<Consumer<ReplayEvent>> eventListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<StateRebuilder.GameState>> stateChangeListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<PlaybackState>> playbackStateListeners = new CopyOnWriteArrayList<>();

    private LocalDateTime createdAt;
    private LocalDateTime lastAccessedAt;
    private long accessCount;

    public ReplaySession(String gameId, ReplayMetadata metadata, EventTimeline timeline,
                         ReplayEngineProperties properties, StateRebuilder stateRebuilder,
                         FrameSynchronizer frameSynchronizer) {
        this.sessionId = UUID.randomUUID().toString();
        this.gameId = gameId;
        this.metadata = metadata;
        this.timeline = timeline;
        this.properties = properties;
        this.stateRebuilder = stateRebuilder;
        this.frameSynchronizer = frameSynchronizer;

        this.playbackState = PlaybackState.builder()
                .sessionId(this.sessionId)
                .gameId(gameId)
                .playbackSpeed(properties.getEngine().getDefaultSpeed())
                .currentRelativeTimeMs(0)
                .currentRound(1)
                .currentEventSequence(0)
                .isPlaying(false)
                .isPaused(false)
                .isStopped(false)
                .reversePlayback(false)
                .quality(PlaybackState.PlaybackQuality.MEDIUM)
                .statusMessage("Ready")
                .build();

        this.playing = false;
        this.paused = false;
        this.stopped = false;
        this.reversePlayback = false;
        this.currentEventIndex = 0;
        this.createdAt = LocalDateTime.now();
        this.lastAccessedAt = LocalDateTime.now();
        this.accessCount = 0;

        rebuildStateAtSequence(0);
    }

    public synchronized boolean processNextEvent() {
        access();

        if (timeline == null || timeline.getEvents().isEmpty()) {
            return false;
        }

        if (reversePlayback) {
            return processPreviousEventInternal();
        } else {
            return processNextEventInternal();
        }
    }

    private boolean processNextEventInternal() {
        if (currentEventIndex >= timeline.getEventCount()) {
            return false;
        }

        ReplayEvent event = timeline.getEventBySequence(currentEventIndex);
        if (event == null) {
            return false;
        }

        frameSynchronizer.syncToEventTime(this, event.getRelativeTimeMs());
        applyEventToState(event);

        playbackState.setCurrentEventSequence(currentEventIndex);
        playbackState.setCurrentRelativeTimeMs(event.getRelativeTimeMs());
        playbackState.setCurrentRound(event.getRoundNumber());
        playbackState.setCurrentTimestamp(event.getEventTimestamp());

        notifyEventListeners(event);
        notifyPlaybackStateChanged();

        currentEventIndex++;
        return currentEventIndex < timeline.getEventCount();
    }

    private boolean processPreviousEventInternal() {
        if (currentEventIndex <= 0) {
            return false;
        }

        currentEventIndex--;

        ReplayEvent event = timeline.getEventBySequence(currentEventIndex);
        if (event == null) {
            return false;
        }

        rebuildStateAtSequence(currentEventIndex);

        playbackState.setCurrentEventSequence(currentEventIndex);
        playbackState.setCurrentRelativeTimeMs(event.getRelativeTimeMs());
        playbackState.setCurrentRound(event.getRoundNumber());
        playbackState.setCurrentTimestamp(event.getEventTimestamp());

        notifyEventListeners(event);
        notifyPlaybackStateChanged();

        return currentEventIndex > 0;
    }

    private void applyEventToState(ReplayEvent event) {
        if (currentState == null) {
            currentState = new StateRebuilder.GameState(gameId);
        }
        stateRebuilder.reverseState(currentState, 0, 0);
        currentState = stateRebuilder.rebuildState(gameId, event.getEventSequence());
    }

    public synchronized void rebuildStateAtSequence(int sequence) {
        log.debug("Rebuilding state at sequence: {} for session: {}", sequence, sessionId);
        this.currentState = stateRebuilder.rebuildState(gameId, sequence);
        this.currentEventIndex = sequence;
        notifyStateChanged();
    }

    public synchronized void setPlayerPerspective(String playerId) {
        playbackState.setCurrentPlayerPerspective(playerId);
        notifyPlaybackStateChanged();
    }

    public void addEventListener(Consumer<ReplayEvent> listener) {
        eventListeners.add(listener);
    }

    public void removeEventListener(Consumer<ReplayEvent> listener) {
        eventListeners.remove(listener);
    }

    public void addStateChangeListener(Consumer<StateRebuilder.GameState> listener) {
        stateChangeListeners.add(listener);
    }

    public void removeStateChangeListener(Consumer<StateRebuilder.GameState> listener) {
        stateChangeListeners.remove(listener);
    }

    public void addPlaybackStateListener(Consumer<PlaybackState> listener) {
        playbackStateListeners.add(listener);
    }

    public void removePlaybackStateListener(Consumer<PlaybackState> listener) {
        playbackStateListeners.remove(listener);
    }

    private void notifyEventListeners(ReplayEvent event) {
        for (Consumer<ReplayEvent> listener : eventListeners) {
            try {
                listener.accept(event);
            } catch (Exception e) {
                log.error("Error in event listener", e);
            }
        }
    }

    public void notifyStateChanged() {
        for (Consumer<StateRebuilder.GameState> listener : stateChangeListeners) {
            try {
                listener.accept(currentState);
            } catch (Exception e) {
                log.error("Error in state change listener", e);
            }
        }
    }

    private void notifyPlaybackStateChanged() {
        PlaybackState snapshot = playbackState.copy();
        for (Consumer<PlaybackState> listener : playbackStateListeners) {
            try {
                listener.accept(snapshot);
            } catch (Exception e) {
                log.error("Error in playback state listener", e);
            }
        }
    }

    public long getDurationUntilTimeout() {
        int timeoutMinutes = properties.getEngine().getSessionTimeoutMinutes();
        long timeoutMs = timeoutMinutes * 60 * 1000L;
        long elapsedMs = java.time.Duration.between(lastAccessedAt, LocalDateTime.now()).toMillis();
        return Math.max(0, timeoutMs - elapsedMs);
    }

    public boolean isExpired() {
        return getDurationUntilTimeout() <= 0;
    }

    public void access() {
        this.lastAccessedAt = LocalDateTime.now();
        this.accessCount++;
    }

    public void cleanup() {
        eventListeners.clear();
        stateChangeListeners.clear();
        playbackStateListeners.clear();
        stateRebuilder.clearCache(gameId);
    }

    public StateRebuilder.GameState getCurrentState() {
        return currentState != null ? currentState.copy() : null;
    }

    public PlaybackState getPlaybackStateSnapshot() {
        return playbackState.copy();
    }

    public List<String> getAvailablePlayerPerspectives() {
        return metadata != null ? metadata.getPlayerIds() : new ArrayList<>();
    }

    public long getTotalDurationMs() {
        return timeline != null ? timeline.getTotalDurationMs() : 0;
    }

    public int getTotalRounds() {
        return timeline != null ? timeline.getTotalRounds() : 0;
    }

    public int getTotalEvents() {
        return timeline != null ? timeline.getEventCount() : 0;
    }
}

package com.tacticalwargame.replay.api;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.control.SpeedController;
import com.tacticalwargame.replay.core.ReplayEngine;
import com.tacticalwargame.replay.core.ReplaySession;
import com.tacticalwargame.replay.model.KeyEventMarker;
import com.tacticalwargame.replay.model.PlaybackState;
import com.tacticalwargame.replay.state.StateRebuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api/replay-sessions")
@RequiredArgsConstructor
public class ReplaySessionController {

    private final ReplayEngine replayEngine;
    private final ReplayEngineProperties properties;
    private final SpeedController speedController;

    @PostMapping("/{gameId}")
    public ResponseEntity<Map<String, Object>> createSession(@PathVariable String gameId,
                                                             @RequestParam(required = false) Long delayMs) {
        ReplaySession session;
        if (delayMs != null && delayMs > 0) {
            session = replayEngine.createSessionWithDelay(gameId, delayMs);
        } else {
            session = replayEngine.createSession(gameId);
        }

        return ResponseEntity.ok(Map.of(
                "sessionId", session.getSessionId(),
                "gameId", gameId,
                "totalDurationMs", session.getTotalDurationMs(),
                "totalRounds", session.getTotalRounds(),
                "totalEvents", session.getTotalEvents(),
                "availablePerspectives", session.getAvailablePlayerPerspectives(),
                "playbackState", session.getPlaybackStateSnapshot()
        ));
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> closeSession(@PathVariable String sessionId) {
        replayEngine.closeSession(sessionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<Map<String, Object>> getSessionInfo(@PathVariable String sessionId) {
        return replayEngine.getSession(sessionId)
                .map(session -> ResponseEntity.ok(Map.of(
                        "sessionId", session.getSessionId(),
                        "gameId", session.getGameId(),
                        "metadata", session.getMetadata(),
                        "totalDurationMs", session.getTotalDurationMs(),
                        "totalRounds", session.getTotalRounds(),
                        "totalEvents", session.getTotalEvents(),
                        "availablePerspectives", session.getAvailablePlayerPerspectives(),
                        "playbackState", session.getPlaybackStateSnapshot(),
                        "createdAt", session.getCreatedAt(),
                        "lastAccessedAt", session.getLastAccessedAt(),
                        "accessCount", session.getAccessCount()
                )))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<Collection<Map<String, Object>>> getAllSessions() {
        Collection<ReplaySession> sessions = replayEngine.getSession("")
                .map(s -> java.util.Collections.<ReplaySession>emptyList())
                .orElse(replayEngine.getSession("dummy").map(s -> java.util.Collections.<ReplaySession>emptyList()).orElse(java.util.Collections.emptyList()));

        Collection<ReplaySession> allSessions = ((com.tacticalwargame.replay.core.ReplayManager)
                getPrivateField(replayEngine, "replayManager")).getAllSessions();

        List<Map<String, Object>> sessionInfo = allSessions.stream()
                .map(session -> Map.<String, Object>of(
                        "sessionId", session.getSessionId(),
                        "gameId", session.getGameId(),
                        "isPlaying", session.isPlaying(),
                        "isPaused", session.isPaused(),
                        "currentRound", session.getPlaybackState().getCurrentRound(),
                        "currentRelativeTimeMs", session.getPlaybackState().getCurrentRelativeTimeMs(),
                        "playbackSpeed", session.getPlaybackState().getPlaybackSpeed()
                ))
                .toList();

        return ResponseEntity.ok(sessionInfo);
    }

    @PostMapping("/{sessionId}/play")
    public ResponseEntity<PlaybackState> play(@PathVariable String sessionId) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.play(sessionId);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/pause")
    public ResponseEntity<PlaybackState> pause(@PathVariable String sessionId) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.pause(sessionId);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/stop")
    public ResponseEntity<PlaybackState> stop(@PathVariable String sessionId) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.stop(sessionId);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/toggle-pause")
    public ResponseEntity<PlaybackState> togglePause(@PathVariable String sessionId) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.togglePause(sessionId);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/restart")
    public ResponseEntity<PlaybackState> restart(@PathVariable String sessionId) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.restart(sessionId);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/speed")
    public ResponseEntity<PlaybackState> setSpeed(@PathVariable String sessionId,
                                                   @RequestParam double speed) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.setSpeed(sessionId, speed);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/seek/time")
    public ResponseEntity<PlaybackState> seekToTime(@PathVariable String sessionId,
                                                     @RequestParam long timeMs) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.seekToTime(sessionId, timeMs);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/seek/round")
    public ResponseEntity<PlaybackState> seekToRound(@PathVariable String sessionId,
                                                      @RequestParam int round) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.seekToRound(sessionId, round);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/perspective")
    public ResponseEntity<PlaybackState> setPerspective(@PathVariable String sessionId,
                                                         @RequestParam String playerId) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.setPlayerPerspective(sessionId, playerId);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @PostMapping("/{sessionId}/reverse")
    public ResponseEntity<PlaybackState> setReverse(@PathVariable String sessionId,
                                                     @RequestParam boolean reverse) {
        Optional<ReplaySession> sessionOpt = replayEngine.getSession(sessionId);
        if (sessionOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.setReversePlayback(sessionId, reverse);
        return ResponseEntity.ok(sessionOpt.get().getPlaybackStateSnapshot());
    }

    @GetMapping("/{sessionId}/state")
    public ResponseEntity<StateRebuilder.GameState> getCurrentState(@PathVariable String sessionId) {
        return replayEngine.getSession(sessionId)
                .map(session -> ResponseEntity.ok(session.getCurrentState()))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{sessionId}/playback-state")
    public ResponseEntity<PlaybackState> getPlaybackState(@PathVariable String sessionId) {
        return replayEngine.getSession(sessionId)
                .map(session -> ResponseEntity.ok(session.getPlaybackStateSnapshot()))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{sessionId}/key-events")
    public ResponseEntity<List<KeyEventMarker>> getKeyEvents(@PathVariable String sessionId) {
        return replayEngine.getSession(sessionId)
                .map(session -> {
                    if (session.getTimeline() != null) {
                        return ResponseEntity.ok(session.getTimeline().getKeyEvents());
                    }
                    return ResponseEntity.<List<KeyEventMarker>>notFound().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/speeds")
    public ResponseEntity<List<Double>> getAvailableSpeeds() {
        return ResponseEntity.ok(speedController.getAvailableSpeeds());
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        int activeCount = replayEngine.getActiveSessionCount();
        int totalCount = ((com.tacticalwargame.replay.core.ReplayManager)
                getPrivateField(replayEngine, "replayManager")).getTotalSessionCount();

        return ResponseEntity.ok(Map.of(
                "activeSessions", activeCount,
                "totalSessions", totalCount,
                "maxSessions", properties.getEngine().getMaxSessions(),
                "sessionTimeoutMinutes", properties.getEngine().getSessionTimeoutMinutes(),
                "defaultSpeed", properties.getEngine().getDefaultSpeed(),
                "enableReversePlayback", properties.getEngine().isEnableReversePlayback()
        ));
    }

    @PostMapping("/{gameId}/prepare")
    public ResponseEntity<Map<String, Object>> prepareReplay(@PathVariable String gameId) {
        if (!replayEngine.isReplayAvailable(gameId)) {
            return ResponseEntity.notFound().build();
        }

        replayEngine.prepareReplay(gameId);
        return ResponseEntity.ok(Map.of(
                "gameId", gameId,
                "prepared", true,
                "message", "Replay prepared successfully"
        ));
    }

    private Object getPrivateField(Object object, String fieldName) {
        try {
            java.lang.reflect.Field field = object.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(object);
        } catch (Exception e) {
            log.error("Failed to get private field: {}", fieldName, e);
            return null;
        }
    }
}

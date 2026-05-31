package com.tacticalwargame.replay.core;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.control.FrameSynchronizer;
import com.tacticalwargame.replay.control.PlaybackController;
import com.tacticalwargame.replay.event.EventTimeline;
import com.tacticalwargame.replay.model.ReplayEvent;
import com.tacticalwargame.replay.model.ReplayIndex;
import com.tacticalwargame.replay.model.ReplayMetadata;
import com.tacticalwargame.replay.repository.ReplayRepository;
import com.tacticalwargame.replay.state.SnapshotManager;
import com.tacticalwargame.replay.state.StateRebuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReplayEngine {

    private final ReplayManager replayManager;
    private final ReplayRepository replayRepository;
    private final ReplayEngineProperties properties;
    private final StateRebuilder stateRebuilder;
    private final SnapshotManager snapshotManager;
    private final PlaybackController playbackController;
    private final FrameSynchronizer frameSynchronizer;

    public ReplaySession createSession(String gameId) {
        log.info("Creating replay session for game: {}", gameId);

        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Replay not found for game: " + gameId));

        List<ReplayEvent> events = snapshotManager.getAllEvents(gameId);
        List<ReplayIndex> indices = replayRepository.findIndicesByGameId(gameId);

        events.sort(Comparator.comparingInt(ReplayEvent::getEventSequence));
        indices.sort(Comparator.comparingInt(ReplayIndex::getEventSequence));

        EventTimeline timeline = new EventTimeline(gameId, events, indices);

        ReplaySession session = new ReplaySession(
                gameId,
                metadata,
                timeline,
                properties,
                stateRebuilder,
                frameSynchronizer
        );

        replayManager.addSession(session);

        log.info("Created replay session: {} for game: {}", session.getSessionId(), gameId);
        return session;
    }

    public ReplaySession createSessionWithDelay(String gameId, long delayMs) {
        log.info("Creating delayed replay session for game: {}, delay: {}ms", gameId, delayMs);

        ReplaySession session = createSession(gameId);
        session.getPlaybackState().setBufferSize(delayMs);
        session.getPlaybackState().setStatusMessage("Delayed playback - " + delayMs + "ms");

        return session;
    }

    public Optional<ReplaySession> getSession(String sessionId) {
        return replayManager.getSession(sessionId);
    }

    public void closeSession(String sessionId) {
        log.info("Closing replay session: {}", sessionId);
        replayManager.removeSession(sessionId);
    }

    public void play(String sessionId) {
        getSession(sessionId).ifPresent(playbackController::play);
    }

    public void pause(String sessionId) {
        getSession(sessionId).ifPresent(playbackController::pause);
    }

    public void stop(String sessionId) {
        getSession(sessionId).ifPresent(playbackController::stop);
    }

    public void togglePause(String sessionId) {
        getSession(sessionId).ifPresent(playbackController::togglePause);
    }

    public void restart(String sessionId) {
        getSession(sessionId).ifPresent(playbackController::restart);
    }

    public void setSpeed(String sessionId, double speed) {
        getSession(sessionId).ifPresent(session ->
                playbackController.getSpeedController().setSpeed(session, speed));
    }

    public void seekToTime(String sessionId, long timeMs) {
        getSession(sessionId).ifPresent(session ->
                playbackController.getSeekController().seekToTime(session, timeMs));
    }

    public void seekToRound(String sessionId, int round) {
        getSession(sessionId).ifPresent(session ->
                playbackController.getSeekController().seekToRound(session, round));
    }

    public void setPlayerPerspective(String sessionId, String playerId) {
        getSession(sessionId).ifPresent(session -> session.setPlayerPerspective(playerId));
    }

    public void setReversePlayback(String sessionId, boolean reverse) {
        getSession(sessionId).ifPresent(session -> {
            session.setReversePlayback(reverse);
            session.getPlaybackState().setReversePlayback(reverse);
        });
    }

    public void prepareReplay(String gameId) {
        log.info("Preparing replay for game: {}", gameId);

        if (!snapshotManager.getSnapshotsForGame(gameId).isEmpty()) {
            log.info("Snapshots already exist for game: {}", gameId);
            return;
        }

        snapshotManager.autoCreateSnapshots(gameId);
        log.info("Replay preparation completed for game: {}", gameId);
    }

    public boolean isReplayAvailable(String gameId) {
        return replayRepository.existsByGameId(gameId);
    }

    public int getActiveSessionCount() {
        return replayManager.getActiveSessionCount();
    }

    @Scheduled(fixedRate = 60000)
    public void cleanupExpiredSessions() {
        int cleaned = replayManager.cleanupExpiredSessions();
        if (cleaned > 0) {
            log.info("Cleaned up {} expired replay sessions", cleaned);
        }
    }

    @Scheduled(fixedRate = 300000)
    public void clearCachePeriodically() {
        log.debug("Periodic cache cleanup triggered");
        replayManager.clearAllCaches();
    }
}

package com.tacticalwargame.replay.core;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.state.IncrementalStateUpdater;
import com.tacticalwargame.replay.state.SnapshotManager;
import com.tacticalwargame.replay.state.StateRebuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReplayManager {

    private final ReplayEngineProperties properties;
    private final StateRebuilder stateRebuilder;
    private final SnapshotManager snapshotManager;
    private final IncrementalStateUpdater incrementalStateUpdater;

    private final Map<String, ReplaySession> sessions = new ConcurrentHashMap<>();

    public void addSession(ReplaySession session) {
        int maxSessions = properties.getEngine().getMaxSessions();

        if (sessions.size() >= maxSessions) {
            cleanupOldestSessions(1);
        }

        sessions.put(session.getSessionId(), session);
        log.debug("Added session: {}, total sessions: {}", session.getSessionId(), sessions.size());
    }

    public Optional<ReplaySession> getSession(String sessionId) {
        ReplaySession session = sessions.get(sessionId);
        if (session != null) {
            session.access();
        }
        return Optional.ofNullable(session);
    }

    public void removeSession(String sessionId) {
        ReplaySession session = sessions.remove(sessionId);
        if (session != null) {
            session.cleanup();
            log.debug("Removed session: {}, total sessions: {}", sessionId, sessions.size());
        }
    }

    public int getActiveSessionCount() {
        return (int) sessions.values().stream()
                .filter(session -> session.isPlaying() || session.isPaused())
                .count();
    }

    public int getTotalSessionCount() {
        return sessions.size();
    }

    public Collection<ReplaySession> getAllSessions() {
        sessions.values().forEach(ReplaySession::access);
        return sessions.values();
    }

    public int cleanupExpiredSessions() {
        int count = 0;
        for (Map.Entry<String, ReplaySession> entry : sessions.entrySet()) {
            if (entry.getValue().isExpired()) {
                removeSession(entry.getKey());
                count++;
            }
        }
        return count;
    }

    private void cleanupOldestSessions(int count) {
        sessions.values().stream()
                .sorted((s1, s2) -> s1.getLastAccessedAt().compareTo(s2.getLastAccessedAt()))
                .limit(count)
                .forEach(session -> removeSession(session.getSessionId()));
    }

    public void clearAllCaches() {
        stateRebuilder.clearAllCache();
        snapshotManager.clearAllCache();
        incrementalStateUpdater.clearAllChangeHistory();
        log.debug("All caches cleared");
    }

    public void clearCachesForGame(String gameId) {
        stateRebuilder.clearCache(gameId);
        snapshotManager.clearCache(gameId);
        incrementalStateUpdater.clearChangeHistory(gameId);
        log.debug("Caches cleared for game: {}", gameId);
    }

    public boolean isSessionActive(String sessionId) {
        ReplaySession session = sessions.get(sessionId);
        return session != null && !session.isExpired() && !session.isStopped();
    }
}

package com.tacticalwargame.replay.control;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.core.ReplaySession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlaybackController {

    private final ReplayEngineProperties properties;
    private final SpeedController speedController;
    private final SeekController seekController;
    private final FrameSynchronizer frameSynchronizer;
    private final ExecutorService replayPlaybackExecutor;

    public void play(ReplaySession session) {
        log.debug("Starting playback for session: {}", session.getSessionId());

        if (session.isPlaying()) {
            log.debug("Session {} is already playing", session.getSessionId());
            return;
        }

        session.setPaused(false);
        session.setStopped(false);
        session.setPlaying(true);
        session.getPlaybackState().setStatusMessage("Playing");

        replayPlaybackExecutor.submit(() -> runPlaybackLoop(session));
    }

    public void pause(ReplaySession session) {
        log.debug("Pausing playback for session: {}", session.getSessionId());
        session.setPaused(true);
        session.setPlaying(false);
        session.getPlaybackState().setStatusMessage("Paused");
    }

    public void stop(ReplaySession session) {
        log.debug("Stopping playback for session: {}", session.getSessionId());
        session.setStopped(true);
        session.setPlaying(false);
        session.setPaused(false);
        session.getPlaybackState().setStatusMessage("Stopped");
    }

    public void togglePause(ReplaySession session) {
        if (session.isPlaying()) {
            pause(session);
        } else {
            play(session);
        }
    }

    public void restart(ReplaySession session) {
        log.debug("Restarting playback for session: {}", session.getSessionId());
        stop(session);
        seekController.seekToBeginning(session);
        play(session);
    }

    private void runPlaybackLoop(ReplaySession session) {
        log.debug("Playback loop started for session: {}", session.getSessionId());

        try {
            while (!session.isStopped() && session.isPlaying()) {
                if (session.isPaused()) {
                    Thread.sleep(100);
                    continue;
                }

                boolean hasMoreEvents = session.processNextEvent();

                if (!hasMoreEvents) {
                    log.debug("No more events, ending playback for session: {}", session.getSessionId());
                    session.setPlaying(false);
                    session.getPlaybackState().setStatusMessage("Playback completed");
                    break;
                }

                frameSynchronizer.syncFrame(session);

                double speed = session.getPlaybackState().getPlaybackSpeed();
                if (speed <= 0) {
                    speed = properties.getEngine().getDefaultSpeed();
                }

                Thread.sleep(16);
            }
        } catch (InterruptedException e) {
            log.debug("Playback loop interrupted for session: {}", session.getSessionId());
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Playback loop error for session: {}", session.getSessionId(), e);
            session.getPlaybackState().setStatusMessage("Error: " + e.getMessage());
        } finally {
            if (!session.isStopped() && !session.isPaused()) {
                session.setPlaying(false);
            }
        }
    }

    public SpeedController getSpeedController() {
        return speedController;
    }

    public SeekController getSeekController() {
        return seekController;
    }

    public FrameSynchronizer getFrameSynchronizer() {
        return frameSynchronizer;
    }
}

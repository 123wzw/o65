package com.tacticalwargame.replay.control;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.core.ReplaySession;
import com.tacticalwargame.replay.model.PlaybackState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FrameSynchronizer {

    private final ReplayEngineProperties properties;

    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final long DEFAULT_FRAME_INTERVAL_NANOS = 16_666_667L;

    public void syncFrame(ReplaySession session) {
        PlaybackState state = session.getPlaybackState();

        long currentTimeNanos = System.nanoTime();
        long lastFrameTimeNanos = state.getLastFrameTimeMs() * NANOS_PER_MILLI;

        double playbackSpeed = state.getPlaybackSpeed();
        if (playbackSpeed <= 0) {
            playbackSpeed = properties.getEngine().getDefaultSpeed();
        }

        long targetFrameIntervalNanos = (long) (DEFAULT_FRAME_INTERVAL_NANOS / playbackSpeed);

        long elapsedNanos = currentTimeNanos - lastFrameTimeNanos;

        if (elapsedNanos < targetFrameIntervalNanos) {
            long sleepNanos = targetFrameIntervalNanos - elapsedNanos;
            try {
                long sleepMillis = sleepNanos / NANOS_PER_MILLI;
                int sleepNanosRemainder = (int) (sleepNanos % NANOS_PER_MILLI);

                if (sleepMillis > 0 || sleepNanosRemainder > 0) {
                    Thread.sleep(sleepMillis, sleepNanosRemainder);
                }
            } catch (InterruptedException e) {
                log.debug("Frame sync interrupted for session: {}", session.getSessionId());
                Thread.currentThread().interrupt();
            }
        } else {
            long droppedFrames = elapsedNanos / targetFrameIntervalNanos - 1;
            if (droppedFrames > 0) {
                state.setFramesDropped(state.getFramesDropped() + droppedFrames);
                if (log.isDebugEnabled() && droppedFrames > 10) {
                    log.debug("Dropped {} frames for session: {}", droppedFrames, session.getSessionId());
                }
            }
        }

        state.setLastFrameTimeMs(System.currentTimeMillis());
        state.setTotalFramesRendered(state.getTotalFramesRendered() + 1);
    }

    public void syncToEventTime(ReplaySession session, long eventRelativeTimeMs) {
        PlaybackState state = session.getPlaybackState();

        double playbackSpeed = state.getPlaybackSpeed();
        if (playbackSpeed <= 0) {
            playbackSpeed = properties.getEngine().getDefaultSpeed();
        }

        long currentSessionTime = state.getCurrentRelativeTimeMs();
        long timeDiff = eventRelativeTimeMs - currentSessionTime;

        if (timeDiff > 0) {
            long realTimeWait = (long) (timeDiff / playbackSpeed);
            try {
                Thread.sleep(Math.min(realTimeWait, 100));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        state.setCurrentRelativeTimeMs(eventRelativeTimeMs);
    }

    public void calculateFrameRate(ReplaySession session) {
        PlaybackState state = session.getPlaybackState();

        if (state.getSessionStartTime() != null) {
            long elapsedMs = System.currentTimeMillis() - state.getSessionStartTime().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();

            if (elapsedMs > 1000) {
                int fps = (int) (state.getTotalFramesRendered() * 1000 / elapsedMs);
                state.setFrameRate(fps);

                if (fps < 20) {
                    state.setQuality(PlaybackState.PlaybackQuality.LOW);
                } else if (fps < 30) {
                    state.setQuality(PlaybackState.PlaybackQuality.MEDIUM);
                } else if (fps < 60) {
                    state.setQuality(PlaybackState.PlaybackQuality.HIGH);
                } else {
                    state.setQuality(PlaybackState.PlaybackQuality.ULTRA);
                }
            }
        }
    }

    public void resetFrameStats(ReplaySession session) {
        PlaybackState state = session.getPlaybackState();
        state.setTotalFramesRendered(0);
        state.setFramesDropped(0);
        state.setLastFrameTimeMs(System.currentTimeMillis());
        state.setSessionStartTime(java.time.LocalDateTime.now());
        state.setFrameRate(0);
        state.setQuality(PlaybackState.PlaybackQuality.MEDIUM);
    }
}

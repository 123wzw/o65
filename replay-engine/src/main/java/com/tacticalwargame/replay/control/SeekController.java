package com.tacticalwargame.replay.control;

import com.tacticalwargame.replay.core.ReplaySession;
import com.tacticalwargame.replay.event.EventPlayer;
import com.tacticalwargame.replay.event.EventTimeline;
import com.tacticalwargame.replay.model.KeyEventMarker;
import com.tacticalwargame.replay.model.ReplayEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SeekController {

    private final EventPlayer eventPlayer;

    public void seekToTime(ReplaySession session, long targetTimeMs) {
        log.debug("Seeking to time: {}ms for session: {}", targetTimeMs, session.getSessionId());

        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            throw new IllegalStateException("No timeline available for session");
        }

        long clampedTime = Math.max(0, Math.min(timeline.getTotalDurationMs(), targetTimeMs));

        int targetSequence = eventPlayer.findNearestEventSequence(timeline.getEvents(), clampedTime);
        seekToSequence(session, targetSequence);
    }

    public void seekToRound(ReplaySession session, int roundNumber) {
        log.debug("Seeking to round: {} for session: {}", roundNumber, session.getSessionId());

        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            throw new IllegalStateException("No timeline available for session");
        }

        int clampedRound = Math.max(1, Math.min(timeline.getTotalRounds(), roundNumber));
        int targetSequence = timeline.getFirstEventSequenceForRound(clampedRound);

        if (targetSequence >= 0) {
            seekToSequence(session, targetSequence);
        }
    }

    public void seekToSequence(ReplaySession session, int sequence) {
        log.debug("Seeking to sequence: {} for session: {}", sequence, session.getSessionId());

        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            throw new IllegalStateException("No timeline available for session");
        }

        int clampedSequence = Math.max(0, Math.min(timeline.getEventCount() - 1, sequence));

        boolean wasPlaying = session.isPlaying();
        if (wasPlaying) {
            session.setPaused(true);
        }

        try {
            session.rebuildStateAtSequence(clampedSequence);

            ReplayEvent event = timeline.getEventBySequence(clampedSequence);
            if (event != null) {
                session.getPlaybackState().setCurrentRelativeTimeMs(event.getRelativeTimeMs());
                session.getPlaybackState().setCurrentRound(event.getRoundNumber());
                session.getPlaybackState().setCurrentEventSequence(clampedSequence);
                session.getPlaybackState().setCurrentTimestamp(event.getEventTimestamp());
            }

            session.notifyStateChanged();

        } finally {
            if (wasPlaying) {
                session.setPaused(false);
            }
        }
    }

    public void seekToBeginning(ReplaySession session) {
        log.debug("Seeking to beginning for session: {}", session.getSessionId());
        seekToSequence(session, 0);
    }

    public void seekToEnd(ReplaySession session) {
        log.debug("Seeking to end for session: {}", session.getSessionId());

        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            throw new IllegalStateException("No timeline available for session");
        }

        seekToSequence(session, timeline.getEventCount() - 1);
    }

    public void seekForward(ReplaySession session, long deltaMs) {
        long currentTime = session.getPlaybackState().getCurrentRelativeTimeMs();
        seekToTime(session, currentTime + deltaMs);
    }

    public void seekBackward(ReplaySession session, long deltaMs) {
        long currentTime = session.getPlaybackState().getCurrentRelativeTimeMs();
        seekToTime(session, Math.max(0, currentTime - deltaMs));
    }

    public void nextFrame(ReplaySession session) {
        int currentSequence = session.getPlaybackState().getCurrentEventSequence();
        seekToSequence(session, currentSequence + 1);
    }

    public void previousFrame(ReplaySession session) {
        int currentSequence = session.getPlaybackState().getCurrentEventSequence();
        seekToSequence(session, Math.max(0, currentSequence - 1));
    }

    public void nextKeyEvent(ReplaySession session) {
        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            throw new IllegalStateException("No timeline available for session");
        }

        long currentTime = session.getPlaybackState().getCurrentRelativeTimeMs();
        KeyEventMarker nextKeyEvent = timeline.getNextKeyEvent(currentTime);

        if (nextKeyEvent != null) {
            seekToTime(session, nextKeyEvent.getRelativeTimeMs());
        }
    }

    public void previousKeyEvent(ReplaySession session) {
        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            throw new IllegalStateException("No timeline available for session");
        }

        long currentTime = session.getPlaybackState().getCurrentRelativeTimeMs();
        KeyEventMarker previousKeyEvent = timeline.getPreviousKeyEvent(currentTime);

        if (previousKeyEvent != null) {
            seekToTime(session, previousKeyEvent.getRelativeTimeMs());
        }
    }

    public void nextRound(ReplaySession session) {
        int currentRound = session.getPlaybackState().getCurrentRound();
        seekToRound(session, currentRound + 1);
    }

    public void previousRound(ReplaySession session) {
        int currentRound = session.getPlaybackState().getCurrentRound();
        seekToRound(session, Math.max(1, currentRound - 1));
    }

    public List<KeyEventMarker> getKeyEvents(ReplaySession session) {
        EventTimeline timeline = session.getTimeline();
        if (timeline == null) {
            return java.util.Collections.emptyList();
        }
        return timeline.getKeyEvents();
    }
}

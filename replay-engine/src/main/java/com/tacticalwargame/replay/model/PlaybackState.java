package com.tacticalwargame.replay.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlaybackState {

    private String sessionId;

    private String gameId;

    private volatile boolean isPlaying;

    private volatile boolean isPaused;

    private volatile boolean isStopped;

    private volatile double playbackSpeed;

    private volatile long currentRelativeTimeMs;

    private volatile int currentRound;

    private volatile int currentEventSequence;

    private volatile LocalDateTime currentTimestamp;

    private volatile String currentPlayerPerspective;

    private volatile Set<String> enabledEventTypes;

    private volatile boolean reversePlayback;

    private volatile int frameRate;

    private volatile long lastFrameTimeMs;

    private volatile long totalFramesRendered;

    private volatile long framesDropped;

    private volatile long bufferSize;

    private volatile long eventsInBuffer;

    private volatile PlaybackQuality quality;

    private volatile String statusMessage;

    private volatile LocalDateTime sessionStartTime;

    private volatile long playbackElapsedMs;

    public enum PlaybackQuality {
        LOW,
        MEDIUM,
        HIGH,
        ULTRA
    }

    public PlaybackState copy() {
        return PlaybackState.builder()
                .sessionId(this.sessionId)
                .gameId(this.gameId)
                .isPlaying(this.isPlaying)
                .isPaused(this.isPaused)
                .isStopped(this.isStopped)
                .playbackSpeed(this.playbackSpeed)
                .currentRelativeTimeMs(this.currentRelativeTimeMs)
                .currentRound(this.currentRound)
                .currentEventSequence(this.currentEventSequence)
                .currentTimestamp(this.currentTimestamp)
                .currentPlayerPerspective(this.currentPlayerPerspective)
                .enabledEventTypes(this.enabledEventTypes)
                .reversePlayback(this.reversePlayback)
                .frameRate(this.frameRate)
                .lastFrameTimeMs(this.lastFrameTimeMs)
                .totalFramesRendered(this.totalFramesRendered)
                .framesDropped(this.framesDropped)
                .bufferSize(this.bufferSize)
                .eventsInBuffer(this.eventsInBuffer)
                .quality(this.quality)
                .statusMessage(this.statusMessage)
                .sessionStartTime(this.sessionStartTime)
                .playbackElapsedMs(this.playbackElapsedMs)
                .build();
    }
}

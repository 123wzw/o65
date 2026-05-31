package com.tacticalwargame.replay.control;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.core.ReplaySession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpeedController {

    private final ReplayEngineProperties properties;

    private static final List<Double> STANDARD_SPEEDS = Arrays.asList(
            0.25, 0.5, 1.0, 2.0, 4.0, 8.0
    );

    public void setSpeed(ReplaySession session, double speed) {
        double clampedSpeed = clampSpeed(speed);
        log.debug("Setting playback speed to {}x for session: {}", clampedSpeed, session.getSessionId());
        session.getPlaybackState().setPlaybackSpeed(clampedSpeed);
    }

    public void increaseSpeed(ReplaySession session) {
        double currentSpeed = session.getPlaybackState().getPlaybackSpeed();
        int currentIndex = STANDARD_SPEEDS.indexOf(currentSpeed);

        if (currentIndex < STANDARD_SPEEDS.size() - 1) {
            setSpeed(session, STANDARD_SPEEDS.get(currentIndex + 1));
        } else {
            setSpeed(session, properties.getEngine().getMaxSpeed());
        }
    }

    public void decreaseSpeed(ReplaySession session) {
        double currentSpeed = session.getPlaybackState().getPlaybackSpeed();
        int currentIndex = STANDARD_SPEEDS.indexOf(currentSpeed);

        if (currentIndex > 0) {
            setSpeed(session, STANDARD_SPEEDS.get(currentIndex - 1));
        } else {
            setSpeed(session, properties.getEngine().getMinSpeed());
        }
    }

    public void resetSpeed(ReplaySession session) {
        setSpeed(session, properties.getEngine().getDefaultSpeed());
    }

    public void setSpeed025x(ReplaySession session) {
        setSpeed(session, 0.25);
    }

    public void setSpeed05x(ReplaySession session) {
        setSpeed(session, 0.5);
    }

    public void setSpeed1x(ReplaySession session) {
        setSpeed(session, 1.0);
    }

    public void setSpeed2x(ReplaySession session) {
        setSpeed(session, 2.0);
    }

    public void setSpeed4x(ReplaySession session) {
        setSpeed(session, 4.0);
    }

    public void setSpeed8x(ReplaySession session) {
        setSpeed(session, 8.0);
    }

    private double clampSpeed(double speed) {
        double minSpeed = properties.getEngine().getMinSpeed();
        double maxSpeed = properties.getEngine().getMaxSpeed();
        return Math.max(minSpeed, Math.min(maxSpeed, speed));
    }

    public List<Double> getAvailableSpeeds() {
        return STANDARD_SPEEDS;
    }

    public boolean isSpeedSupported(double speed) {
        return STANDARD_SPEEDS.contains(speed) ||
                (speed >= properties.getEngine().getMinSpeed() && speed <= properties.getEngine().getMaxSpeed());
    }
}

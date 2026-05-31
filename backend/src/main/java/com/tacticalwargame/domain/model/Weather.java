package com.tacticalwargame.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Weather {

    private UUID id;
    private WeatherType type;
    private int turnDuration;
    private int remainingTurns;
    private double visibilityModifier;
    private double movementModifier;
    private double damageModifier;

    public enum WeatherType {
        CLEAR,
        RAIN,
        STORM,
        FOG,
        SNOW,
        HEAT_WAVE
    }

    public static Weather createClear() {
        return Weather.builder()
                .id(UUID.randomUUID())
                .type(WeatherType.CLEAR)
                .turnDuration(5)
                .remainingTurns(5)
                .visibilityModifier(1.0)
                .movementModifier(1.0)
                .damageModifier(1.0)
                .build();
    }

    public static Weather createRain() {
        return Weather.builder()
                .id(UUID.randomUUID())
                .type(WeatherType.RAIN)
                .turnDuration(3)
                .remainingTurns(3)
                .visibilityModifier(0.8)
                .movementModifier(0.8)
                .damageModifier(0.9)
                .build();
    }

    public static Weather createStorm() {
        return Weather.builder()
                .id(UUID.randomUUID())
                .type(WeatherType.STORM)
                .turnDuration(2)
                .remainingTurns(2)
                .visibilityModifier(0.5)
                .movementModifier(0.5)
                .damageModifier(0.7)
                .build();
    }

    public static Weather createFog() {
        return Weather.builder()
                .id(UUID.randomUUID())
                .type(WeatherType.FOG)
                .turnDuration(4)
                .remainingTurns(4)
                .visibilityModifier(0.3)
                .movementModifier(0.9)
                .damageModifier(1.0)
                .build();
    }

    public static Weather createSnow() {
        return Weather.builder()
                .id(UUID.randomUUID())
                .type(WeatherType.SNOW)
                .turnDuration(4)
                .remainingTurns(4)
                .visibilityModifier(0.6)
                .movementModifier(0.6)
                .damageModifier(0.8)
                .build();
    }

    public static Weather createHeatWave() {
        return Weather.builder()
                .id(UUID.randomUUID())
                .type(WeatherType.HEAT_WAVE)
                .turnDuration(3)
                .remainingTurns(3)
                .visibilityModifier(1.1)
                .movementModifier(0.8)
                .damageModifier(1.2)
                .build();
    }

    public void decrementTurn() {
        if (remainingTurns > 0) {
            remainingTurns--;
        }
    }

    public boolean isExpired() {
        return remainingTurns <= 0;
    }
}

package com.tacticalwargame.domain.event;

import com.tacticalwargame.domain.model.Weather;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.UUID;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class WeatherChangedEvent extends DomainEvent {

    private Weather.WeatherType oldWeather;
    private Weather.WeatherType newWeather;

    public WeatherChangedEvent(UUID aggregateId, Long version, UUID gameId,
                               Weather.WeatherType oldWeather, Weather.WeatherType newWeather) {
        super(aggregateId, version, gameId);
        this.oldWeather = oldWeather;
        this.newWeather = newWeather;
    }
}

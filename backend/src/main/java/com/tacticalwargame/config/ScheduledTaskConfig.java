package com.tacticalwargame.config;

import com.tacticalwargame.application.game.GameStateService;
import com.tacticalwargame.application.game.TurnManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class ScheduledTaskConfig {

    private final TurnManager turnManager;
    private final GameStateService gameStateService;

    @Autowired
    public ScheduledTaskConfig(TurnManager turnManager, GameStateService gameStateService) {
        this.turnManager = turnManager;
        this.gameStateService = gameStateService;
    }

    @Scheduled(fixedRate = 5000)
    public void checkTurnTimeouts() {
        turnManager.checkTimeouts();
    }

    @Scheduled(fixedRateString = "${game.snapshot.time-interval-minutes:10}")
    public void createTimedSnapshots() {
        gameStateService.createTimedSnapshots();
    }
}

package com.tacticalwargame.ai.bot;

import com.tacticalwargame.ai.model.Action;
import com.tacticalwargame.ai.model.BotDifficulty;
import com.tacticalwargame.ai.model.GameState;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Bot {

    String getBotId();

    String getPlayerId();

    String getGameId();

    BotDifficulty getDifficulty();

    CompletableFuture<List<Action>> makeDecisions(GameState gameState);

    void initialize(String botId, String playerId, String gameId);

    void start();

    void pause();

    void resume();

    void stop();

    boolean isRunning();

    boolean isPaused();
}

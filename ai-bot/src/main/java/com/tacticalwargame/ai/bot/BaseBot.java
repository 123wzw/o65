package com.tacticalwargame.ai.bot;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.decision.*;
import com.tacticalwargame.ai.model.*;
import com.tacticalwargame.ai.pathfinding.MovementRangeCalculator;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.DecisionHistory;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Getter
@RequiredArgsConstructor
public abstract class BaseBot implements Bot {

    protected String botId;
    protected String playerId;
    protected String gameId;
    protected volatile boolean running;
    protected volatile boolean paused;

    protected final AIBotProperties properties;
    protected final MovementDecisionMaker movementDecisionMaker;
    protected final AttackDecisionMaker attackDecisionMaker;
    protected final TargetEvaluator targetEvaluator;
    protected final PositionEvaluator positionEvaluator;
    protected final ThreatAssessor threatAssessor;
    protected final MovementRangeCalculator movementRangeCalculator;
    protected final BotStateManager botStateManager;
    protected final DecisionHistory decisionHistory;

    @Override
    public void initialize(String botId, String playerId, String gameId) {
        this.botId = botId;
        this.playerId = playerId;
        this.gameId = gameId;
        this.running = false;
        this.paused = false;
        log.info("Bot initialized: botId={}, playerId={}, gameId={}", botId, playerId, gameId);
    }

    @Override
    public void start() {
        this.running = true;
        this.paused = false;
        log.info("Bot started: {}", botId);
    }

    @Override
    public void pause() {
        this.paused = true;
        log.info("Bot paused: {}", botId);
    }

    @Override
    public void resume() {
        this.paused = false;
        log.info("Bot resumed: {}", botId);
    }

    @Override
    public void stop() {
        this.running = false;
        this.paused = false;
        log.info("Bot stopped: {}", botId);
    }

    @Override
    @Async("botTaskExecutor")
    public CompletableFuture<List<Action>> makeDecisions(GameState gameState) {
        Instant startTime = Instant.now();
        List<Action> actions = new ArrayList<>();

        try {
            if (!running || paused) {
                log.debug("Bot {} is not running or paused, skipping decision", botId);
                return CompletableFuture.completedFuture(actions);
            }

            if (!playerId.equals(gameState.getCurrentPlayerId())) {
                log.debug("Not bot {}'s turn, current player: {}", botId, gameState.getCurrentPlayerId());
                return CompletableFuture.completedFuture(actions);
            }

            actions = CompletableFuture.supplyAsync(() -> generateActions(gameState))
                    .get(properties.getBot().getDecisionTimeoutMs(), TimeUnit.MILLISECONDS);

        } catch (TimeoutException e) {
            log.warn("Decision timeout for bot {} after {}ms", botId, properties.getBot().getDecisionTimeoutMs());
        } catch (Exception e) {
            log.error("Error making decisions for bot {}", botId, e);
        } finally {
            long duration = Duration.between(startTime, Instant.now()).toMillis();
            decisionHistory.recordDecision(botId, gameState.getTurnNumber(), actions, duration);
            log.debug("Bot {} made {} decisions in {}ms", botId, actions.size(), duration);
        }

        return CompletableFuture.completedFuture(actions);
    }

    protected List<Action> generateActions(GameState gameState) {
        List<Action> actions = new ArrayList<>();
        List<Unit> myUnits = gameState.getUnitsForPlayer(playerId);

        for (Unit unit : myUnits) {
            if (!unit.isAlive()) continue;

            if (applyRandomness()) {
                actions.add(Action.skip(unit.getId()));
                continue;
            }

            Action action = decideUnitAction(unit, gameState);
            if (action != null) {
                actions.add(action);
            }
        }

        return actions;
    }

    protected abstract Action decideUnitAction(Unit unit, GameState gameState);

    protected abstract boolean applyRandomness();

    protected abstract AIBotProperties.DifficultyLevel getDifficultyConfig();
}

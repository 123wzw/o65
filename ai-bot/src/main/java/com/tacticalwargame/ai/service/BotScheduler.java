package com.tacticalwargame.ai.service;

import com.tacticalwargame.ai.bot.Bot;
import com.tacticalwargame.ai.model.Action;
import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.GameStateSynchronizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotScheduler {

    private final BotLifecycleManager lifecycleManager;
    private final BotStateManager botStateManager;
    private final GameStateSynchronizer stateSynchronizer;
    private final ActionCommandSender actionCommandSender;

    private final Map<String, CompletableFuture<List<Action>>> pendingDecisions = new ConcurrentHashMap<>();

    @Async("botTaskExecutor")
    public CompletableFuture<Void> scheduleBotTurn(String botId, GameState gameState) {
        return CompletableFuture.runAsync(() -> {
            Bot bot = lifecycleManager.getBot(botId);
            if (bot == null) {
                log.warn("Bot not found for scheduling: {}", botId);
                return;
            }

            if (!bot.isRunning() || bot.isPaused()) {
                log.debug("Bot {} is not active, skipping turn", botId);
                return;
            }

            if (!stateSynchronizer.isCurrentPlayerTurn(bot, gameState)) {
                log.debug("Not bot {}'s turn, current player: {}", botId, gameState.getCurrentPlayerId());
                return;
            }

            try {
                stateSynchronizer.updateBotGameState(bot, gameState);

                CompletableFuture<List<Action>> decisionFuture = bot.makeDecisions(gameState);
                pendingDecisions.put(botId, decisionFuture);

                List<Action> actions = decisionFuture.join();
                
                botStateManager.incrementDecisionsMade(botId);

                executeActions(bot, actions);

            } catch (Exception e) {
                log.error("Error executing bot turn for {}", botId, e);
                botStateManager.updateStatus(botId, BotStateManager.BotStatus.ERROR);
            } finally {
                pendingDecisions.remove(botId);
            }
        });
    }

    @Async("botTaskExecutor")
    public CompletableFuture<Void> scheduleAllBotsForGame(String gameId, GameState gameState) {
        stateSynchronizer.synchronizeGameState(gameId, gameState);

        List<CompletableFuture<Void>> futures = lifecycleManager.getAllActiveBots().values().stream()
                .filter(bot -> gameId.equals(bot.getGameId()))
                .filter(Bot::isRunning)
                .map(bot -> scheduleBotTurn(bot.getBotId(), gameState))
                .toList();

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    private void executeActions(Bot bot, List<Action> actions) {
        if (actions == null || actions.isEmpty()) {
            log.debug("No actions to execute for bot {}", bot.getBotId());
            return;
        }

        log.info("Executing {} actions for bot {}", actions.size(), bot.getBotId());

        for (Action action : actions) {
            try {
                actionCommandSender.sendAction(bot.getGameId(), bot.getPlayerId(), action);
                log.debug("Sent action: {} for unit {}", action.getType(), action.getUnitId());
            } catch (Exception e) {
                log.error("Failed to send action for bot {}, action: {}", bot.getBotId(), action, e);
            }
        }
    }

    public void cancelPendingDecision(String botId) {
        CompletableFuture<List<Action>> future = pendingDecisions.remove(botId);
        if (future != null && !future.isDone()) {
            future.cancel(true);
            log.info("Cancelled pending decision for bot {}", botId);
        }
    }

    public boolean hasPendingDecision(String botId) {
        CompletableFuture<List<Action>> future = pendingDecisions.get(botId);
        return future != null && !future.isDone();
    }

    public int getPendingDecisionCount() {
        return (int) pendingDecisions.values().stream()
                .filter(f -> !f.isDone())
                .count();
    }
}

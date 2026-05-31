package com.tacticalwargame.ai.state;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.Action;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Slf4j
@Component
@RequiredArgsConstructor
public class DecisionHistory {

    private final AIBotProperties properties;
    private final Map<String, Deque<DecisionRecord>> history = new ConcurrentHashMap<>();

    public void recordDecision(String botId, int turnNumber, List<Action> actions, long decisionTimeMs) {
        DecisionRecord record = new DecisionRecord(
                botId,
                turnNumber,
                actions,
                decisionTimeMs,
                Instant.now()
        );

        history.computeIfAbsent(botId, k -> new ConcurrentLinkedDeque<>())
                .addLast(record);

        trimHistory(botId);

        if (decisionTimeMs > properties.getPerformance().getSlowDecisionThresholdMs()) {
            log.warn("Slow decision detected for bot {}: {}ms, turn: {}, actions: {}",
                    botId, decisionTimeMs, turnNumber, actions.size());
        }
    }

    public List<DecisionRecord> getBotHistory(String botId) {
        Deque<DecisionRecord> botHistory = history.get(botId);
        return botHistory != null ? new ArrayList<>(botHistory) : Collections.emptyList();
    }

    public List<DecisionRecord> getBotHistory(String botId, int lastN) {
        List<DecisionRecord> allHistory = getBotHistory(botId);
        if (allHistory.size() <= lastN) {
            return allHistory;
        }
        return allHistory.subList(allHistory.size() - lastN, allHistory.size());
    }

    public DecisionStatistics getStatistics(String botId) {
        List<DecisionRecord> records = getBotHistory(botId);
        if (records.isEmpty()) {
            return new DecisionStatistics(0, 0, 0, 0, 0);
        }

        int totalDecisions = records.size();
        long totalTime = 0;
        long maxTime = 0;
        long minTime = Long.MAX_VALUE;
        int totalActions = 0;

        for (DecisionRecord record : records) {
            totalTime += record.decisionTimeMs();
            maxTime = Math.max(maxTime, record.decisionTimeMs());
            minTime = Math.min(minTime, record.decisionTimeMs());
            totalActions += record.actions().size();
        }

        return new DecisionStatistics(
                totalDecisions,
                totalActions,
                (double) totalTime / totalDecisions,
                maxTime,
                minTime
        );
    }

    public void clearHistory(String botId) {
        history.remove(botId);
        log.info("Cleared decision history for bot: {}", botId);
    }

    public void clearAllHistory() {
        history.clear();
        log.info("Cleared all decision history");
    }

    private void trimHistory(String botId) {
        Deque<DecisionRecord> botHistory = history.get(botId);
        int maxSize = properties.getPerformance().getMaxDecisionHistory();
        while (botHistory != null && botHistory.size() > maxSize) {
            botHistory.pollFirst();
        }
    }

    public Map<String, DecisionStatistics> getAllStatistics() {
        Map<String, DecisionStatistics> stats = new HashMap<>();
        for (String botId : history.keySet()) {
            stats.put(botId, getStatistics(botId));
        }
        return stats;
    }

    public record DecisionRecord(
            String botId,
            int turnNumber,
            List<Action> actions,
            long decisionTimeMs,
            Instant timestamp
    ) {}

    public record DecisionStatistics(
            int totalDecisions,
            int totalActions,
            double averageDecisionTimeMs,
            long maxDecisionTimeMs,
            long minDecisionTimeMs
    ) {}
}

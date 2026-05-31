package com.tacticalwargame.ai.service;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.DecisionHistory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
public class BotPerformanceMonitor {

    private final AIBotProperties properties;
    private final BotStateManager botStateManager;
    private final DecisionHistory decisionHistory;
    private final BotRegistrationService registrationService;
    private final BotScheduler botScheduler;

    private final AtomicLong totalDecisionsProcessed = new AtomicLong(0);
    private final AtomicLong totalActionsExecuted = new AtomicLong(0);
    private final Map<String, Long> slowDecisions = new ConcurrentHashMap<>();
    private Instant startTime;

    @Scheduled(fixedRateString = "${ai-bot.performance.metrics-interval-ms:5000}")
    public void collectMetrics() {
        if (!properties.getPerformance().isMonitorEnabled()) {
            return;
        }

        PerformanceMetrics metrics = generateMetrics();
        logMetrics(metrics);
    }

    public PerformanceMetrics generateMetrics() {
        PerformanceMetrics metrics = new PerformanceMetrics();
        
        metrics.setTimestamp(Instant.now());
        metrics.setUptime(Duration.between(getStartTime(), Instant.now()));
        metrics.setTotalRegisteredBots(registrationService.getRegisteredBotCount());
        metrics.setActiveBots((int) botStateManager.getAllBotStates().values().stream()
                .filter(s -> s.getStatus() == BotStateManager.BotStatus.RUNNING)
                .count());
        metrics.setPausedBots((int) botStateManager.getAllBotStates().values().stream()
                .filter(s -> s.getStatus() == BotStateManager.BotStatus.PAUSED)
                .count());
        metrics.setPendingDecisions(botScheduler.getPendingDecisionCount());
        metrics.setTotalDecisionsProcessed(totalDecisionsProcessed.get());
        metrics.setTotalActionsExecuted(totalActionsExecuted.get());

        DecisionHistory.DecisionStatistics overallStats = calculateOverallStatistics();
        metrics.setAverageDecisionTimeMs(overallStats.averageDecisionTimeMs());
        metrics.setMaxDecisionTimeMs(overallStats.maxDecisionTimeMs());
        metrics.setMinDecisionTimeMs(overallStats.minDecisionTimeMs());

        metrics.setSlowDecisionCount(slowDecisions.size());
        metrics.setDifficultyDistribution(registrationService.getDifficultyDistribution());

        return metrics;
    }

    private DecisionHistory.DecisionStatistics calculateOverallStatistics() {
        Map<String, DecisionHistory.DecisionStatistics> allStats = decisionHistory.getAllStatistics();
        
        if (allStats.isEmpty()) {
            return new DecisionHistory.DecisionStatistics(0, 0, 0, 0, 0);
        }

        int totalDecisions = 0;
        int totalActions = 0;
        long totalTime = 0;
        long maxTime = 0;
        long minTime = Long.MAX_VALUE;

        for (DecisionHistory.DecisionStatistics stats : allStats.values()) {
            totalDecisions += stats.totalDecisions();
            totalActions += stats.totalActions();
            totalTime += (long) (stats.averageDecisionTimeMs() * stats.totalDecisions());
            maxTime = Math.max(maxTime, stats.maxDecisionTimeMs());
            minTime = Math.min(minTime, stats.minDecisionTimeMs());
        }

        double avgTime = totalDecisions > 0 ? (double) totalTime / totalDecisions : 0.0;
        
        return new DecisionHistory.DecisionStatistics(
                totalDecisions,
                totalActions,
                avgTime,
                maxTime,
                minTime
        );
    }

    public void recordDecisionProcessed(String botId, long decisionTimeMs, int actionCount) {
        totalDecisionsProcessed.incrementAndGet();
        totalActionsExecuted.addAndGet(actionCount);

        if (decisionTimeMs > properties.getPerformance().getSlowDecisionThresholdMs()) {
            slowDecisions.put(botId + "-" + System.currentTimeMillis(), decisionTimeMs);
            log.warn("Slow decision recorded for bot {}: {}ms", botId, decisionTimeMs);
        }
    }

    public void resetMetrics() {
        totalDecisionsProcessed.set(0);
        totalActionsExecuted.set(0);
        slowDecisions.clear();
        startTime = Instant.now();
        decisionHistory.clearAllHistory();
        log.info("Performance metrics reset");
    }

    public BotPerformanceReport generatePerformanceReport() {
        PerformanceMetrics currentMetrics = generateMetrics();
        Map<String, DecisionHistory.DecisionStatistics> botStats = decisionHistory.getAllStatistics();
        Map<String, BotStateManager.BotState> botStates = botStateManager.getAllBotStates();

        return new BotPerformanceReport(
                currentMetrics,
                botStats,
                botStates,
                Instant.now()
        );
    }

    private void logMetrics(PerformanceMetrics metrics) {
        log.info("\n" +
                "            AI Bot Performance Metrics:\n" +
                "            Uptime: {}s\n" +
                "            Bots - Registered: {}, Active: {}, Paused: {}\n" +
                "            Decisions - Total: {}, Pending: {}, Avg Time: {}ms, Max: {}ms\n" +
                "            Actions - Total: {}\n" +
                "            Slow Decisions: {}",
                metrics.getUptime().getSeconds(),
                metrics.getTotalRegisteredBots(),
                metrics.getActiveBots(),
                metrics.getPausedBots(),
                metrics.getTotalDecisionsProcessed(),
                metrics.getPendingDecisions(),
                String.format("%.2f", metrics.getAverageDecisionTimeMs()),
                metrics.getMaxDecisionTimeMs(),
                metrics.getTotalActionsExecuted(),
                metrics.getSlowDecisionCount()
        );
    }

    private Instant getStartTime() {
        if (startTime == null) {
            startTime = Instant.now();
        }
        return startTime;
    }

    public static class PerformanceMetrics {
        private Instant timestamp;
        private Duration uptime;
        private int totalRegisteredBots;
        private int activeBots;
        private int pausedBots;
        private int pendingDecisions;
        private long totalDecisionsProcessed;
        private long totalActionsExecuted;
        private double averageDecisionTimeMs;
        private long maxDecisionTimeMs;
        private long minDecisionTimeMs;
        private int slowDecisionCount;
        private Map<String, Integer> difficultyDistribution = new HashMap<>();

        public Instant getTimestamp() { return timestamp; }
        public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
        public Duration getUptime() { return uptime; }
        public void setUptime(Duration uptime) { this.uptime = uptime; }
        public int getTotalRegisteredBots() { return totalRegisteredBots; }
        public void setTotalRegisteredBots(int totalRegisteredBots) { this.totalRegisteredBots = totalRegisteredBots; }
        public int getActiveBots() { return activeBots; }
        public void setActiveBots(int activeBots) { this.activeBots = activeBots; }
        public int getPausedBots() { return pausedBots; }
        public void setPausedBots(int pausedBots) { this.pausedBots = pausedBots; }
        public int getPendingDecisions() { return pendingDecisions; }
        public void setPendingDecisions(int pendingDecisions) { this.pendingDecisions = pendingDecisions; }
        public long getTotalDecisionsProcessed() { return totalDecisionsProcessed; }
        public void setTotalDecisionsProcessed(long totalDecisionsProcessed) { this.totalDecisionsProcessed = totalDecisionsProcessed; }
        public long getTotalActionsExecuted() { return totalActionsExecuted; }
        public void setTotalActionsExecuted(long totalActionsExecuted) { this.totalActionsExecuted = totalActionsExecuted; }
        public double getAverageDecisionTimeMs() { return averageDecisionTimeMs; }
        public void setAverageDecisionTimeMs(double averageDecisionTimeMs) { this.averageDecisionTimeMs = averageDecisionTimeMs; }
        public long getMaxDecisionTimeMs() { return maxDecisionTimeMs; }
        public void setMaxDecisionTimeMs(long maxDecisionTimeMs) { this.maxDecisionTimeMs = maxDecisionTimeMs; }
        public long getMinDecisionTimeMs() { return minDecisionTimeMs; }
        public void setMinDecisionTimeMs(long minDecisionTimeMs) { this.minDecisionTimeMs = minDecisionTimeMs; }
        public int getSlowDecisionCount() { return slowDecisionCount; }
        public void setSlowDecisionCount(int slowDecisionCount) { this.slowDecisionCount = slowDecisionCount; }
        public Map<String, Integer> getDifficultyDistribution() { return difficultyDistribution; }
        public void setDifficultyDistribution(Map<String, Integer> difficultyDistribution) { this.difficultyDistribution = difficultyDistribution; }
    }

    public record BotPerformanceReport(
            PerformanceMetrics metrics,
            Map<String, DecisionHistory.DecisionStatistics> botStatistics,
            Map<String, BotStateManager.BotState> botStates,
            Instant generatedAt
    ) {}
}

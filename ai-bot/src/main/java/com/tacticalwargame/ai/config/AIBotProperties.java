package com.tacticalwargame.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "ai-bot")
public class AIBotProperties {

    private BotConfig bot = new BotConfig();
    private DifficultyConfig difficulty = new DifficultyConfig();
    private HeuristicConfig heuristic = new HeuristicConfig();
    private PathfindingConfig pathfinding = new PathfindingConfig();
    private WebSocketConfig websocket = new WebSocketConfig();
    private PerformanceConfig performance = new PerformanceConfig();
    private SchedulingConfig scheduling = new SchedulingConfig();

    @Data
    public static class BotConfig {
        private int maxInstances = 20;
        private long decisionTimeoutMs = 3000;
        private long cleanupIntervalMs = 60000;
    }

    @Data
    public static class DifficultyConfig {
        private DifficultyLevel easy = new DifficultyLevel(0.8, 1, 0.3, 0.4);
        private DifficultyLevel medium = new DifficultyLevel(0.4, 2, 0.6, 0.6);
        private DifficultyLevel hard = new DifficultyLevel(0.1, 3, 0.8, 0.8);
    }

    @Data
    public static class DifficultyLevel {
        private double randomnessFactor;
        private int lookAheadDepth;
        private double aggressionLevel;
        private double defenseLevel;

        public DifficultyLevel() {}

        public DifficultyLevel(double randomnessFactor, int lookAheadDepth, double aggressionLevel, double defenseLevel) {
            this.randomnessFactor = randomnessFactor;
            this.lookAheadDepth = lookAheadDepth;
            this.aggressionLevel = aggressionLevel;
            this.defenseLevel = defenseLevel;
        }
    }

    @Data
    public static class HeuristicConfig {
        private double unitValueWeight = 1.0;
        private double terrainAdvantageWeight = 0.8;
        private double distanceWeight = 0.6;
        private double healthWeight = 0.9;
        private double teamCoordinationWeight = 0.5;
    }

    @Data
    public static class PathfindingConfig {
        private double defaultTerrainCost = 1.0;
        private int maxIterations = 10000;
    }

    @Data
    public static class WebSocketConfig {
        private String serverUrl = "ws://localhost:8080/ws/game";
        private int reconnectAttempts = 5;
        private long reconnectDelayMs = 3000;
        private long connectionTimeoutMs = 10000;
    }

    @Data
    public static class PerformanceConfig {
        private boolean monitorEnabled = true;
        private long metricsIntervalMs = 5000;
        private int maxDecisionHistory = 1000;
        private long slowDecisionThresholdMs = 1000;
    }

    @Data
    public static class SchedulingConfig {
        private int threadPoolSize = 20;
        private int queueCapacity = 100;
    }
}

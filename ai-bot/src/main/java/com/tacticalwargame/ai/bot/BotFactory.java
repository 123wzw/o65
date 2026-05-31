package com.tacticalwargame.ai.bot;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.decision.*;
import com.tacticalwargame.ai.model.BotDifficulty;
import com.tacticalwargame.ai.pathfinding.MovementRangeCalculator;
import com.tacticalwargame.ai.state.BotStateManager;
import com.tacticalwargame.ai.state.DecisionHistory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BotFactory {

    private final AIBotProperties properties;
    private final MovementDecisionMaker movementDecisionMaker;
    private final AttackDecisionMaker attackDecisionMaker;
    private final TargetEvaluator targetEvaluator;
    private final PositionEvaluator positionEvaluator;
    private final ThreatAssessor threatAssessor;
    private final MovementRangeCalculator movementRangeCalculator;
    private final BotStateManager botStateManager;
    private final DecisionHistory decisionHistory;

    public Bot createBot(BotDifficulty difficulty, String botId, String playerId, String gameId) {
        Bot bot = switch (difficulty) {
            case EASY -> createEasyBot();
            case MEDIUM -> createMediumBot();
            case HARD -> createHardBot();
        };
        
        bot.initialize(botId, playerId, gameId);
        log.info("Created {} bot: {} for player {} in game {}", difficulty, botId, playerId, gameId);
        return bot;
    }

    private EasyBot createEasyBot() {
        return new EasyBot(
                properties,
                movementDecisionMaker,
                attackDecisionMaker,
                targetEvaluator,
                positionEvaluator,
                threatAssessor,
                movementRangeCalculator,
                botStateManager,
                decisionHistory
        );
    }

    private MediumBot createMediumBot() {
        return new MediumBot(
                properties,
                movementDecisionMaker,
                attackDecisionMaker,
                targetEvaluator,
                positionEvaluator,
                threatAssessor,
                movementRangeCalculator,
                botStateManager,
                decisionHistory
        );
    }

    private HardBot createHardBot() {
        return new HardBot(
                properties,
                movementDecisionMaker,
                attackDecisionMaker,
                targetEvaluator,
                positionEvaluator,
                threatAssessor,
                movementRangeCalculator,
                botStateManager,
                decisionHistory
        );
    }
}

package com.tacticalwargame.application.service;

import com.tacticalwargame.domain.model.AiDifficultyConfig;
import com.tacticalwargame.infrastructure.persistence.AiDifficultyConfigEntity;
import com.tacticalwargame.infrastructure.persistence.AiDifficultyConfigRepository;
import com.tacticalwargame.infrastructure.persistence.PlayerAiHistoryEntity;
import com.tacticalwargame.infrastructure.persistence.PlayerAiHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AiDifficultyService {

    private final AiDifficultyConfigRepository difficultyConfigRepository;
    private final PlayerAiHistoryRepository historyRepository;

    private static final double WIN_RATE_HIGH_THRESHOLD = 0.7;
    private static final double WIN_RATE_LOW_THRESHOLD = 0.3;
    private static final double ADJUSTMENT_FACTOR = 0.1;
    private static final int MIN_GAMES_FOR_ADJUSTMENT = 5;

    @Autowired
    public AiDifficultyService(AiDifficultyConfigRepository difficultyConfigRepository,
                                PlayerAiHistoryRepository historyRepository) {
        this.difficultyConfigRepository = difficultyConfigRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public AiDifficultyConfig getDifficultyConfig(String difficultyLevel) {
        return difficultyConfigRepository.findByDifficultyLevel(difficultyLevel)
                .map(this::toDomain)
                .orElseGet(() -> getDefaultDifficulty());
    }

    @Transactional(readOnly = true)
    public AiDifficultyConfig getAdjustedDifficultyForPlayer(UUID playerId, String baseDifficulty) {
        AiDifficultyConfig baseConfig = getDifficultyConfig(baseDifficulty);
        return calculateAdjustedDifficulty(playerId, baseConfig);
    }

    private AiDifficultyConfig calculateAdjustedDifficulty(UUID playerId, AiDifficultyConfig baseConfig) {
        Long totalGames = historyRepository.countGamesByPlayerAndDifficulty(
                playerId, baseConfig.getDifficultyLevel());

        if (totalGames < MIN_GAMES_FOR_ADJUSTMENT) {
            return baseConfig;
        }

        Long wins = historyRepository.countWinsByPlayerAndDifficulty(
                playerId, baseConfig.getDifficultyLevel());

        double winRate = (double) wins / totalGames;

        double aggressivenessAdjustment = 0.0;
        double cooperationAdjustment = 0.0;

        if (winRate > WIN_RATE_HIGH_THRESHOLD) {
            aggressivenessAdjustment = ADJUSTMENT_FACTOR;
            cooperationAdjustment = ADJUSTMENT_FACTOR * 0.5;
        } else if (winRate < WIN_RATE_LOW_THRESHOLD) {
            aggressivenessAdjustment = -ADJUSTMENT_FACTOR;
            cooperationAdjustment = -ADJUSTMENT_FACTOR * 0.5;
        }

        Double playerAggressiveness = historyRepository.getAverageAggressivenessByPlayerAndDifficulty(
                playerId, baseConfig.getDifficultyLevel());

        Double playerCooperation = historyRepository.getAverageCooperationByPlayerAndDifficulty(
                playerId, baseConfig.getDifficultyLevel());

        if (playerAggressiveness != null && playerAggressiveness > 0.7) {
            aggressivenessAdjustment += ADJUSTMENT_FACTOR * 0.3;
        }

        if (playerCooperation != null && playerCooperation > 0.7) {
            cooperationAdjustment += ADJUSTMENT_FACTOR * 0.3;
        }

        double adjustedAggressiveness = clamp(baseConfig.getAggressivenessBase() + aggressivenessAdjustment);
        double adjustedCooperation = clamp(baseConfig.getCooperationBase() + cooperationAdjustment);

        return AiDifficultyConfig.builder()
                .id(baseConfig.getId())
                .difficultyLevel(baseConfig.getDifficultyLevel() + "_ADJUSTED")
                .aggressivenessBase(adjustedAggressiveness)
                .cooperationBase(adjustedCooperation)
                .decisionSpeedMs(baseConfig.getDecisionSpeedMs())
                .visionBonus(baseConfig.getVisionBonus())
                .damageBonus(baseConfig.getDamageBonus())
                .defenseBonus(baseConfig.getDefenseBonus())
                .allowFlanking(baseConfig.getAllowFlanking())
                .allowEncirclement(baseConfig.getAllowEncirclement())
                .allowFocusFire(baseConfig.getAllowFocusFire())
                .allowRetreat(baseConfig.getAllowRetreat())
                .build();
    }

    private double clamp(double value) {
        return Math.max(0.1, Math.min(1.0, value));
    }

    @Transactional
    public void recordGameResult(UUID playerId, String aiDifficulty, UUID gameId,
                                  String result, int turns,
                                  int playerUnitsDestroyed, int aiUnitsDestroyed,
                                  int playerDamageDealt, int aiDamageDealt,
                                  double aggressivenessScore, double cooperationScore) {
        PlayerAiHistoryEntity history = PlayerAiHistoryEntity.builder()
                .playerId(playerId)
                .aiDifficulty(aiDifficulty)
                .gameId(gameId)
                .gameMode("AI_MATCH")
                .result(result)
                .turns(turns)
                .playerUnitsDestroyed(playerUnitsDestroyed)
                .aiUnitsDestroyed(aiUnitsDestroyed)
                .playerDamageDealt(playerDamageDealt)
                .aiDamageDealt(aiDamageDealt)
                .aggressivenessScore(aggressivenessScore)
                .cooperationScore(cooperationScore)
                .build();

        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public double getPlayerWinRate(UUID playerId, String difficulty) {
        Long totalGames = historyRepository.countGamesByPlayerAndDifficulty(playerId, difficulty);
        if (totalGames == 0) return 0.5;

        Long wins = historyRepository.countWinsByPlayerAndDifficulty(playerId, difficulty);
        return (double) wins / totalGames;
    }

    private AiDifficultyConfig getDefaultDifficulty() {
        return AiDifficultyConfig.builder()
                .difficultyLevel("NORMAL")
                .aggressivenessBase(0.5)
                .cooperationBase(0.5)
                .decisionSpeedMs(1000)
                .visionBonus(0)
                .damageBonus(1.0)
                .defenseBonus(1.0)
                .allowFlanking(false)
                .allowEncirclement(false)
                .allowFocusFire(true)
                .allowRetreat(true)
                .build();
    }

    private AiDifficultyConfig toDomain(AiDifficultyConfigEntity entity) {
        return AiDifficultyConfig.builder()
                .id(entity.getId())
                .difficultyLevel(entity.getDifficultyLevel())
                .aggressivenessBase(entity.getAggressivenessBase())
                .cooperationBase(entity.getCooperationBase())
                .decisionSpeedMs(entity.getDecisionSpeedMs())
                .visionBonus(entity.getVisionBonus())
                .damageBonus(entity.getDamageBonus())
                .defenseBonus(entity.getDefenseBonus())
                .allowFlanking(entity.getAllowFlanking())
                .allowEncirclement(entity.getAllowEncirclement())
                .allowFocusFire(entity.getAllowFocusFire())
                .allowRetreat(entity.getAllowRetreat())
                .build();
    }
}

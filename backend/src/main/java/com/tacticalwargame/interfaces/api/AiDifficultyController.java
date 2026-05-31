package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.service.AiDifficultyService;
import com.tacticalwargame.domain.model.AiDifficultyConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai-difficulty")
@CrossOrigin(origins = "*")
public class AiDifficultyController {

    private final AiDifficultyService aiDifficultyService;

    @Autowired
    public AiDifficultyController(AiDifficultyService aiDifficultyService) {
        this.aiDifficultyService = aiDifficultyService;
    }

    @GetMapping("/config/{difficulty}")
    public ResponseEntity<AiDifficultyConfig> getDifficultyConfig(@PathVariable String difficulty) {
        return ResponseEntity.ok(aiDifficultyService.getDifficultyConfig(difficulty));
    }

    @GetMapping("/adjusted/{playerId}/{baseDifficulty}")
    public ResponseEntity<AiDifficultyConfig> getAdjustedDifficulty(
            @PathVariable String playerId,
            @PathVariable String baseDifficulty) {
        return ResponseEntity.ok(aiDifficultyService.getAdjustedDifficultyForPlayer(
                UUID.fromString(playerId), baseDifficulty));
    }

    @GetMapping("/win-rate/{playerId}/{difficulty}")
    public ResponseEntity<Map<String, Object>> getPlayerWinRate(
            @PathVariable String playerId,
            @PathVariable String difficulty) {
        double winRate = aiDifficultyService.getPlayerWinRate(
                UUID.fromString(playerId), difficulty);
        return ResponseEntity.ok(Map.of(
                "playerId", playerId,
                "difficulty", difficulty,
                "winRate", winRate
        ));
    }

    @PostMapping("/record-game")
    public ResponseEntity<Void> recordGameResult(@RequestBody Map<String, Object> request) {
        aiDifficultyService.recordGameResult(
                UUID.fromString((String) request.get("playerId")),
                (String) request.get("aiDifficulty"),
                UUID.fromString((String) request.get("gameId")),
                (String) request.get("result"),
                (Integer) request.getOrDefault("turns", 0),
                (Integer) request.getOrDefault("playerUnitsDestroyed", 0),
                (Integer) request.getOrDefault("aiUnitsDestroyed", 0),
                (Integer) request.getOrDefault("playerDamageDealt", 0),
                (Integer) request.getOrDefault("aiDamageDealt", 0),
                ((Number) request.getOrDefault("aggressivenessScore", 0.5)).doubleValue(),
                ((Number) request.getOrDefault("cooperationScore", 0.5)).doubleValue()
        );
        return ResponseEntity.ok().build();
    }
}

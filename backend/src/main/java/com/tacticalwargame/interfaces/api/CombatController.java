package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.combat.CombatEngine;
import com.tacticalwargame.application.game.GameStateService;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.domain.model.Position;
import com.tacticalwargame.interfaces.dto.ApiResponse;
import com.tacticalwargame.interfaces.dto.AoEAttackRequest;
import com.tacticalwargame.interfaces.dto.AoEAttackResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/combat")
public class CombatController {

    private final CombatEngine combatEngine;
    private final GameStateService gameStateService;

    @Autowired
    public CombatController(CombatEngine combatEngine, GameStateService gameStateService) {
        this.combatEngine = combatEngine;
        this.gameStateService = gameStateService;
    }

    @PostMapping("/aoe")
    public ResponseEntity<ApiResponse<AoEAttackResponse>> executeAoEAttack(
            @RequestBody AoEAttackRequest request,
            @AuthenticationPrincipal UUID playerId) {

        Game game = gameStateService.getGame(request.getGameId());
        if (game == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Game not found"));
        }

        if (!game.getCurrentPlayerId().equals(playerId)) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Not your turn"));
        }

        CombatEngine.AoEResult result = combatEngine.executeAoEAttack(
                game,
                request.getAttackerId(),
                request.getCenterPosition(),
                request.getRadius(),
                request.getBaseDamage(),
                request.isIgnoreCover()
        );

        if (!result.isSuccess()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(result.getReason()));
        }

        gameStateService.saveGame(game);

        AoEAttackResponse response = AoEAttackResponse.builder()
                .success(true)
                .attackerId(result.getAttackerId())
                .centerPosition(result.getCenterPosition())
                .radius(result.getRadius())
                .damageResults(result.getDamageResults())
                .eventSequenceNumber(result.getEventSequenceNumber())
                .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/aoe/cover-positions")
    public ResponseEntity<ApiResponse<List<Position>>> getAoECoverPositions(
            @RequestParam UUID gameId,
            @RequestParam int centerX,
            @RequestParam int centerY,
            @RequestParam int radius) {

        Game game = gameStateService.getGame(gameId);
        if (game == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Game not found"));
        }

        Position center = new Position(centerX, centerY);
        List<Position> coverPositions = combatEngine.getAoECoverPositions(game, center, radius);

        return ResponseEntity.ok(ApiResponse.success(coverPositions));
    }
}

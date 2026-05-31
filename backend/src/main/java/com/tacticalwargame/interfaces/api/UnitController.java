package com.tacticalwargame.interfaces.api;

import com.tacticalwargame.application.combat.CombatEngine;
import com.tacticalwargame.application.combat.TrajectoryCalculator;
import com.tacticalwargame.application.combat.VisionCalculator;
import com.tacticalwargame.application.game.GameStateService;
import com.tacticalwargame.application.game.SynchronizationService;
import com.tacticalwargame.domain.model.Game;
import com.tacticalwargame.domain.model.Position;
import com.tacticalwargame.domain.model.Unit;
import com.tacticalwargame.interfaces.dto.*;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/games/{gameId}/units")
public class UnitController {

    private final GameStateService gameStateService;
    private final CombatEngine combatEngine;
    private final TrajectoryCalculator trajectoryCalculator;
    private final VisionCalculator visionCalculator;
    private final SynchronizationService synchronizationService;

    @Autowired
    public UnitController(GameStateService gameStateService,
                          CombatEngine combatEngine,
                          TrajectoryCalculator trajectoryCalculator,
                          VisionCalculator visionCalculator,
                          SynchronizationService synchronizationService) {
        this.gameStateService = gameStateService;
        this.combatEngine = combatEngine;
        this.trajectoryCalculator = trajectoryCalculator;
        this.visionCalculator = visionCalculator;
        this.synchronizationService = synchronizationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UnitResponse>>> getUnits(@PathVariable UUID gameId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            List<UnitResponse> units = game.getUnits().values().stream()
                    .map(this::toUnitResponse)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(ApiResponse.success(units));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get units: " + e.getMessage()));
        }
    }

    @GetMapping("/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponse>> getUnit(@PathVariable UUID gameId, @PathVariable UUID unitId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            Unit unit = game.getUnit(unitId);
            if (unit == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(ApiResponse.success(toUnitResponse(unit)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get unit: " + e.getMessage()));
        }
    }

    @GetMapping("/player/{playerId}")
    public ResponseEntity<ApiResponse<List<UnitResponse>>> getPlayerUnits(
            @PathVariable UUID gameId,
            @PathVariable UUID playerId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            List<UnitResponse> units = game.getUnitsForPlayer(playerId).stream()
                    .map(this::toUnitResponse)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(ApiResponse.success(units));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get player units: " + e.getMessage()));
        }
    }

    @PostMapping("/move")
    public ResponseEntity<ApiResponse<CombatEngine.CombatResult>> moveUnit(
            @PathVariable UUID gameId,
            @Valid @RequestBody MoveUnitRequest request) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            Position targetPosition = new Position(request.getTargetX(), request.getTargetY());
            CombatEngine.CombatResult result = combatEngine.moveUnit(game, request.getUnitId(), targetPosition);

            if (result.isSuccess()) {
                synchronizationService.broadcastCombatResult(gameId, result);
                gameStateService.saveGame(game);
                return ResponseEntity.ok(ApiResponse.success("Unit moved successfully", result));
            } else {
                return ResponseEntity.badRequest().body(ApiResponse.error(result.getReason()));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to move unit: " + e.getMessage()));
        }
    }

    @PostMapping("/attack")
    public ResponseEntity<ApiResponse<CombatEngine.CombatResult>> attackUnit(
            @PathVariable UUID gameId,
            @Valid @RequestBody AttackUnitRequest request) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            CombatEngine.CombatResult result = combatEngine.attackUnit(game, request.getAttackerId(), request.getTargetId());

            if (result.isSuccess()) {
                synchronizationService.broadcastCombatResult(gameId, result);
                gameStateService.saveGame(game);
                return ResponseEntity.ok(ApiResponse.success("Attack successful", result));
            } else {
                return ResponseEntity.badRequest().body(ApiResponse.error(result.getReason()));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to attack unit: " + e.getMessage()));
        }
    }

    @GetMapping("/{unitId}/reachable-positions")
    public ResponseEntity<ApiResponse<List<Position>>> getReachablePositions(
            @PathVariable UUID gameId,
            @PathVariable UUID unitId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            Unit unit = game.getUnit(unitId);
            if (unit == null) {
                return ResponseEntity.notFound().build();
            }

            int effectiveMoveRange = (int) (unit.getMoveRange() * game.getCurrentWeather().getMovementModifier());
            Map<Position, Unit> unitPositions = game.getUnits().values().stream()
                    .filter(u -> u.getStatus() != Unit.UnitStatus.DESTROYED)
                    .collect(Collectors.toMap(Unit::getPosition, u -> u));

            List<Position> reachable = trajectoryCalculator.getReachablePositions(
                    unit.getPosition(), effectiveMoveRange, game.getGameMap(), unitPositions);

            return ResponseEntity.ok(ApiResponse.success(reachable));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get reachable positions: " + e.getMessage()));
        }
    }

    @GetMapping("/{unitId}/visible-enemies")
    public ResponseEntity<ApiResponse<List<UnitResponse>>> getVisibleEnemies(
            @PathVariable UUID gameId,
            @PathVariable UUID unitId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            Unit unit = game.getUnit(unitId);
            if (unit == null) {
                return ResponseEntity.notFound().build();
            }

            int visionRange;
            switch (unit.getType()) {
                case INFANTRY: visionRange = 4; break;
                case TANK: visionRange = 5; break;
                case ARTILLERY: visionRange = 3; break;
                case RECON: visionRange = 8; break;
                case AIR_SUPPORT: visionRange = 10; break;
                default: visionRange = 0; break;
            }

            Map<Position, Unit> unitPositions = game.getUnits().values().stream()
                    .filter(u -> u.getStatus() != Unit.UnitStatus.DESTROYED)
                    .collect(Collectors.toMap(Unit::getPosition, u -> u));

            VisionCalculator.VisionResult visionResult = visionCalculator.calculateVisibility(
                    unit.getPosition(),
                    visionRange,
                    game.getGameMap(),
                    game.getCurrentWeather(),
                    unitPositions,
                    unit.getOwnerId()
            );

            List<UnitResponse> visibleEnemies = visionResult.getVisibleEnemyUnits().stream()
                    .map(this::toUnitResponse)
                    .collect(Collectors.toList());

            return ResponseEntity.ok(ApiResponse.success(visibleEnemies));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to get visible enemies: " + e.getMessage()));
        }
    }

    @GetMapping("/can-move")
    public ResponseEntity<ApiResponse<Boolean>> canMove(
            @PathVariable UUID gameId,
            @RequestParam UUID unitId,
            @RequestParam int targetX,
            @RequestParam int targetY) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            Position targetPosition = new Position(targetX, targetY);
            boolean canMove = combatEngine.canUnitMove(game, unitId, targetPosition);

            return ResponseEntity.ok(ApiResponse.success(canMove));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to check move: " + e.getMessage()));
        }
    }

    @GetMapping("/can-attack")
    public ResponseEntity<ApiResponse<Boolean>> canAttack(
            @PathVariable UUID gameId,
            @RequestParam UUID attackerId,
            @RequestParam UUID targetId) {
        try {
            Game game = gameStateService.getGame(gameId);
            if (game == null) {
                return ResponseEntity.notFound().build();
            }

            boolean canAttack = combatEngine.canUnitAttack(game, attackerId, targetId);

            return ResponseEntity.ok(ApiResponse.success(canAttack));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Failed to check attack: " + e.getMessage()));
        }
    }

    private UnitResponse toUnitResponse(Unit unit) {
        return UnitResponse.builder()
                .unitId(unit.getId())
                .name(unit.getName())
                .type(unit.getType().name())
                .x(unit.getPosition().getX())
                .y(unit.getPosition().getY())
                .health(unit.getHealth())
                .maxHealth(unit.getMaxHealth())
                .attack(unit.getAttack())
                .defense(unit.getDefense())
                .moveRange(unit.getMoveRange())
                .attackRange(unit.getAttackRange())
                .ownerId(unit.getOwnerId())
                .status(unit.getStatus().name())
                .hasMoved(unit.isHasMoved())
                .hasAttacked(unit.isHasAttacked())
                .build();
    }
}

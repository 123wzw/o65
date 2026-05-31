package com.tacticalwargame.application.combat;

import com.tacticalwargame.domain.event.UnitDestroyedEvent;
import com.tacticalwargame.domain.model.*;
import com.tacticalwargame.domain.repository.EventSourcingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CombatEngine {

    private final TrajectoryCalculator trajectoryCalculator;
    private final VisionCalculator visionCalculator;
    private final DamageCalculator damageCalculator;
    private final EventSourcingRepository<Unit> unitRepository;
    private final com.tacticalwargame.infrastructure.messaging.MessageService messageService;

    public CombatEngine(TrajectoryCalculator trajectoryCalculator,
                        VisionCalculator visionCalculator,
                        DamageCalculator damageCalculator,
                        EventSourcingRepository<Unit> unitRepository,
                        com.tacticalwargame.infrastructure.messaging.MessageService messageService) {
        this.trajectoryCalculator = trajectoryCalculator;
        this.visionCalculator = visionCalculator;
        this.damageCalculator = damageCalculator;
        this.unitRepository = unitRepository;
        this.messageService = messageService;
    }

    @Transactional
    public CombatResult moveUnit(Game game, UUID unitId, Position targetPosition) {
        Unit unit = game.getUnit(unitId);
        if (unit == null) {
            return CombatResult.invalid("Unit not found");
        }

        if (unit.getOwnerId() != game.getCurrentPlayerId()) {
            return CombatResult.invalid("Not your unit");
        }

        if (unit.getStatus() != Unit.UnitStatus.ACTIVE) {
            return CombatResult.invalid("Unit is not active");
        }

        if (unit.isHasMoved()) {
            return CombatResult.invalid("Unit has already moved this turn");
        }

        Map<Position, Unit> unitPositions = getUnitPositionMap(game);

        if (unitPositions.containsKey(targetPosition) &&
                unitPositions.get(targetPosition).getStatus() != Unit.UnitStatus.DESTROYED) {
            return CombatResult.invalid("Target position is occupied");
        }

        if (!game.getGameMap().isPassable(targetPosition)) {
            return CombatResult.invalid("Target position is impassable");
        }

        int effectiveMoveRange = (int) (unit.getMoveRange() * game.getCurrentWeather().getMovementModifier());
        if (!trajectoryCalculator.getReachablePositions(
                unit.getPosition(), effectiveMoveRange, game.getGameMap(), unitPositions)
                .contains(targetPosition)) {
            return CombatResult.invalid("Target position is out of move range");
        }

        Position oldPosition = unit.getPosition();
        unit.move(targetPosition, game.getId());
        unitRepository.save(unit);

        Long eventSequence = unit.getUncommittedEvents().isEmpty() ? null :
                unit.getUncommittedEvents().get(unit.getUncommittedEvents().size() - 1).getSequenceNumber();

        messageService.notifyUnitMoved(game.getId(), unitId, unit, eventSequence);

        return CombatResult.builder()
                .success(true)
                .actionType(CombatActionType.MOVE)
                .unitId(unitId)
                .oldPosition(oldPosition)
                .newPosition(targetPosition)
                .eventSequenceNumber(eventSequence)
                .build();
    }

    @Transactional
    public CombatResult attackUnit(Game game, UUID attackerId, UUID targetId) {
        Unit attacker = game.getUnit(attackerId);
        Unit target = game.getUnit(targetId);

        if (attacker == null || target == null) {
            return CombatResult.invalid("Unit not found");
        }

        if (attacker.getOwnerId() != game.getCurrentPlayerId()) {
            return CombatResult.invalid("Not your unit");
        }

        if (attacker.getOwnerId().equals(target.getOwnerId())) {
            return CombatResult.invalid("Cannot attack your own unit");
        }

        if (attacker.getStatus() != Unit.UnitStatus.ACTIVE) {
            return CombatResult.invalid("Attacker is not active");
        }

        if (target.getStatus() == Unit.UnitStatus.DESTROYED) {
            return CombatResult.invalid("Target is already destroyed");
        }

        if (attacker.isHasAttacked()) {
            return CombatResult.invalid("Unit has already attacked this turn");
        }

        double distance = attacker.getPosition().distanceTo(target.getPosition());
        if (distance > attacker.getAttackRange()) {
            return CombatResult.invalid("Target is out of attack range");
        }

        Map<Position, Unit> unitPositions = getUnitPositionMap(game);
        TrajectoryCalculator.TrajectoryResult trajectory =
                trajectoryCalculator.calculateTrajectory(
                        attacker.getPosition(), target.getPosition(), game.getGameMap(), unitPositions);

        if (trajectory.isBlocked()) {
            return CombatResult.invalid("Line of sight is blocked");
        }

        Terrain targetTerrain = game.getGameMap().getTerrainAt(target.getPosition());
        boolean isFlanking = checkFlanking(game, attacker, target);

        DamageCalculator.DamageResult damageResult = damageCalculator.calculateDamage(
                attacker, target, targetTerrain, game.getCurrentWeather(), distance, isFlanking);

        if (!damageResult.isValid()) {
            return CombatResult.invalid(damageResult.getReason());
        }

        int finalDamage = damageCalculator.calculateHealingDamage(damageResult.getFinalDamage(), target);

        attacker.attack(targetId, finalDamage, game.getId());
        target.takeDamage(finalDamage, game.getId());

        unitRepository.save(attacker);
        unitRepository.save(target);

        Long attackerEventSequence = attacker.getUncommittedEvents().isEmpty() ? null :
                attacker.getUncommittedEvents().get(attacker.getUncommittedEvents().size() - 1).getSequenceNumber();
        Long targetEventSequence = target.getUncommittedEvents().isEmpty() ? null :
                target.getUncommittedEvents().get(target.getUncommittedEvents().size() - 1).getSequenceNumber();

        messageService.notifyUnitAttacked(game.getId(), attackerId, targetId, damageResult, attackerEventSequence);
        messageService.notifyUnitDamaged(game.getId(), targetId, damageResult, targetEventSequence);

        if (target.getStatus() == Unit.UnitStatus.DESTROYED) {
            messageService.notifyUnitDestroyed(game.getId(), targetId, targetEventSequence);
        }

        return CombatResult.builder()
                .success(true)
                .actionType(CombatActionType.ATTACK)
                .unitId(attackerId)
                .targetUnitId(targetId)
                .damage(finalDamage)
                .damageResult(damageResult)
                .trajectoryResult(trajectory)
                .targetDestroyed(target.getStatus() == Unit.UnitStatus.DESTROYED)
                .eventSequenceNumber(targetEventSequence)
                .build();
    }

    @Transactional
    public CombatResult unitAutoAttack(Game game, Unit attacker) {
        Map<Position, Unit> unitPositions = getUnitPositionMap(game);

        Unit bestTarget = null;
        double bestScore = Double.MIN_VALUE;

        for (Unit potentialTarget : game.getUnits().values()) {
            if (potentialTarget.getOwnerId().equals(attacker.getOwnerId())) {
                continue;
            }
            if (potentialTarget.getStatus() == Unit.UnitStatus.DESTROYED) {
                continue;
            }

            double distance = attacker.getPosition().distanceTo(potentialTarget.getPosition());
            if (distance > attacker.getAttackRange()) {
                continue;
            }

            TrajectoryCalculator.TrajectoryResult trajectory =
                    trajectoryCalculator.calculateTrajectory(
                            attacker.getPosition(), potentialTarget.getPosition(), game.getGameMap(), unitPositions);

            if (trajectory.isBlocked()) {
                continue;
            }

            double healthRatio = (double) potentialTarget.getHealth() / potentialTarget.getMaxHealth();
            double score = (1 - healthRatio) * 100 - distance;

            if (score > bestScore) {
                bestScore = score;
                bestTarget = potentialTarget;
            }
        }

        if (bestTarget != null) {
            return attackUnit(game, attacker.getId(), bestTarget.getId());
        }

        return CombatResult.invalid("No valid targets found");
    }

    private Map<Position, Unit> getUnitPositionMap(Game game) {
        Map<Position, Unit> positionMap = new HashMap<>();
        for (Unit unit : game.getUnits().values()) {
            if (unit.getStatus() != Unit.UnitStatus.DESTROYED) {
                positionMap.put(unit.getPosition(), unit);
            }
        }
        return positionMap;
    }

    private boolean checkFlanking(Game game, Unit attacker, Unit defender) {
        for (Unit unit : game.getUnits().values()) {
            if (unit.getOwnerId().equals(attacker.getOwnerId())
                    && !unit.getId().equals(attacker.getId())
                    && unit.getStatus() == Unit.UnitStatus.ACTIVE) {
                Position facing = new Position(
                        defender.getPosition().getX() + (attacker.getPosition().getX() - defender.getPosition().getX()),
                        defender.getPosition().getY() + (attacker.getPosition().getY() - defender.getPosition().getY())
                );
                if (damageCalculator.isFlankingAttack(unit.getPosition(), defender.getPosition(), facing)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean canUnitMove(Game game, UUID unitId, Position targetPosition) {
        Unit unit = game.getUnit(unitId);
        if (unit == null || unit.isHasMoved() || unit.getStatus() != Unit.UnitStatus.ACTIVE) {
            return false;
        }

        Map<Position, Unit> unitPositions = getUnitPositionMap(game);
        int effectiveMoveRange = (int) (unit.getMoveRange() * game.getCurrentWeather().getMovementModifier());

        return trajectoryCalculator.getReachablePositions(
                unit.getPosition(), effectiveMoveRange, game.getGameMap(), unitPositions)
                .contains(targetPosition);
    }

    public boolean canUnitAttack(Game game, UUID attackerId, UUID targetId) {
        Unit attacker = game.getUnit(attackerId);
        Unit target = game.getUnit(targetId);

        if (attacker == null || target == null) {
            return false;
        }
        if (attacker.isHasAttacked() || attacker.getStatus() != Unit.UnitStatus.ACTIVE) {
            return false;
        }
        if (target.getStatus() == Unit.UnitStatus.DESTROYED) {
            return false;
        }
        if (attacker.getOwnerId().equals(target.getOwnerId())) {
            return false;
        }

        double distance = attacker.getPosition().distanceTo(target.getPosition());
        if (distance > attacker.getAttackRange()) {
            return false;
        }

        Map<Position, Unit> unitPositions = getUnitPositionMap(game);
        TrajectoryCalculator.TrajectoryResult trajectory =
                trajectoryCalculator.calculateTrajectory(
                        attacker.getPosition(), target.getPosition(), game.getGameMap(), unitPositions);

        return !trajectory.isBlocked();
    }

    public enum CombatActionType {
        MOVE,
        ATTACK,
        DEFEND,
        SPECIAL
    }

    @Transactional
    public AoEResult executeAoEAttack(Game game, UUID attackerId, Position centerPosition,
                                      int radius, int baseDamage, boolean ignoreCover) {
        Unit attacker = game.getUnit(attackerId);
        if (attacker == null || attacker.getStatus() != Unit.UnitStatus.ACTIVE) {
            return AoEResult.invalid("Attacker not found or not active");
        }

        if (attacker.isHasAttacked()) {
            return AoEResult.invalid("Unit has already attacked this turn");
        }

        Map<Position, Unit> unitPositions = getUnitPositionMap(game);
        Map<UUID, AoEDamageResult> damageResults = new HashMap<>();
        Map<UUID, Integer> finalDamages = new HashMap<>();

        for (Unit target : game.getUnits().values()) {
            if (target.getOwnerId().equals(attacker.getOwnerId())) continue;
            if (target.getStatus() == Unit.UnitStatus.DESTROYED) continue;

            double distance = centerPosition.distanceTo(target.getPosition());
            if (distance > radius) continue;

            Terrain targetTerrain = game.getGameMap().getTerrainAt(target.getPosition());
            Weather weather = game.getCurrentWeather();

            double distanceFactor = 1.0 - (distance / radius) * 0.5;
            int adjustedDamage = (int) (baseDamage * distanceFactor);

            DamageCalculator.DamageResult damageResult = damageCalculator.simulateDamage(
                    adjustedDamage,
                    target.getDefense(),
                    targetTerrain != null ? targetTerrain.getDefenseBonus() : 0,
                    ignoreCover ? 0 : (targetTerrain != null ? targetTerrain.getCoverBonus() : 0),
                    weather,
                    distance,
                    radius
            );

            if (!damageResult.isValid()) continue;

            int finalDamage = damageCalculator.calculateHealingDamage(damageResult.getFinalDamage(), target);
            damageResults.put(target.getId(), new AoEDamageResult(target.getId(), damageResult, finalDamage));
            finalDamages.put(target.getId(), finalDamage);

            target.takeDamage(finalDamage, game.getId());
            unitRepository.save(target);
        }

        attacker.aoeAttack(centerPosition, game.getId());
        unitRepository.save(attacker);

        Long eventSequence = attacker.getUncommittedEvents().isEmpty() ? null :
                attacker.getUncommittedEvents().get(attacker.getUncommittedEvents().size() - 1).getSequenceNumber();

        for (Map.Entry<UUID, AoEDamageResult> entry : damageResults.entrySet()) {
            UUID targetId = entry.getKey();
            AoEDamageResult result = entry.getValue();
            Unit target = game.getUnit(targetId);
            
            messageService.notifyUnitDamaged(game.getId(), targetId, result.damageResult, eventSequence);
            
            if (target != null && target.getStatus() == Unit.UnitStatus.DESTROYED) {
                messageService.notifyUnitDestroyed(game.getId(), targetId, eventSequence);
            }
        }

        return AoEResult.builder()
                .success(true)
                .attackerId(attackerId)
                .centerPosition(centerPosition)
                .radius(radius)
                .damageResults(new ArrayList<>(damageResults.values()))
                .eventSequenceNumber(eventSequence)
                .build();
    }

    public List<Position> getAoECoverPositions(Game game, Position center, int radius) {
        List<Position> coveredPositions = new ArrayList<>();
        GameMap map = game.getGameMap();
        
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                Position pos = new Position(center.getX() + dx, center.getY() + dy);
                if (pos.distanceTo(center) > radius) continue;
                if (!map.isInBounds(pos)) continue;
                
                Terrain terrain = map.getTerrainAt(pos);
                if (terrain != null && terrain.getCoverBonus() > 0) {
                    coveredPositions.add(pos);
                }
            }
        }
        
        return coveredPositions;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CombatResult {
        private boolean success;
        private CombatActionType actionType;
        private UUID unitId;
        private UUID targetUnitId;
        private Position oldPosition;
        private Position newPosition;
        private int damage;
        private DamageCalculator.DamageResult damageResult;
        private TrajectoryCalculator.TrajectoryResult trajectoryResult;
        private boolean targetDestroyed;
        private String reason;
        private Long eventSequenceNumber;

        public static CombatResult invalid(String reason) {
            return CombatResult.builder()
                    .success(false)
                    .reason(reason)
                    .build();
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class AoEDamageResult {
        private UUID targetUnitId;
        private DamageCalculator.DamageResult damageResult;
        private int finalDamage;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class AoEResult {
        private boolean success;
        private UUID attackerId;
        private Position centerPosition;
        private int radius;
        private java.util.List<AoEDamageResult> damageResults;
        private String reason;
        private Long eventSequenceNumber;

        public static AoEResult invalid(String reason) {
            return AoEResult.builder()
                    .success(false)
                    .reason(reason)
                    .build();
        }
    }
}

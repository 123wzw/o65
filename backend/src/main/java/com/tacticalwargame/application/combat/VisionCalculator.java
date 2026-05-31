package com.tacticalwargame.application.combat;

import com.tacticalwargame.domain.model.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class VisionCalculator {

    private final TrajectoryCalculator trajectoryCalculator;

    public VisionCalculator(TrajectoryCalculator trajectoryCalculator) {
        this.trajectoryCalculator = trajectoryCalculator;
    }

    public VisionResult calculateVisibility(Position observer, int visionRange,
                                            GameMap gameMap, Weather weather,
                                            Map<Position, Unit> unitPositions,
                                            UUID observingPlayerId) {
        Set<Position> visiblePositions = new HashSet<>();
        Set<Position> fogOfWar = new HashSet<>();
        Map<Position, VisibilityLevel> visibilityMap = new HashMap<>();

        double visibilityModifier = weather.getVisibilityModifier();
        int effectiveRange = (int) (visionRange * visibilityModifier);

        for (int x = 0; x < gameMap.getWidth(); x++) {
            for (int y = 0; y < gameMap.getHeight(); y++) {
                Position current = new Position(x, y);
                double distance = observer.distanceTo(current);

                if (distance > effectiveRange) {
                    fogOfWar.add(current);
                    visibilityMap.put(current, VisibilityLevel.HIDDEN);
                    continue;
                }

                if (current.equals(observer)) {
                    visiblePositions.add(current);
                    visibilityMap.put(current, VisibilityLevel.FULL);
                    continue;
                }

                TrajectoryCalculator.TrajectoryResult losResult =
                        trajectoryCalculator.calculateTrajectory(observer, current, gameMap, Map.of());

                if (losResult.isBlocked()) {
                    fogOfWar.add(current);
                    visibilityMap.put(current, VisibilityLevel.HIDDEN);
                } else {
                    VisibilityLevel level = calculateVisibilityLevel(distance, effectiveRange, weather);
                    visiblePositions.add(current);
                    visibilityMap.put(current, level);
                }
            }
        }

        Set<Unit> visibleUnits = unitPositions.values().stream()
                .filter(unit -> !unit.getOwnerId().equals(observingPlayerId))
                .filter(unit -> unit.getStatus() != Unit.UnitStatus.DESTROYED)
                .filter(unit -> visibilityMap.getOrDefault(unit.getPosition(), VisibilityLevel.HIDDEN) != VisibilityLevel.HIDDEN)
                .collect(Collectors.toSet());

        return VisionResult.builder()
                .observerPosition(observer)
                .effectiveRange(effectiveRange)
                .visiblePositions(visiblePositions)
                .fogOfWar(fogOfWar)
                .visibilityMap(visibilityMap)
                .visibleEnemyUnits(visibleUnits)
                .build();
    }

    public Set<Position> getVisiblePositions(Position observer, int visionRange,
                                             GameMap gameMap, Weather weather) {
        return calculateVisibility(observer, visionRange, gameMap, weather, Map.of(), null)
                .getVisiblePositions();
    }

    public boolean canSee(Position observer, Position target, int visionRange,
                          GameMap gameMap, Weather weather) {
        double visibilityModifier = weather.getVisibilityModifier();
        int effectiveRange = (int) (visionRange * visibilityModifier);

        if (observer.distanceTo(target) > effectiveRange) {
            return false;
        }

        return trajectoryCalculator.hasLineOfSight(observer, target, gameMap);
    }

    public Set<Unit> findVisibleEnemyUnits(UUID playerId, GameMap gameMap,
                                           List<Unit> playerUnits, Map<Position, Unit> allUnits,
                                           Weather weather) {
        Set<Unit> allVisible = new HashSet<>();

        for (Unit unit : playerUnits) {
            if (unit.getStatus() == Unit.UnitStatus.DESTROYED) {
                continue;
            }

            int visionRange = getVisionRangeForUnitType(unit.getType());
            VisionResult result = calculateVisibility(
                    unit.getPosition(),
                    visionRange,
                    gameMap,
                    weather,
                    allUnits,
                    playerId
            );

            allVisible.addAll(result.getVisibleEnemyUnits());
        }

        return allVisible;
    }

    private int getVisionRangeForUnitType(Unit.UnitType type) {
        switch (type) {
            case INFANTRY: return 4;
            case TANK: return 5;
            case ARTILLERY: return 3;
            case RECON: return 8;
            case AIR_SUPPORT: return 10;
            default: return 0;
        }
    }

    private VisibilityLevel calculateVisibilityLevel(double distance, int maxRange, Weather weather) {
        double ratio = distance / maxRange;
        double weatherModifier = weather.getVisibilityModifier();

        if (ratio < 0.3 * weatherModifier) {
            return VisibilityLevel.FULL;
        } else if (ratio < 0.7 * weatherModifier) {
            return VisibilityLevel.PARTIAL;
        } else {
            return VisibilityLevel.LOW;
        }
    }

    public enum VisibilityLevel {
        FULL,
        PARTIAL,
        LOW,
        HIDDEN
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class VisionResult {
        private Position observerPosition;
        private int effectiveRange;
        private Set<Position> visiblePositions;
        private Set<Position> fogOfWar;
        private Map<Position, VisibilityLevel> visibilityMap;
        private Set<Unit> visibleEnemyUnits;
    }
}

package com.tacticalwargame.application.combat;

import com.tacticalwargame.domain.model.GameMap;
import com.tacticalwargame.domain.model.Position;
import com.tacticalwargame.domain.model.Terrain;
import com.tacticalwargame.domain.model.Unit;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class TrajectoryCalculator {

    public TrajectoryResult calculateTrajectory(Position from, Position to, GameMap gameMap, Map<Position, Unit> unitPositions) {
        if (!gameMap.isValidPosition(from) || !gameMap.isValidPosition(to)) {
            return TrajectoryResult.invalid("Invalid positions");
        }

        List<Position> path = getLinePath(from, to);
        List<Position> blockedBy = new ArrayList<>();
        boolean blocked = false;
        Position blockingPosition = null;

        for (int i = 1; i < path.size() - 1; i++) {
            Position current = path.get(i);
            Terrain terrain = gameMap.getTerrainAt(current);

            if (terrain != null && terrain.isBlocksVision()) {
                blocked = true;
                blockingPosition = current;
                blockedBy.add(current);
                break;
            }

            Unit unitAtPosition = unitPositions.get(current);
            if (unitAtPosition != null && unitAtPosition.getStatus() != Unit.UnitStatus.DESTROYED) {
                blocked = true;
                blockingPosition = current;
                blockedBy.add(current);
                break;
            }
        }

        return TrajectoryResult.builder()
                .valid(true)
                .blocked(blocked)
                .path(path)
                .blockedBy(blockedBy)
                .blockingPosition(blockingPosition)
                .distance(from.distanceTo(to))
                .build();
    }

    public boolean hasLineOfSight(Position from, Position to, GameMap gameMap) {
        TrajectoryResult result = calculateTrajectory(from, to, gameMap, Map.of());
        return result.isValid() && !result.isBlocked();
    }

    public List<Position> getLinePath(Position from, Position to) {
        List<Position> path = new ArrayList<>();
        int x0 = from.getX();
        int y0 = from.getY();
        int x1 = to.getX();
        int y1 = to.getY();

        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            path.add(new Position(x0, y0));

            if (x0 == x1 && y0 == y1) {
                break;
            }

            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x0 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y0 += sy;
            }
        }

        return path;
    }

    public boolean isInRange(Position from, Position to, int range) {
        double distance = from.distanceTo(to);
        return distance <= range;
    }

    public List<Position> getReachablePositions(Position start, int moveRange, GameMap gameMap, Map<Position, Unit> unitPositions) {
        List<Position> reachable = new ArrayList<>();
        boolean[][] visited = new boolean[gameMap.getWidth()][gameMap.getHeight()];
        double[][] cost = new double[gameMap.getWidth()][gameMap.getHeight()];

        for (int i = 0; i < gameMap.getWidth(); i++) {
            for (int j = 0; j < gameMap.getHeight(); j++) {
                cost[i][j] = Double.MAX_VALUE;
            }
        }

        cost[start.getX()][start.getY()] = 0;
        dfsReachable(start, start, moveRange, gameMap, unitPositions, visited, cost, reachable);

        return reachable;
    }

    private void dfsReachable(Position current, Position start, double remainingRange,
                              GameMap gameMap, Map<Position, Unit> unitPositions,
                              boolean[][] visited, double[][] cost, List<Position> reachable) {
        if (remainingRange < 0) {
            return;
        }

        if (!current.equals(start) && !visited[current.getX()][current.getY()]) {
            visited[current.getX()][current.getY()] = true;
            reachable.add(current);
        }

        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] dir : directions) {
            Position next = new Position(current.getX() + dir[0], current.getY() + dir[1]);

            if (!gameMap.isValidPosition(next)) {
                continue;
            }

            if (!gameMap.isPassable(next)) {
                continue;
            }

            Unit unitAtNext = unitPositions.get(next);
            if (unitAtNext != null && unitAtNext.getStatus() != Unit.UnitStatus.DESTROYED) {
                continue;
            }

            Terrain terrain = gameMap.getTerrainAt(next);
            double moveCost = terrain.getMovementCost();
            double newCost = cost[current.getX()][current.getY()] + moveCost;

            if (newCost < cost[next.getX()][next.getY()] && newCost <= remainingRange + moveCost) {
                cost[next.getX()][next.getY()] = newCost;
                dfsReachable(next, start, remainingRange - moveCost, gameMap, unitPositions, visited, cost, reachable);
            }
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TrajectoryResult {
        private boolean valid;
        private boolean blocked;
        private List<Position> path;
        private List<Position> blockedBy;
        private Position blockingPosition;
        private double distance;
        private String reason;

        public static TrajectoryResult invalid(String reason) {
            return TrajectoryResult.builder()
                    .valid(false)
                    .reason(reason)
                    .build();
        }
    }
}

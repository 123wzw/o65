package com.tacticalwargame.ai.pathfinding;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.GameMap;
import com.tacticalwargame.ai.model.Position;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class MovementRangeCalculator {

    private final AIBotProperties properties;

    public List<Position> getReachablePositions(Unit unit, GameMap gameMap) {
        return getReachablePositions(unit.getPosition(), unit.getMoveRange(), gameMap);
    }

    public List<Position> getReachablePositions(Position start, int maxRange, GameMap gameMap) {
        if (!gameMap.isValidPosition(start)) {
            return Collections.emptyList();
        }

        Map<Position, Double> costMap = new HashMap<>();
        PriorityQueue<PositionCost> queue = new PriorityQueue<>(
                Comparator.comparingDouble(PositionCost::getCost));

        List<Position> reachable = new ArrayList<>();
        double defaultTerrainCost = properties.getPathfinding().getDefaultTerrainCost();

        costMap.put(start, 0.0);
        queue.add(new PositionCost(start, 0.0));

        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        int maxIterations = properties.getPathfinding().getMaxIterations();
        int iterations = 0;

        while (!queue.isEmpty() && iterations < maxIterations) {
            iterations++;
            PositionCost current = queue.poll();
            Position currentPos = current.getPosition();
            double currentCost = current.getCost();

            if (currentCost > costMap.getOrDefault(currentPos, Double.MAX_VALUE)) {
                continue;
            }

            if (currentCost <= maxRange && !currentPos.equals(start)) {
                reachable.add(currentPos);
            }

            for (int[] dir : directions) {
                Position neighbor = currentPos.add(dir[0], dir[1]);

                if (!gameMap.isValidPosition(neighbor) || !gameMap.isPassable(neighbor)) {
                    continue;
                }

                double terrainCost = gameMap.getMovementCost(neighbor);
                if (terrainCost == Double.MAX_VALUE) {
                    terrainCost = defaultTerrainCost * 10;
                }

                double newCost = currentCost + terrainCost;

                if (newCost <= maxRange && newCost < costMap.getOrDefault(neighbor, Double.MAX_VALUE)) {
                    costMap.put(neighbor, newCost);
                    queue.add(new PositionCost(neighbor, newCost));
                }
            }
        }

        return reachable;
    }

    public Map<Position, Double> getReachablePositionsWithCost(Position start, int maxRange, GameMap gameMap) {
        if (!gameMap.isValidPosition(start)) {
            return Collections.emptyMap();
        }

        Map<Position, Double> costMap = new HashMap<>();
        PriorityQueue<PositionCost> queue = new PriorityQueue<>(
                Comparator.comparingDouble(PositionCost::getCost));

        costMap.put(start, 0.0);
        queue.add(new PositionCost(start, 0.0));

        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        int maxIterations = properties.getPathfinding().getMaxIterations();
        int iterations = 0;

        while (!queue.isEmpty() && iterations < maxIterations) {
            iterations++;
            PositionCost current = queue.poll();
            Position currentPos = current.getPosition();
            double currentCost = current.getCost();

            if (currentCost > costMap.getOrDefault(currentPos, Double.MAX_VALUE)) {
                continue;
            }

            for (int[] dir : directions) {
                Position neighbor = currentPos.add(dir[0], dir[1]);

                if (!gameMap.isValidPosition(neighbor) || !gameMap.isPassable(neighbor)) {
                    continue;
                }

                double terrainCost = gameMap.getMovementCost(neighbor);
                double newCost = currentCost + terrainCost;

                if (newCost <= maxRange && newCost < costMap.getOrDefault(neighbor, Double.MAX_VALUE)) {
                    costMap.put(neighbor, newCost);
                    queue.add(new PositionCost(neighbor, newCost));
                }
            }
        }

        costMap.remove(start);
        return costMap;
    }

    public boolean isPositionReachable(Unit unit, Position target, GameMap gameMap) {
        List<Position> reachable = getReachablePositions(unit, gameMap);
        return reachable.contains(target);
    }

    public double getCostToPosition(Position start, Position target, GameMap gameMap) {
        Map<Position, Double> costMap = getReachablePositionsWithCost(
                start, Integer.MAX_VALUE, gameMap);
        return costMap.getOrDefault(target, Double.MAX_VALUE);
    }

    private static class PositionCost {
        private final Position position;
        private final double cost;

        public PositionCost(Position position, double cost) {
            this.position = position;
            this.cost = cost;
        }

        public Position getPosition() {
            return position;
        }

        public double getCost() {
            return cost;
        }
    }
}

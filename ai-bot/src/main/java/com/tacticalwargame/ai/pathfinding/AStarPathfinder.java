package com.tacticalwargame.ai.pathfinding;

import com.tacticalwargame.ai.config.AIBotProperties;
import com.tacticalwargame.ai.model.GameMap;
import com.tacticalwargame.ai.model.Position;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class AStarPathfinder {

    private final AIBotProperties properties;

    private static final int[][] DIRECTIONS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    public List<Position> findPath(Position start, Position goal, GameMap gameMap) {
        return findPath(start, goal, gameMap, Double.MAX_VALUE);
    }

    public List<Position> findPath(Position start, Position goal, GameMap gameMap, double maxCost) {
        if (!gameMap.isValidPosition(start) || !gameMap.isValidPosition(goal)) {
            return Collections.emptyList();
        }

        if (!gameMap.isPassable(goal)) {
            return Collections.emptyList();
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingDouble(Node::getF));
        Map<Position, Node> closedSet = new HashMap<>();
        Map<Position, Node> allNodes = new HashMap<>();

        Node startNode = new Node(start, null, 0, heuristic(start, goal));
        openSet.add(startNode);
        allNodes.put(start, startNode);

        int iterations = 0;
        int maxIterations = properties.getPathfinding().getMaxIterations();

        while (!openSet.isEmpty() && iterations < maxIterations) {
            iterations++;
            Node current = openSet.poll();

            if (current.getPosition().equals(goal)) {
                return reconstructPath(current);
            }

            closedSet.put(current.getPosition(), current);

            for (int[] dir : DIRECTIONS) {
                Position neighborPos = current.getPosition().add(dir[0], dir[1]);

                if (!gameMap.isValidPosition(neighborPos) || !gameMap.isPassable(neighborPos)) {
                    continue;
                }

                if (closedSet.containsKey(neighborPos)) {
                    continue;
                }

                double moveCost = getMoveCost(current.getPosition(), neighborPos, gameMap);
                double tentativeG = current.getG() + moveCost;

                if (tentativeG > maxCost) {
                    continue;
                }

                Node neighbor = allNodes.get(neighborPos);

                if (neighbor == null || tentativeG < neighbor.getG()) {
                    double h = heuristic(neighborPos, goal);
                    neighbor = new Node(neighborPos, current, tentativeG, h);
                    allNodes.put(neighborPos, neighbor);
                    openSet.add(neighbor);
                }
            }
        }

        if (iterations >= maxIterations) {
            log.warn("A* pathfinding reached max iterations: {}", maxIterations);
        }

        return Collections.emptyList();
    }

    public double calculatePathCost(Position start, Position goal, GameMap gameMap) {
        List<Position> path = findPath(start, goal, gameMap);
        if (path.isEmpty()) {
            return Double.MAX_VALUE;
        }

        double cost = 0;
        for (int i = 1; i < path.size(); i++) {
            cost += getMoveCost(path.get(i - 1), path.get(i), gameMap);
        }
        return cost;
    }

    private double getMoveCost(Position from, Position to, GameMap gameMap) {
        double baseCost = gameMap.getMovementCost(to);
        
        boolean isDiagonal = from.getX() != to.getX() && from.getY() != to.getY();
        if (isDiagonal) {
            baseCost *= Math.sqrt(2);
        }

        return baseCost;
    }

    private double heuristic(Position a, Position b) {
        return a.manhattanDistanceTo(b);
    }

    private List<Position> reconstructPath(Node endNode) {
        List<Position> path = new ArrayList<>();
        Node current = endNode;

        while (current != null) {
            path.add(0, current.getPosition());
            current = current.getParent();
        }

        return path;
    }

    private static class Node {
        private final Position position;
        private final Node parent;
        private final double g;
        private final double h;

        public Node(Position position, Node parent, double g, double h) {
            this.position = position;
            this.parent = parent;
            this.g = g;
            this.h = h;
        }

        public Position getPosition() {
            return position;
        }

        public Node getParent() {
            return parent;
        }

        public double getG() {
            return g;
        }

        public double getF() {
            return g + h;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Node node = (Node) o;
            return position.equals(node.position);
        }

        @Override
        public int hashCode() {
            return position.hashCode();
        }
    }
}

package com.tacticalwargame.ai.decision;

import com.tacticalwargame.ai.model.GameState;
import com.tacticalwargame.ai.model.Position;
import com.tacticalwargame.ai.model.Unit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PositionEvaluator {

    private final HeuristicEvaluator heuristicEvaluator;

    public Position findBestStrategicPosition(Unit unit, List<Position> positions, 
                                               List<Unit> enemies, GameState gameState) {
        if (positions == null || positions.isEmpty()) {
            return null;
        }

        Optional<Position> bestPosition = positions.stream()
                .max(Comparator.comparingDouble(pos -> evaluatePosition(pos, unit, enemies, gameState)));

        return bestPosition.orElse(null);
    }

    public double evaluatePosition(Position position, Unit unit, List<Unit> enemies, GameState gameState) {
        return heuristicEvaluator.evaluatePosition(position, unit, gameState);
    }

    public double evaluateTerrainAdvantage(Position position, GameState gameState) {
        return heuristicEvaluator.evaluateTerrainAdvantage(position, gameState.getGameMap());
    }

    public List<Position> rankPositions(Unit unit, List<Position> positions, 
                                        List<Unit> enemies, GameState gameState) {
        return positions.stream()
                .sorted(Comparator.comparingDouble(pos -> -evaluatePosition(pos, unit, enemies, gameState)))
                .toList();
    }
}

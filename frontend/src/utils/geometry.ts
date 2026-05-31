import type { Position } from '@/types';

export const getLine = (start: Position, end: Position): Position[] => {
  const points: Position[] = [];
  const dx = Math.abs(end.x - start.x);
  const dy = Math.abs(end.y - start.y);
  const sx = start.x < end.x ? 1 : -1;
  const sy = start.y < end.y ? 1 : -1;
  let err = dx - dy;
  let x = start.x;
  let y = start.y;

  while (true) {
    points.push({ x, y });
    if (x === end.x && y === end.y) break;
    const e2 = 2 * err;
    if (e2 > -dy) {
      err -= dy;
      x += sx;
    }
    if (e2 < dx) {
      err += dx;
      y += sy;
    }
  }
  return points;
};

export const getCircle = (center: Position, radius: number): Position[] => {
  const points: Position[] = [];
  for (let y = -radius; y <= radius; y++) {
    for (let x = -radius; x <= radius; x++) {
      if (x * x + y * y <= radius * radius) {
        points.push({ x: center.x + x, y: center.y + y });
      }
    }
  }
  return points;
};

export const getDiamond = (center: Position, radius: number): Position[] => {
  const points: Position[] = [];
  for (let y = -radius; y <= radius; y++) {
    for (let x = -radius; x <= radius; x++) {
      if (Math.abs(x) + Math.abs(y) <= radius) {
        points.push({ x: center.x + x, y: center.y + y });
      }
    }
  }
  return points;
};

export const getSquare = (center: Position, radius: number): Position[] => {
  const points: Position[] = [];
  for (let y = -radius; y <= radius; y++) {
    for (let x = -radius; x <= radius; x++) {
      points.push({ x: center.x + x, y: center.y + y });
    }
  }
  return points;
};

export const getPathLength = (path: Position[]): number => {
  let length = 0;
  for (let i = 1; i < path.length; i++) {
    length += Math.abs(path[i].x - path[i - 1].x) + Math.abs(path[i].y - path[i - 1].y);
  }
  return length;
};

export const isInBounds = (pos: Position, width: number, height: number): boolean => {
  return pos.x >= 0 && pos.x < width && pos.y >= 0 && pos.y < height;
};

export const isAdjacent = (pos1: Position, pos2: Position): boolean => {
  return Math.abs(pos1.x - pos2.x) <= 1 && Math.abs(pos1.y - pos2.y) <= 1 && !(pos1.x === pos2.x && pos1.y === pos2.y);
};

export const getNeighbors = (pos: Position, includeDiagonals = false): Position[] => {
  const neighbors: Position[] = [];
  const directions = includeDiagonals
    ? [
        { x: -1, y: -1 }, { x: 0, y: -1 }, { x: 1, y: -1 },
        { x: -1, y: 0 },                     { x: 1, y: 0 },
        { x: -1, y: 1 },  { x: 0, y: 1 },  { x: 1, y: 1 },
      ]
    : [
        { x: 0, y: -1 }, { x: -1, y: 0 }, { x: 1, y: 0 }, { x: 0, y: 1 },
      ];
  
  for (const dir of directions) {
    neighbors.push({ x: pos.x + dir.x, y: pos.y + dir.y });
  }
  return neighbors;
};

export const sortPositionsByDistance = (positions: Position[], target: Position): Position[] => {
  return [...positions].sort((a, b) => {
    const distA = Math.abs(a.x - target.x) + Math.abs(a.y - target.y);
    const distB = Math.abs(b.x - target.x) + Math.abs(b.y - target.y);
    return distA - distB;
  });
};

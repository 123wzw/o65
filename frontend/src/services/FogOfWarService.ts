import type {
  FogOfWarState,
  FogOfWarTile,
  GameMap,
  Unit,
  Position,
  Tile,
  VisibilityState,
} from '@/types';
import { getDiamond, isInBounds, manhattanDistance } from '@/utils';

export class FogOfWarService {
  private static instance: FogOfWarService;
  private map: GameMap | null = null;
  private playerId: string | null = null;
  private teamUnits: Unit[] = [];
  private enemyUnits: Unit[] = [];
  private fogState: FogOfWarState | null = null;

  private constructor() {}

  static getInstance(): FogOfWarService {
    if (!FogOfWarService.instance) {
      FogOfWarService.instance = new FogOfWarService();
    }
    return FogOfWarService.instance;
  }

  initialize(map: GameMap, playerId: string): void {
    this.map = map;
    this.playerId = playerId;
    this.resetFogState();
  }

  private previousTeamUnitPositions: Map<string, Position> = new Map();
  private updateThrottleTimer: number | null = null;
  private pendingUpdate = false;
  private readonly UPDATE_THROTTLE_MS = 50;

  updateUnits(teamUnits: Unit[], enemyUnits: Unit[]): void {
    const positionsChanged = this.hasTeamUnitPositionsChanged(teamUnits);
    
    this.teamUnits = teamUnits;
    this.enemyUnits = enemyUnits;
    
    if (positionsChanged) {
      this.throttledUpdateVisibility();
    }
  }

  updateUnitPosition(unit: Unit, oldPosition: Position): void {
    if (unit.ownerId === this.playerId || unit.team === this.getPlayerTeam()) {
      this.clearVisibilityForTile(oldPosition);
      this.throttledUpdateVisibility();
    }
  }

  private hasTeamUnitPositionsChanged(teamUnits: Unit[]): boolean {
    if (teamUnits.length !== this.previousTeamUnitPositions.size) {
      this.cacheTeamUnitPositions(teamUnits);
      return true;
    }

    let changed = false;
    for (const unit of teamUnits) {
      const prevPos = this.previousTeamUnitPositions.get(unit.id);
      if (!prevPos || prevPos.x !== unit.position.x || prevPos.y !== unit.position.y) {
        changed = true;
        break;
      }
    }

    this.cacheTeamUnitPositions(teamUnits);
    return changed;
  }

  private cacheTeamUnitPositions(teamUnits: Unit[]): void {
    this.previousTeamUnitPositions.clear();
    for (const unit of teamUnits) {
      this.previousTeamUnitPositions.set(unit.id, { ...unit.position });
    }
  }

  private throttledUpdateVisibility(): void {
    if (this.updateThrottleTimer !== null) {
      this.pendingUpdate = true;
      return;
    }

    this.updateVisibility();
    
    this.updateThrottleTimer = window.setTimeout(() => {
      this.updateThrottleTimer = null;
      if (this.pendingUpdate) {
        this.pendingUpdate = false;
        this.updateVisibility();
      }
    }, this.UPDATE_THROTTLE_MS);
  }

  getFogState(): FogOfWarState | null {
    return this.fogState;
  }

  getTileVisibility(x: number, y: number): VisibilityState {
    if (!this.fogState) return 'hidden';
    const tile = this.fogState.tiles[y]?.[x];
    return tile?.visibility || 'hidden';
  }

  isTileVisible(x: number, y: number): boolean {
    return this.getTileVisibility(x, y) === 'visible';
  }

  isTileExplored(x: number, y: number): boolean {
    const visibility = this.getTileVisibility(x, y);
    return visibility === 'visible' || visibility === 'explored';
  }

  canSeeUnit(unit: Unit): boolean {
    if (unit.ownerId === this.playerId || unit.team === this.getPlayerTeam()) {
      return true;
    }
    return this.isTileVisible(unit.position.x, unit.position.y);
  }

  getVisibleEnemies(): Unit[] {
    return this.enemyUnits.filter(unit => this.canSeeUnit(unit));
  }

  getVisibleTiles(): Position[] {
    if (!this.fogState) return [];
    
    const visible: Position[] = [];
    for (let y = 0; y < this.fogState.tiles.length; y++) {
      for (let x = 0; x < this.fogState.tiles[y].length; x++) {
        if (this.fogState.tiles[y][x].visibility === 'visible') {
          visible.push({ x, y });
        }
      }
    }
    return visible;
  }

  getExploredTiles(): Position[] {
    if (!this.fogState) return [];
    
    const explored: Position[] = [];
    for (let y = 0; y < this.fogState.tiles.length; y++) {
      for (let x = 0; x < this.fogState.tiles[y].length; x++) {
        if (this.fogState.tiles[y][x].visibility === 'explored') {
          explored.push({ x, y });
        }
      }
    }
    return explored;
  }

  getHiddenTiles(): Position[] {
    if (!this.fogState) return [];
    
    const hidden: Position[] = [];
    for (let y = 0; y < this.fogState.tiles.length; y++) {
      for (let x = 0; x < this.fogState.tiles[y].length; x++) {
        if (this.fogState.tiles[y][x].visibility === 'hidden') {
          hidden.push({ x, y });
        }
      }
    }
    return hidden;
  }

  mergeFogStates(otherStates: FogOfWarState[]): FogOfWarState | null {
    if (!this.fogState || !this.map) return null;

    const mergedTiles: FogOfWarTile[][] = [];
    
    for (let y = 0; y < this.map.height; y++) {
      mergedTiles[y] = [];
      for (let x = 0; x < this.map.width; x++) {
        const baseTile = this.fogState.tiles[y][x];
        let mergedVisibility: VisibilityState = baseTile.visibility;
        let lastSeen = baseTile.lastSeenTimestamp;

        for (const otherState of otherStates) {
          const otherTile = otherState.tiles[y]?.[x];
          if (otherTile) {
            if (otherTile.visibility === 'visible') {
              mergedVisibility = 'visible';
              lastSeen = Math.max(lastSeen, otherTile.lastSeenTimestamp);
            } else if (otherTile.visibility === 'explored' && mergedVisibility === 'hidden') {
              mergedVisibility = 'explored';
              lastSeen = Math.max(lastSeen, otherTile.lastSeenTimestamp);
            }
          }
        }

        mergedTiles[y][x] = {
          x,
          y,
          visibility: mergedVisibility,
          lastSeenTimestamp: lastSeen,
          units: [],
        };
      }
    }

    return {
      tiles: mergedTiles,
      playerId: this.playerId || 'merged',
      lastUpdate: Date.now(),
    };
  }

  reset(): void {
    this.map = null;
    this.playerId = null;
    this.teamUnits = [];
    this.enemyUnits = [];
    this.fogState = null;
    this.previousTeamUnitPositions.clear();
    this.pendingUpdate = false;
    if (this.updateThrottleTimer !== null) {
      clearTimeout(this.updateThrottleTimer);
      this.updateThrottleTimer = null;
    }
  }

  private resetFogState(): void {
    if (!this.map || !this.playerId) return;

    const tiles: FogOfWarTile[][] = [];
    for (let y = 0; y < this.map.height; y++) {
      tiles[y] = [];
      for (let x = 0; x < this.map.width; x++) {
        tiles[y][x] = {
          x,
          y,
          visibility: 'hidden',
          lastSeenTimestamp: 0,
          units: [],
        };
      }
    }

    this.fogState = {
      tiles,
      playerId: this.playerId,
      lastUpdate: Date.now(),
    };
  }

  private updateVisibility(): void {
    if (!this.fogState || !this.map) return;

    this.markExploredAsExplored();

    for (const unit of this.teamUnits) {
      if (unit.status === 'dead') continue;
      
      const visionRange = unit.visionRange;
      const visibleTiles = this.calculateVisibility(unit.position, visionRange);
      
      for (const tile of visibleTiles) {
        if (isInBounds(tile, this.map.width, this.map.height)) {
          this.fogState.tiles[tile.y][tile.x] = {
            x: tile.x,
            y: tile.y,
            visibility: 'visible',
            lastSeenTimestamp: Date.now(),
            units: [],
          };
        }
      }
    }

    this.fogState.lastUpdate = Date.now();
  }

  private markExploredAsExplored(): void {
    if (!this.fogState) return;

    for (let y = 0; y < this.fogState.tiles.length; y++) {
      for (let x = 0; x < this.fogState.tiles[y].length; x++) {
        if (this.fogState.tiles[y][x].visibility === 'visible') {
          this.fogState.tiles[y][x] = {
            ...this.fogState.tiles[y][x],
            visibility: 'explored',
          };
        }
      }
    }
  }

  private clearVisibilityForTile(position: Position): void {
    if (!this.fogState || !this.map) return;
    if (!isInBounds(position, this.map.width, this.map.height)) return;

    const tile = this.fogState.tiles[position.y][position.x];
    if (tile.visibility === 'visible') {
      this.fogState.tiles[position.y][position.x] = {
        ...tile,
        visibility: 'explored',
        lastSeenTimestamp: Date.now(),
      };
    }
  }

  private calculateVisibility(center: Position, range: number): Position[] {
    if (!this.map) return [];

    const visibleTiles: Position[] = [];
    const tilesInRange = getDiamond(center, range);

    for (const tile of tilesInRange) {
      if (!isInBounds(tile, this.map.width, this.map.height)) continue;
      
      const distance = manhattanDistance(center.x, center.y, tile.x, tile.y);
      if (distance > range) continue;

      if (this.hasLineOfSight(center, tile)) {
        visibleTiles.push(tile);
      }
    }

    return visibleTiles;
  }

  private hasLineOfSight(from: Position, to: Position): boolean {
    if (!this.map) return false;

    const dx = Math.abs(to.x - from.x);
    const dy = Math.abs(to.y - from.y);
    const sx = from.x < to.x ? 1 : -1;
    const sy = from.y < to.y ? 1 : -1;
    let err = dx - dy;
    let x = from.x;
    let y = from.y;

    while (true) {
      if (x === to.x && y === to.y) break;

      const tile = this.map.tiles[y]?.[x];
      if (tile && this.blocksVision(tile)) {
        return false;
      }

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

    return true;
  }

  private blocksVision(tile: Tile): boolean {
    const blockingTerrains = ['forest', 'mountain', 'urban'];
    return blockingTerrains.includes(tile.terrain);
  }

  private getPlayerTeam(): number {
    const playerUnit = this.teamUnits.find(u => u.ownerId === this.playerId);
    return playerUnit?.team || 0;
  }
}

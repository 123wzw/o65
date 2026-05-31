import { Application, Container, Graphics } from 'pixi.js';
import type { GameState, Unit, Position, GameMap } from '@/types';
import { MapRenderer } from './MapRenderer';
import { UnitRenderer } from './UnitRenderer';
import { FogOfWarRenderer } from './FogOfWarRenderer';
import { AnimationSystem } from './AnimationSystem';
import { InputController } from './InputController';
import { CameraController } from './CameraController';
import { FogOfWarService } from '@/services';

interface GameRendererOptions {
  container: HTMLElement;
  width: number;
  height: number;
}

interface GameRendererCallbacks {
  onTileClick?: (position: Position) => void;
  onUnitClick?: (unit: Unit) => void;
  onUnitRightClick?: (unit: Unit) => void;
  onMapPan?: (offset: Position) => void;
  onZoom?: (zoom: number) => void;
}

export class GameRenderer {
  private app: Application;
  private container: HTMLElement;
  private mapRenderer: MapRenderer;
  private unitRenderer: UnitRenderer;
  private fogOfWarRenderer: FogOfWarRenderer;
  private animationSystem: AnimationSystem;
  private inputController: InputController;
  private cameraController: CameraController;
  private worldContainer: Container;
  private uiContainer: Container;
  private currentGame: GameState | null = null;
  private fogOfWarService: FogOfWarService;
  private callbacks: GameRendererCallbacks;
  private isDestroyed = false;

  constructor(options: GameRendererOptions, callbacks: GameRendererCallbacks = {}) {
    this.container = options.container;
    this.callbacks = callbacks;
    this.fogOfWarService = FogOfWarService.getInstance();

    this.app = new Application({
      width: options.width,
      height: options.height,
      backgroundColor: 0x0a0e1a,
      antialias: true,
      resolution: window.devicePixelRatio || 1,
      autoDensity: true,
    });

    this.container.appendChild(this.app.view as HTMLCanvasElement);

    this.worldContainer = new Container();
    this.uiContainer = new Container();
    
    this.app.stage.addChild(this.worldContainer);
    this.app.stage.addChild(this.uiContainer);

    this.mapRenderer = new MapRenderer(this.worldContainer);
    this.unitRenderer = new UnitRenderer(this.worldContainer);
    this.fogOfWarRenderer = new FogOfWarRenderer(this.worldContainer);
    this.animationSystem = new AnimationSystem();
    this.cameraController = new CameraController(this.worldContainer, this.app);
    this.inputController = new InputController(this.app, this.cameraController, {
      onTileClick: this.handleTileClick.bind(this),
      onUnitClick: this.handleUnitClick.bind(this),
      onUnitRightClick: this.handleUnitRightClick.bind(this),
      onMapPan: callbacks.onMapPan,
      onZoom: callbacks.onZoom,
    });

    this.setupResizeHandler();
    this.startGameLoop();
  }

  loadGame(gameState: GameState, playerId: string): void {
    this.currentGame = gameState;
    
    this.fogOfWarService.initialize(gameState.map, playerId);
    
    const teamUnits = gameState.units.filter(
      u => u.ownerId === playerId || u.team === this.getPlayerTeam(playerId, gameState)
    );
    const enemyUnits = gameState.units.filter(
      u => u.ownerId !== playerId && u.team !== this.getPlayerTeam(playerId, gameState)
    );
    this.fogOfWarService.updateUnits(teamUnits, enemyUnits);

    this.mapRenderer.render(gameState.map);
    this.unitRenderer.render(gameState.units, this.fogOfWarService);
    this.fogOfWarRenderer.render(this.fogOfWarService.getFogState(), gameState.map);
    
    this.cameraController.centerOnMap(gameState.map);
  }

  updateGameState(gameState: GameState, playerId: string): void {
    this.currentGame = gameState;
    
    const teamUnits = gameState.units.filter(
      u => u.ownerId === playerId || u.team === this.getPlayerTeam(playerId, gameState)
    );
    const enemyUnits = gameState.units.filter(
      u => u.ownerId !== playerId && u.team !== this.getPlayerTeam(playerId, gameState)
    );
    this.fogOfWarService.updateUnits(teamUnits, enemyUnits);

    this.unitRenderer.update(gameState.units, this.fogOfWarService);
    this.fogOfWarRenderer.update(this.fogOfWarService.getFogState());
  }

  updateUnit(unit: Unit, playerId: string): void {
    if (!this.currentGame) return;
    
    const index = this.currentGame.units.findIndex(u => u.id === unit.id);
    if (index !== -1) {
      const oldPosition = this.currentGame.units[index].position;
      this.currentGame.units[index] = unit;
      
      if (unit.ownerId === playerId || unit.team === this.getPlayerTeam(playerId, this.currentGame)) {
        this.fogOfWarService.updateUnitPosition(unit, oldPosition);
        this.fogOfWarRenderer.update(this.fogOfWarService.getFogState());
      }
      
      this.unitRenderer.updateUnit(unit, this.fogOfWarService);
    }
  }

  highlightTiles(tiles: { x: number; y: number; type: 'move' | 'attack' | 'vision' }[], tileSize: number): void {
    this.mapRenderer.highlightTiles(tiles, tileSize);
  }

  clearHighlights(): void {
    this.mapRenderer.clearHighlights();
  }

  selectUnit(unitId: string | null): void {
    this.unitRenderer.selectUnit(unitId);
  }

  animateMove(unit: Unit, path: Position[], onComplete?: () => void): void {
    this.animationSystem.animateMove(unit, path, this.unitRenderer, onComplete);
  }

  animateAttack(attacker: Unit, target: Unit, onComplete?: () => void): void {
    this.animationSystem.animateAttack(attacker, target, this.unitRenderer, onComplete);
  }

  animateDamage(unit: Unit, onComplete?: () => void): void {
    this.animationSystem.animateDamage(unit, this.unitRenderer, onComplete);
  }

  animateDeath(unit: Unit, onComplete?: () => void): void {
    this.animationSystem.animateDeath(unit, this.unitRenderer, () => {
      this.unitRenderer.removeUnit(unit.id);
      onComplete?.();
    });
  }

  getZoom(): number {
    return this.cameraController.getZoom();
  }

  setZoom(zoom: number): void {
    this.cameraController.setZoom(zoom);
  }

  getPanOffset(): Position {
    return this.cameraController.getOffset();
  }

  setPanOffset(offset: Position): void {
    this.cameraController.setOffset(offset);
  }

  centerOnUnit(unitId: string): void {
    const unit = this.currentGame?.units.find(u => u.id === unitId);
    if (unit && this.currentGame) {
      this.cameraController.centerOnPosition(unit.position, this.currentGame.map.tileSize);
    }
  }

  resize(width: number, height: number): void {
    this.app.renderer.resize(width, height);
  }

  destroy(): void {
    if (this.isDestroyed) return;
    this.isDestroyed = true;

    this.inputController.destroy();
    this.animationSystem.destroy();
    this.mapRenderer.destroy();
    this.unitRenderer.destroy();
    this.fogOfWarRenderer.destroy();
    this.app.destroy(true, { children: true, texture: true, baseTexture: true });
    
    if (this.container && this.app.view.parentNode) {
      this.container.removeChild(this.app.view as HTMLCanvasElement);
    }
  }

  private setupResizeHandler(): void {
    const resizeObserver = new ResizeObserver(entries => {
      if (!this.isDestroyed && entries.length > 0) {
        const { width, height } = entries[0].contentRect;
        this.resize(width, height);
      }
    });
    
    resizeObserver.observe(this.container);
  }

  private startGameLoop(): void {
    this.app.ticker.add(() => {
      if (this.isDestroyed) return;
      
      const delta = this.app.ticker.deltaTime;
      this.animationSystem.update(delta);
      this.unitRenderer.updateAnimations();
    });
  }

  private handleTileClick(position: Position): void {
    this.callbacks.onTileClick?.(position);
  }

  private handleUnitClick(unit: Unit): void {
    this.callbacks.onUnitClick?.(unit);
  }

  private handleUnitRightClick(unit: Unit): void {
    this.callbacks.onUnitRightClick?.(unit);
  }

  private getPlayerTeam(playerId: string, gameState: GameState): number {
    const player = gameState.players.find(p => p.id === playerId);
    return player?.team || 0;
  }

  getPixiApp(): Application {
    return this.app;
  }

  getWorldContainer(): Container {
    return this.worldContainer;
  }

  getUIContainer(): Container {
    return this.uiContainer;
  }
}

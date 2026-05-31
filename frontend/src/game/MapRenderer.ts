import { Container, Graphics, Sprite, Texture } from 'pixi.js';
import type { GameMap, Tile, TerrainType } from '@/types';
import { getTerrainColor } from '@/utils';

export class MapRenderer {
  private container: Container;
  private mapContainer: Container;
  private gridContainer: Container;
  private highlightContainer: Container;
  private tileGraphics: Map<string, Graphics> = new Map();
  private highlightedTiles: Graphics[] = [];
  private currentMap: GameMap | null = null;

  constructor(parentContainer: Container) {
    this.container = new Container();
    this.mapContainer = new Container();
    this.gridContainer = new Container();
    this.highlightContainer = new Container();
    
    this.container.addChild(this.mapContainer);
    this.container.addChild(this.gridContainer);
    this.container.addChild(this.highlightContainer);
    
    parentContainer.addChild(this.container);
  }

  render(map: GameMap): void {
    this.currentMap = map;
    this.clear();
    
    for (let y = 0; y < map.height; y++) {
      for (let x = 0; x < map.width; x++) {
        const tile = map.tiles[y][x];
        this.renderTile(tile, map.tileSize);
      }
    }
    
    this.renderGrid(map);
    this.renderObjectives(map);
  }

  highlightTiles(
    tiles: { x: number; y: number; type: 'move' | 'attack' | 'vision' }[],
    tileSize: number
  ): void {
    this.clearHighlights();
    
    for (const tile of tiles) {
      const graphics = new Graphics();
      const x = tile.x * tileSize;
      const y = tile.y * tileSize;
      
      let color = 0x3b82f6;
      let alpha = 0.3;
      
      switch (tile.type) {
        case 'move':
          color = 0x22c55e;
          alpha = 0.3;
          break;
        case 'attack':
          color = 0xef4444;
          alpha = 0.3;
          break;
        case 'vision':
          color = 0xf59e0b;
          alpha = 0.2;
          break;
      }
      
      graphics.beginFill(color, alpha);
      graphics.drawRect(x, y, tileSize, tileSize);
      graphics.endFill();
      
      graphics.lineStyle(2, color, 0.8);
      graphics.drawRect(x, y, tileSize, tileSize);
      
      this.highlightedTiles.push(graphics);
      this.highlightContainer.addChild(graphics);
    }
  }

  clearHighlights(): void {
    for (const graphics of this.highlightedTiles) {
      this.highlightContainer.removeChild(graphics);
      graphics.destroy();
    }
    this.highlightedTiles = [];
  }

  clear(): void {
    this.tileGraphics.clear();
    
    while (this.mapContainer.children.length > 0) {
      const child = this.mapContainer.children[0];
      this.mapContainer.removeChild(child);
      if (child instanceof Graphics) {
        child.destroy();
      }
    }
    
    while (this.gridContainer.children.length > 0) {
      const child = this.gridContainer.children[0];
      this.gridContainer.removeChild(child);
      if (child instanceof Graphics) {
        child.destroy();
      }
    }
    
    this.clearHighlights();
  }

  destroy(): void {
    this.clear();
    this.container.parent?.removeChild(this.container);
    this.container.destroy();
  }

  private renderTile(tile: Tile, tileSize: number): void {
    const graphics = new Graphics();
    const x = tile.x * tileSize;
    const y = tile.y * tileSize;
    
    const terrainColor = getTerrainColor(tile.terrain);
    const colorNum = parseInt(terrainColor.replace('#', ''), 16);
    
    graphics.beginFill(colorNum);
    graphics.drawRect(x, y, tileSize, tileSize);
    graphics.endFill();
    
    this.addTerrainDetail(graphics, tile, tileSize, x, y);
    
    if (tile.height > 0) {
      const heightShade = Math.max(0, 1 - tile.height * 0.1);
      graphics.beginFill(0x000000, 0.1 * tile.height);
      graphics.drawRect(x, y, tileSize, tileSize);
      graphics.endFill();
    }
    
    this.tileGraphics.set(`${tile.x}-${tile.y}`, graphics);
    this.mapContainer.addChild(graphics);
  }

  private addTerrainDetail(
    graphics: Graphics,
    tile: Tile,
    tileSize: number,
    x: number,
    y: number
  ): void {
    const centerX = x + tileSize / 2;
    y + tileSize / 2;
    
    switch (tile.terrain) {
      case 'forest':
        graphics.beginFill(0x166534);
        for (let i = 0; i < 3; i++) {
          const treeX = x + tileSize * 0.2 + (i % 2) * tileSize * 0.5;
          const treeY = y + tileSize * 0.2 + Math.floor(i / 2) * tileSize * 0.5;
          graphics.drawCircle(treeX, treeY, tileSize * 0.15);
        }
        graphics.endFill();
        break;
        
      case 'mountain':
        graphics.beginFill(0x57534e);
        graphics.moveTo(centerX, y + tileSize * 0.1);
        graphics.lineTo(x + tileSize * 0.9, y + tileSize * 0.9);
        graphics.lineTo(x + tileSize * 0.1, y + tileSize * 0.9);
        graphics.closePath();
        graphics.endFill();
        break;
        
      case 'water':
        graphics.lineStyle(1, 0x0284c7, 0.5);
        for (let i = 0; i < 3; i++) {
          const waveY = y + tileSize * 0.3 + i * tileSize * 0.2;
          graphics.moveTo(x + tileSize * 0.1, waveY);
          graphics.quadraticCurveTo(
            x + tileSize * 0.3,
            waveY - tileSize * 0.05,
            x + tileSize * 0.5,
            waveY
          );
          graphics.quadraticCurveTo(
            x + tileSize * 0.7,
            waveY + tileSize * 0.05,
            x + tileSize * 0.9,
            waveY
          );
        }
        graphics.lineStyle(0);
        break;
        
      case 'road':
        graphics.beginFill(0x78716c);
        graphics.drawRect(x, y + tileSize * 0.35, tileSize, tileSize * 0.3);
        graphics.endFill();
        graphics.beginFill(0xfef08a);
        for (let i = 0; i < 4; i++) {
          graphics.drawRect(
            x + tileSize * 0.1 + i * tileSize * 0.25,
            y + tileSize * 0.47,
            tileSize * 0.1,
            tileSize * 0.06
          );
        }
        graphics.endFill();
        break;
        
      case 'urban':
        graphics.beginFill(0x334155);
        graphics.drawRect(x + tileSize * 0.1, y + tileSize * 0.2, tileSize * 0.35, tileSize * 0.7);
        graphics.drawRect(x + tileSize * 0.55, y + tileSize * 0.3, tileSize * 0.35, tileSize * 0.6);
        graphics.endFill();
        graphics.beginFill(0x60a5fa);
        for (let i = 0; i < 2; i++) {
          for (let j = 0; j < 2; j++) {
            graphics.drawRect(
              x + tileSize * 0.15 + i * tileSize * 0.12,
              y + tileSize * 0.25 + j * tileSize * 0.25,
              tileSize * 0.08,
              tileSize * 0.15
            );
          }
        }
        graphics.endFill();
        break;
        
      case 'swamp':
        graphics.beginFill(0x365314);
        for (let i = 0; i < 5; i++) {
          const swampX = x + Math.random() * tileSize * 0.8 + tileSize * 0.1;
          const swampY = y + Math.random() * tileSize * 0.8 + tileSize * 0.1;
          graphics.drawCircle(swampX, swampY, tileSize * 0.08);
        }
        graphics.endFill();
        break;
    }
  }

  private renderGrid(map: GameMap): void {
    const graphics = new Graphics();
    
    graphics.lineStyle(1, 0x1e293b, 0.3);
    
    for (let x = 0; x <= map.width; x++) {
      graphics.moveTo(x * map.tileSize, 0);
      graphics.lineTo(x * map.tileSize, map.height * map.tileSize);
    }
    
    for (let y = 0; y <= map.height; y++) {
      graphics.moveTo(0, y * map.tileSize);
      graphics.lineTo(map.width * map.tileSize, y * map.tileSize);
    }
    
    this.gridContainer.addChild(graphics);
  }

  private renderObjectives(map: GameMap): void {
    for (const objective of map.objectives) {
      const graphics = new Graphics();
      const x = objective.position.x * map.tileSize + map.tileSize / 2;
      const y = objective.position.y * map.tileSize + map.tileSize / 2;
      
      graphics.lineStyle(3, 0xf59e0b, 1);
      graphics.beginFill(0xf59e0b, 0.3);
      graphics.drawCircle(x, y, map.tileSize * 0.35);
      graphics.endFill();
      
      graphics.beginFill(0xf59e0b, 1);
      graphics.drawCircle(x, y, map.tileSize * 0.1);
      graphics.endFill();
      
      this.mapContainer.addChild(graphics);
    }
  }

  getMapContainer(): Container {
    return this.mapContainer;
  }
}

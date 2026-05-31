import { Container, Graphics, RenderTexture, Sprite, BLEND_MODES, ALPHA_MODES, BaseRenderTexture, Renderer } from 'pixi.js';
import type { FogOfWarState, GameMap, VisibilityState, FogOfWarTile } from '@/types';

export class FogOfWarRenderer {
  private container: Container;
  private fogContainer: Container;
  private fogSprite: Sprite | null = null;
  private exploredSprite: Sprite | null = null;
  private fogRenderTexture: RenderTexture | null = null;
  private exploredRenderTexture: RenderTexture | null = null;
  private fogGraphics: Graphics | null = null;
  private exploredGraphics: Graphics | null = null;
  private currentMap: GameMap | null = null;
  private tileSize = 48;
  private totalWidth = 0;
  private totalHeight = 0;
  private lastFogState: FogOfWarState | null = null;
  private dirtyTiles: Set<string> = new Set();
  private batchUpdates = true;
  private antialias = true;
  private renderer: Renderer | null = null;

  constructor(parentContainer: Container, renderer?: Renderer) {
    this.renderer = renderer || null;
    this.container = new Container();
    this.fogContainer = new Container();
    this.container.addChild(this.fogContainer);
    parentContainer.addChild(this.container);
  }

  render(fogState: FogOfWarState | null, map: GameMap): void {
    this.currentMap = map;
    this.tileSize = map.tileSize;
    this.totalWidth = map.width * map.tileSize;
    this.totalHeight = map.height * map.tileSize;

    this.initializeRenderTextures();
    
    if (!fogState) {
      this.clearFog();
      return;
    }
    
    this.lastFogState = fogState;
    this.markAllTilesDirty();
    this.renderFullFog(fogState);
  }

  update(fogState: FogOfWarState | null): void {
    if (!fogState || !this.currentMap || !this.fogRenderTexture || !this.exploredRenderTexture) {
      if (fogState && this.currentMap) {
        this.render(fogState, this.currentMap);
      }
      return;
    }

    if (!this.lastFogState) {
      this.render(fogState, this.currentMap);
      return;
    }

    this.computeDirtyTiles(this.lastFogState, fogState);
    
    if (this.dirtyTiles.size > 0) {
      if (this.batchUpdates && this.dirtyTiles.size > this.currentMap.width * this.currentMap.height * 0.3) {
        this.renderFullFog(fogState);
      } else {
        this.renderDirtyTiles(fogState);
      }
    }
    
    this.lastFogState = fogState;
  }

  clear(): void {
    if (this.fogSprite) {
      this.fogContainer.removeChild(this.fogSprite);
      this.fogSprite.destroy();
      this.fogSprite = null;
    }
    if (this.exploredSprite) {
      this.fogContainer.removeChild(this.exploredSprite);
      this.exploredSprite.destroy();
      this.exploredSprite = null;
    }
    if (this.fogRenderTexture) {
      this.fogRenderTexture.destroy(true);
      this.fogRenderTexture = null;
    }
    if (this.exploredRenderTexture) {
      this.exploredRenderTexture.destroy(true);
      this.exploredRenderTexture = null;
    }
    if (this.fogGraphics) {
      this.fogGraphics.destroy();
      this.fogGraphics = null;
    }
    if (this.exploredGraphics) {
      this.exploredGraphics.destroy();
      this.exploredGraphics = null;
    }
    this.dirtyTiles.clear();
    this.lastFogState = null;
  }

  destroy(): void {
    this.clear();
    this.container.parent?.removeChild(this.container);
    this.container.destroy();
  }

  setTileSize(tileSize: number): void {
    this.tileSize = tileSize;
  }

  setBatchUpdates(enabled: boolean): void {
    this.batchUpdates = enabled;
  }

  setAntialias(enabled: boolean): void {
    this.antialias = enabled;
  }

  setRenderer(renderer: Renderer): void {
    this.renderer = renderer;
  }

  private initializeRenderTextures(): void {
    if (this.fogRenderTexture && this.exploredRenderTexture &&
        this.fogSprite && this.exploredSprite &&
        this.fogRenderTexture.width === this.totalWidth &&
        this.fogRenderTexture.height === this.totalHeight) {
      return;
    }

    this.clear();

    const fogBaseTexture = new BaseRenderTexture({
      width: this.totalWidth,
      height: this.totalHeight,
      resolution: 1,
    });
    this.fogRenderTexture = new RenderTexture(fogBaseTexture);

    const exploredBaseTexture = new BaseRenderTexture({
      width: this.totalWidth,
      height: this.totalHeight,
      resolution: 1,
    });
    this.exploredRenderTexture = new RenderTexture(exploredBaseTexture);

    this.fogGraphics = new Graphics();
    this.exploredGraphics = new Graphics();

    this.fogSprite = new Sprite(this.fogRenderTexture);
    this.fogSprite.texture.baseTexture.alphaMode = ALPHA_MODES.NO_PREMULTIPLIED_ALPHA;
    
    this.exploredSprite = new Sprite(this.exploredRenderTexture);
    this.exploredSprite.texture.baseTexture.alphaMode = ALPHA_MODES.NO_PREMULTIPLIED_ALPHA;
    this.exploredSprite.blendMode = BLEND_MODES.NORMAL;

    this.fogContainer.addChild(this.exploredSprite);
    this.fogContainer.addChild(this.fogSprite);
  }

  private clearFog(): void {
    if (!this.fogGraphics || !this.exploredGraphics || 
        !this.fogRenderTexture || !this.exploredRenderTexture) return;

    this.fogGraphics.clear();
    this.fogGraphics.beginFill(0x000000, 1);
    this.fogGraphics.drawRect(0, 0, this.totalWidth, this.totalHeight);
    this.fogGraphics.endFill();

    this.exploredGraphics.clear();
    this.exploredGraphics.beginFill(0x000000, 0.5);
    this.exploredGraphics.drawRect(0, 0, this.totalWidth, this.totalHeight);
    this.exploredGraphics.endFill();

    this.renderToTextures();
  }

  private markAllTilesDirty(): void {
    this.dirtyTiles.clear();
    if (!this.currentMap) return;
    for (let y = 0; y < this.currentMap.height; y++) {
      for (let x = 0; x < this.currentMap.width; x++) {
        this.dirtyTiles.add(`${x},${y}`);
      }
    }
  }

  private computeDirtyTiles(oldState: FogOfWarState, newState: FogOfWarState): void {
    this.dirtyTiles.clear();
    if (!this.currentMap) return;

    for (let y = 0; y < this.currentMap.height; y++) {
      for (let x = 0; x < this.currentMap.width; x++) {
        const oldTile = oldState.tiles[y]?.[x];
        const newTile = newState.tiles[y]?.[x];
        
        if (!oldTile || !newTile || oldTile.visibility !== newTile.visibility) {
          this.dirtyTiles.add(`${x},${y}`);
          
          for (let dy = -1; dy <= 1; dy++) {
            for (let dx = -1; dx <= 1; dx++) {
              const nx = x + dx;
              const ny = y + dy;
              if (nx >= 0 && nx < this.currentMap.width && ny >= 0 && ny < this.currentMap.height) {
                this.dirtyTiles.add(`${nx},${ny}`);
              }
            }
          }
        }
      }
    }
  }

  private renderFullFog(fogState: FogOfWarState): void {
    if (!this.fogGraphics || !this.exploredGraphics || 
        !this.fogRenderTexture || !this.exploredRenderTexture) return;

    this.fogGraphics.clear();
    this.exploredGraphics.clear();

    this.fogGraphics.beginFill(0x000000, 1);
    this.fogGraphics.drawRect(0, 0, this.totalWidth, this.totalHeight);
    this.fogGraphics.endFill();

    this.exploredGraphics.beginFill(0x000000, 0.5);
    this.exploredGraphics.drawRect(0, 0, this.totalWidth, this.totalHeight);
    this.exploredGraphics.endFill();

    for (let y = 0; y < fogState.tiles.length; y++) {
      for (let x = 0; x < fogState.tiles[y].length; x++) {
        const tile = fogState.tiles[y][x];
        this.drawTile(tile);
      }
    }

    this.renderToTextures();
    this.dirtyTiles.clear();
  }

  private renderDirtyTiles(fogState: FogOfWarState): void {
    if (!this.fogGraphics || !this.exploredGraphics || 
        !this.fogRenderTexture || !this.exploredRenderTexture) return;

    this.fogGraphics.clear();
    this.exploredGraphics.clear();

    for (const tileKey of this.dirtyTiles) {
      const [x, y] = tileKey.split(',').map(Number);
      const tile = fogState.tiles[y]?.[x];
      if (tile) {
        this.drawTile(tile);
      }
    }

    this.renderToTextures();
    this.dirtyTiles.clear();
  }

  private drawTile(tile: FogOfWarTile): void {
    if (!this.fogGraphics || !this.exploredGraphics) return;

    const x = tile.x * this.tileSize;
    const y = tile.y * this.tileSize;
    const padding = this.antialias ? 0.5 : 0;

    switch (tile.visibility) {
      case 'visible':
        this.fogGraphics.beginFill(0x000000, 0);
        this.fogGraphics.drawRect(x - padding, y - padding, this.tileSize + padding * 2, this.tileSize + padding * 2);
        this.fogGraphics.endFill();
        
        this.exploredGraphics.beginFill(0x000000, 0);
        this.exploredGraphics.drawRect(x - padding, y - padding, this.tileSize + padding * 2, this.tileSize + padding * 2);
        this.exploredGraphics.endFill();
        break;
        
      case 'explored':
        this.fogGraphics.beginFill(0x000000, 0);
        this.fogGraphics.drawRect(x - padding, y - padding, this.tileSize + padding * 2, this.tileSize + padding * 2);
        this.fogGraphics.endFill();
        
        this.exploredGraphics.beginFill(0x000000, 0.5);
        this.exploredGraphics.drawRect(x - padding, y - padding, this.tileSize + padding * 2, this.tileSize + padding * 2);
        this.exploredGraphics.endFill();
        break;
        
      case 'hidden':
        this.fogGraphics.beginFill(0x000000, 1);
        this.fogGraphics.drawRect(x - padding, y - padding, this.tileSize + padding * 2, this.tileSize + padding * 2);
        this.fogGraphics.endFill();
        break;
    }
  }

  private renderToTextures(): void {
    if (!this.fogGraphics || !this.exploredGraphics || 
        !this.fogRenderTexture || !this.exploredRenderTexture) return;

    const renderer = this.renderer;
    if (!renderer) return;

    renderer.render(this.fogGraphics, {
      renderTexture: this.fogRenderTexture,
      clear: true,
    });

    renderer.render(this.exploredGraphics, {
      renderTexture: this.exploredRenderTexture,
      clear: true,
    });
  }

  getFogContainer(): Container {
    return this.fogContainer;
  }

  setVisible(visible: boolean): void {
    this.container.visible = visible;
  }

  isVisible(): boolean {
    return this.container.visible;
  }
}

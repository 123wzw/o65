import { Container, Application } from 'pixi.js';
import type { Position } from '@/types';
import { clamp } from '@/utils';

export class CameraController {
  private container: Container;
  private app: Application;
  private zoom = 1;
  private minZoom = 0.25;
  private maxZoom = 4;
  private offset: Position = { x: 0, y: 0 };
  private isDragging = false;
  private lastMousePosition: Position = { x: 0, y: 0 };
  private mapWidth = 0;
  private mapHeight = 0;
  private tileSize = 48;

  constructor(container: Container, app: Application) {
    this.container = container;
    this.app = app;
    this.updateTransform();
  }

  setZoom(zoom: number): void {
    this.zoom = clamp(zoom, this.minZoom, this.maxZoom);
    this.updateTransform();
  }

  getZoom(): number {
    return this.zoom;
  }

  zoomIn(factor = 1.25): void {
    this.setZoom(this.zoom * factor);
  }

  zoomOut(factor = 1.25): void {
    this.setZoom(this.zoom / factor);
  }

  setOffset(offset: Position): void {
    this.offset = { ...offset };
    this.clampOffset();
    this.updateTransform();
  }

  getOffset(): Position {
    return { ...this.offset };
  }

  pan(dx: number, dy: number): void {
    this.offset.x += dx;
    this.offset.y += dy;
    this.clampOffset();
    this.updateTransform();
  }

  startDrag(screenX: number, screenY: number): void {
    this.isDragging = true;
    this.lastMousePosition = { x: screenX, y: screenY };
  }

  drag(screenX: number, screenY: number): void {
    if (!this.isDragging) return;
    
    const dx = screenX - this.lastMousePosition.x;
    const dy = screenY - this.lastMousePosition.y;
    
    this.pan(dx, dy);
    
    this.lastMousePosition = { x: screenX, y: screenY };
  }

  endDrag(): void {
    this.isDragging = false;
  }

  isPanning(): boolean {
    return this.isDragging;
  }

  centerOnMap(map: { width: number; height: number; tileSize: number }): void {
    this.mapWidth = map.width * map.tileSize;
    this.mapHeight = map.height * map.tileSize;
    this.tileSize = map.tileSize;
    
    const screenWidth = this.app.screen.width;
    const screenHeight = this.app.screen.height;
    
    const fitZoomX = screenWidth / this.mapWidth;
    const fitZoomY = screenHeight / this.mapHeight;
    this.zoom = Math.min(fitZoomX, fitZoomY, 1);
    
    this.offset.x = (screenWidth - this.mapWidth * this.zoom) / 2;
    this.offset.y = (screenHeight - this.mapHeight * this.zoom) / 2;
    
    this.updateTransform();
  }

  centerOnPosition(position: Position, tileSize: number): void {
    const screenWidth = this.app.screen.width;
    const screenHeight = this.app.screen.height;
    
    const worldX = position.x * tileSize + tileSize / 2;
    const worldY = position.y * tileSize + tileSize / 2;
    
    this.offset.x = screenWidth / 2 - worldX * this.zoom;
    this.offset.y = screenHeight / 2 - worldY * this.zoom;
    
    this.clampOffset();
    this.updateTransform();
  }

  screenToWorld(screenX: number, screenY: number): Position {
    const worldX = (screenX - this.offset.x) / this.zoom;
    const worldY = (screenY - this.offset.y) / this.zoom;
    return { x: worldX, y: worldY };
  }

  worldToScreen(worldX: number, worldY: number): Position {
    const screenX = worldX * this.zoom + this.offset.x;
    const screenY = worldY * this.zoom + this.offset.y;
    return { x: screenX, y: screenY };
  }

  screenToTile(screenX: number, screenY: number, tileSize: number): Position {
    const world = this.screenToWorld(screenX, screenY);
    return {
      x: Math.floor(world.x / tileSize),
      y: Math.floor(world.y / tileSize),
    };
  }

  reset(): void {
    this.zoom = 1;
    this.offset = { x: 0, y: 0 };
    this.updateTransform();
  }

  setMapSize(width: number, height: number, tileSize: number): void {
    this.mapWidth = width * tileSize;
    this.mapHeight = height * tileSize;
    this.tileSize = tileSize;
  }

  setZoomLimits(min: number, max: number): void {
    this.minZoom = min;
    this.maxZoom = max;
    this.zoom = clamp(this.zoom, min, max);
    this.updateTransform();
  }

  private updateTransform(): void {
    this.container.position.set(this.offset.x, this.offset.y);
    this.container.scale.set(this.zoom);
  }

  private clampOffset(): void {
    if (this.mapWidth === 0 || this.mapHeight === 0) return;
    
    const screenWidth = this.app.screen.width;
    const screenHeight = this.app.screen.height;
    
    const scaledMapWidth = this.mapWidth * this.zoom;
    const scaledMapHeight = this.mapHeight * this.zoom;
    
    if (scaledMapWidth < screenWidth) {
      this.offset.x = (screenWidth - scaledMapWidth) / 2;
    } else {
      const minX = screenWidth - scaledMapWidth;
      const maxX = 0;
      this.offset.x = clamp(this.offset.x, minX, maxX);
    }
    
    if (scaledMapHeight < screenHeight) {
      this.offset.y = (screenHeight - scaledMapHeight) / 2;
    } else {
      const minY = screenHeight - scaledMapHeight;
      const maxY = 0;
      this.offset.y = clamp(this.offset.y, minY, maxY);
    }
  }
}

import { Application, IPointData } from 'pixi.js';
import type { Position, Unit } from '@/types';
import { CameraController } from './CameraController';
import { UnitRenderer } from './UnitRenderer';
import { debounce, throttle } from '@/utils';

interface InputControllerCallbacks {
  onTileClick?: (position: Position) => void;
  onUnitClick?: (unit: Unit) => void;
  onUnitRightClick?: (unit: Unit) => void;
  onMapPan?: (offset: Position) => void;
  onZoom?: (zoom: number) => void;
}

export class InputController {
  private app: Application;
  private cameraController: CameraController;
  private callbacks: InputControllerCallbacks;
  private unitRenderer: UnitRenderer | null = null;
  private isPanning = false;
  private panThreshold = 5;
  private dragStartPosition: Position | null = null;
  private lastTilePosition: Position | null = null;
  private isDestroyed = false;

  constructor(
    app: Application,
    cameraController: CameraController,
    callbacks: InputControllerCallbacks = {}
  ) {
    this.app = app;
    this.cameraController = cameraController;
    this.callbacks = callbacks;
    
    this.setupEventListeners();
  }

  setUnitRenderer(unitRenderer: UnitRenderer): void {
    this.unitRenderer = unitRenderer;
  }

  destroy(): void {
    if (this.isDestroyed) return;
    this.isDestroyed = true;
    
    const canvas = this.app.view as HTMLCanvasElement;
    
    canvas.removeEventListener('mousedown', this.handleMouseDown);
    canvas.removeEventListener('mousemove', this.handleMouseMove);
    canvas.removeEventListener('mouseup', this.handleMouseUp);
    canvas.removeEventListener('mouseleave', this.handleMouseUp);
    canvas.removeEventListener('wheel', this.handleWheel);
    canvas.removeEventListener('contextmenu', this.handleContextMenu);
    canvas.removeEventListener('touchstart', this.handleTouchStart);
    canvas.removeEventListener('touchmove', this.handleTouchMove);
    canvas.removeEventListener('touchend', this.handleTouchEnd);
    
    window.removeEventListener('keydown', this.handleKeyDown);
  }

  private setupEventListeners(): void {
    const canvas = this.app.view as HTMLCanvasElement;
    
    canvas.addEventListener('mousedown', this.handleMouseDown.bind(this));
    canvas.addEventListener('mousemove', this.handleMouseMove.bind(this));
    canvas.addEventListener('mouseup', this.handleMouseUp.bind(this));
    canvas.addEventListener('mouseleave', this.handleMouseUp.bind(this));
    canvas.addEventListener('wheel', this.handleWheel.bind(this), { passive: false });
    canvas.addEventListener('contextmenu', this.handleContextMenu.bind(this));
    
    canvas.addEventListener('touchstart', this.handleTouchStart.bind(this), { passive: false });
    canvas.addEventListener('touchmove', this.handleTouchMove.bind(this), { passive: false });
    canvas.addEventListener('touchend', this.handleTouchEnd.bind(this));
    
    window.addEventListener('keydown', this.handleKeyDown.bind(this));
  }

  private handleMouseDown(e: MouseEvent): void {
    if (this.isDestroyed) return;
    
    if (e.button === 0) {
      this.isPanning = true;
      this.dragStartPosition = { x: e.clientX, y: e.clientY };
      this.cameraController.startDrag(e.clientX, e.clientY);
    }
  }

  private handleMouseMove(e: MouseEvent): void {
    if (this.isDestroyed) return;
    
    if (this.isPanning) {
      this.cameraController.drag(e.clientX, e.clientY);
      this.callbacks.onMapPan?.(this.cameraController.getOffset());
    }
    
    const canvas = this.app.view as HTMLCanvasElement;
    const rect = canvas.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
  }

  private handleMouseUp(e: MouseEvent): void {
    if (this.isDestroyed) return;
    
    if (e.button === 0 && this.isPanning) {
      this.isPanning = false;
      this.cameraController.endDrag();
      
      if (this.dragStartPosition) {
        const dx = Math.abs(e.clientX - this.dragStartPosition.x);
        const dy = Math.abs(e.clientY - this.dragStartPosition.y);
        
        if (dx < this.panThreshold && dy < this.panThreshold) {
          this.handleClick(e.clientX, e.clientY);
        }
      }
      
      this.dragStartPosition = null;
    }
  }

  private handleWheel(e: WheelEvent): void {
    if (this.isDestroyed) return;
    
    e.preventDefault();
    
    const delta = e.deltaY > 0 ? 0.9 : 1.1;
    const oldZoom = this.cameraController.getZoom();
    
    const canvas = this.app.view as HTMLCanvasElement;
    const rect = canvas.getBoundingClientRect();
    const mouseX = e.clientX - rect.left;
    const mouseY = e.clientY - rect.top;
    
    const worldPos = this.cameraController.screenToWorld(mouseX, mouseY);
    
    const newZoom = Math.max(0.25, Math.min(4, oldZoom * delta));
    this.cameraController.setZoom(newZoom);
    
    const newScreenPos = this.cameraController.worldToScreen(worldPos.x, worldPos.y);
    const offsetX = mouseX - newScreenPos.x;
    const offsetY = mouseY - newScreenPos.y;
    
    const currentOffset = this.cameraController.getOffset();
    this.cameraController.setOffset({
      x: currentOffset.x + offsetX,
      y: currentOffset.y + offsetY,
    });
    
    this.callbacks.onZoom?.(this.cameraController.getZoom());
  }

  private handleContextMenu(e: MouseEvent): void {
    e.preventDefault();
    if (this.isDestroyed) return;
    
    const canvas = this.app.view as HTMLCanvasElement;
    const rect = canvas.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    
    const worldPos = this.cameraController.screenToWorld(x, y);
    
    if (this.unitRenderer) {
      const unit = this.unitRenderer.getUnitAtPosition(worldPos.x, worldPos.y);
      if (unit) {
        this.callbacks.onUnitRightClick?.(unit);
        return;
      }
    }
  }

  private handleTouchStart(e: TouchEvent): void {
    if (this.isDestroyed) return;
    e.preventDefault();
    
    if (e.touches.length === 1) {
      const touch = e.touches[0];
      this.isPanning = true;
      this.dragStartPosition = { x: touch.clientX, y: touch.clientY };
      this.cameraController.startDrag(touch.clientX, touch.clientY);
    }
  }

  private handleTouchMove(e: TouchEvent): void {
    if (this.isDestroyed) return;
    e.preventDefault();
    
    if (e.touches.length === 1 && this.isPanning) {
      const touch = e.touches[0];
      this.cameraController.drag(touch.clientX, touch.clientY);
      this.callbacks.onMapPan?.(this.cameraController.getOffset());
    }
  }

  private handleTouchEnd(e: TouchEvent): void {
    if (this.isDestroyed) return;
    
    if (this.isPanning) {
      this.isPanning = false;
      this.cameraController.endDrag();
      
      if (this.dragStartPosition && e.changedTouches.length === 1) {
        const touch = e.changedTouches[0];
        const dx = Math.abs(touch.clientX - this.dragStartPosition.x);
        const dy = Math.abs(touch.clientY - this.dragStartPosition.y);
        
        if (dx < this.panThreshold && dy < this.panThreshold) {
          this.handleClick(touch.clientX, touch.clientY);
        }
      }
      
      this.dragStartPosition = null;
    }
  }

  private handleKeyDown(e: KeyboardEvent): void {
    if (this.isDestroyed) return;
    
    const panSpeed = 20;
    
    switch (e.key) {
      case 'ArrowUp':
      case 'w':
      case 'W':
        this.cameraController.pan(0, panSpeed);
        this.callbacks.onMapPan?.(this.cameraController.getOffset());
        break;
      case 'ArrowDown':
      case 's':
      case 'S':
        this.cameraController.pan(0, -panSpeed);
        this.callbacks.onMapPan?.(this.cameraController.getOffset());
        break;
      case 'ArrowLeft':
      case 'a':
      case 'A':
        this.cameraController.pan(panSpeed, 0);
        this.callbacks.onMapPan?.(this.cameraController.getOffset());
        break;
      case 'ArrowRight':
      case 'd':
      case 'D':
        this.cameraController.pan(-panSpeed, 0);
        this.callbacks.onMapPan?.(this.cameraController.getOffset());
        break;
      case '+':
      case '=':
        this.cameraController.zoomIn();
        this.callbacks.onZoom?.(this.cameraController.getZoom());
        break;
      case '-':
      case '_':
        this.cameraController.zoomOut();
        this.callbacks.onZoom?.(this.cameraController.getZoom());
        break;
      case '0':
        this.cameraController.reset();
        this.callbacks.onMapPan?.(this.cameraController.getOffset());
        this.callbacks.onZoom?.(this.cameraController.getZoom());
        break;
    }
  }

  private handleClick(clientX: number, clientY: number): void {
    const canvas = this.app.view as HTMLCanvasElement;
    const rect = canvas.getBoundingClientRect();
    const x = clientX - rect.left;
    const y = clientY - rect.top;
    
    const worldPos = this.cameraController.screenToWorld(x, y);
    
    if (this.unitRenderer) {
      const unit = this.unitRenderer.getUnitAtPosition(worldPos.x, worldPos.y);
      if (unit) {
        this.callbacks.onUnitClick?.(unit);
        return;
      }
    }
    
    const tileSize = 48;
    const tilePos = {
      x: Math.floor(worldPos.x / tileSize),
      y: Math.floor(worldPos.y / tileSize),
    };
    
    this.callbacks.onTileClick?.(tilePos);
  }
}

import { Container, Graphics, Text, TextStyle } from 'pixi.js';
import type { Unit, Position } from '@/types';
import { getTeamColor, getUnitTypeColor, getHealthColor } from '@/utils';
import { FogOfWarService } from '@/services';
import {
  getPositionOnPath,
  getAttackAnimationOffset,
  getDamageShakeOffset,
  getDeathAnimationScale,
  getDeathAnimationAlpha,
  getDeathAnimationRotation,
  getSpawnAnimationScale,
  getSpawnAnimationAlpha,
  getIdleAnimationOffset,
  getSelectionPulseScale,
  getSelectionAlpha,
} from '@/utils';

interface UnitSpriteData {
  container: Container;
  body: Graphics;
  healthBar: Graphics;
  healthBarBg: Graphics;
  selectionIndicator: Graphics;
  unitText: Text;
  unit: Unit;
  currentPosition: { x: number; y: number };
  targetPosition: { x: number; y: number };
  animationState: UnitAnimationState;
}

interface UnitAnimationState {
  type: 'idle' | 'move' | 'attack' | 'damage' | 'death' | 'spawn' | null;
  progress: number;
  path?: Position[];
  attackTargetId?: string;
  isReturning?: boolean;
  shakeIntensity?: number;
}

export class UnitRenderer {
  private container: Container;
  private unitsContainer: Container;
  private unitSprites: Map<string, UnitSpriteData> = new Map();
  private selectedUnitId: string | null = null;
  private currentTileSize = 48;

  constructor(parentContainer: Container) {
    this.container = new Container();
    this.unitsContainer = new Container();
    this.container.addChild(this.unitsContainer);
    parentContainer.addChild(this.container);
  }

  render(units: Unit[], fogOfWarService: FogOfWarService): void {
    this.clear();
    
    for (const unit of units) {
      if (unit.status !== 'dead' && fogOfWarService.canSeeUnit(unit)) {
        this.renderUnit(unit);
      }
    }
  }

  update(units: Unit[], fogOfWarService: FogOfWarService): void {
    const visibleUnitIds = new Set<string>();
    
    for (const unit of units) {
      if (unit.status !== 'dead' && fogOfWarService.canSeeUnit(unit)) {
        visibleUnitIds.add(unit.id);
        
        if (!this.unitSprites.has(unit.id)) {
          this.renderUnit(unit);
        } else {
          this.updateUnit(unit, fogOfWarService);
        }
      }
    }
    
    for (const [unitId, _sprite] of this.unitSprites) {
      if (!visibleUnitIds.has(unitId)) {
        this.removeUnit(unitId);
      }
    }
  }

  renderUnit(unit: Unit): void {
    if (this.unitSprites.has(unit.id)) return;
    
    const tileSize = this.currentTileSize;
    const container = new Container();
    
    const x = unit.position.x * tileSize + tileSize / 2;
    const y = unit.position.y * tileSize + tileSize / 2;
    
    container.position.set(x, y);
    
    const selectionIndicator = new Graphics();
    selectionIndicator.visible = false;
    
    const body = new Graphics();
    this.drawUnitBody(body, unit, tileSize);
    
    const healthBarBg = new Graphics();
    healthBarBg.beginFill(0x1e293b, 0.8);
    healthBarBg.drawRect(-tileSize * 0.35, -tileSize * 0.45, tileSize * 0.7, tileSize * 0.08);
    healthBarBg.endFill();
    
    const healthBar = new Graphics();
    this.updateHealthBar(healthBar, unit, tileSize);
    
    const textStyle = new TextStyle({
      fontSize: tileSize * 0.2,
      fill: 0xffffff,
      align: 'center',
      stroke: 0x000000,
      strokeThickness: 2,
      fontWeight: 'bold',
    });
    
    const unitText = new Text(this.getUnitLabel(unit), textStyle);
    unitText.anchor.set(0.5, 0);
    unitText.position.y = -tileSize * 0.55;
    
    container.addChild(selectionIndicator);
    container.addChild(body);
    container.addChild(healthBarBg);
    container.addChild(healthBar);
    container.addChild(unitText);
    
    const spriteData: UnitSpriteData = {
      container,
      body,
      healthBar,
      healthBarBg,
      selectionIndicator,
      unitText,
      unit,
      currentPosition: { x, y },
      targetPosition: { x, y },
      animationState: {
        type: 'spawn',
        progress: 0,
      },
    };
    
    this.unitSprites.set(unit.id, spriteData);
    this.unitsContainer.addChild(container);
    
    setTimeout(() => {
      if (this.unitSprites.has(unit.id)) {
        this.unitSprites.get(unit.id)!.animationState.type = 'idle';
      }
    }, 500);
  }

  updateUnit(unit: Unit, _fogOfWarService: FogOfWarService): void {
    const spriteData = this.unitSprites.get(unit.id);
    if (!spriteData) return;
    
    spriteData.unit = unit;
    
    const tileSize = this.currentTileSize;
    const targetX = unit.position.x * tileSize + tileSize / 2;
    const targetY = unit.position.y * tileSize + tileSize / 2;
    
    if (spriteData.animationState.type !== 'move') {
      spriteData.targetPosition = { x: targetX, y: targetY };
    }
    
    this.drawUnitBody(spriteData.body, unit, tileSize);
    this.updateHealthBar(spriteData.healthBar, unit, tileSize);
    spriteData.unitText.text = this.getUnitLabel(unit);
    
    if (this.selectedUnitId === unit.id) {
      this.showSelectionIndicator(spriteData);
    } else {
      spriteData.selectionIndicator.visible = false;
    }
  }

  removeUnit(unitId: string): void {
    const spriteData = this.unitSprites.get(unitId);
    if (spriteData) {
      this.unitsContainer.removeChild(spriteData.container);
      spriteData.container.destroy({ children: true });
      this.unitSprites.delete(unitId);
    }
  }

  selectUnit(unitId: string | null): void {
    if (this.selectedUnitId) {
      const oldSprite = this.unitSprites.get(this.selectedUnitId);
      if (oldSprite) {
        oldSprite.selectionIndicator.visible = false;
      }
    }
    
    this.selectedUnitId = unitId;
    
    if (unitId) {
      const sprite = this.unitSprites.get(unitId);
      if (sprite) {
        this.showSelectionIndicator(sprite);
      }
    }
  }

  setUnitPosition(unitId: string, x: number, y: number): void {
    const spriteData = this.unitSprites.get(unitId);
    if (spriteData) {
      spriteData.container.position.set(x, y);
      spriteData.currentPosition = { x, y };
    }
  }

  getUnitPosition(unitId: string): { x: number; y: number } | null {
    const spriteData = this.unitSprites.get(unitId);
    return spriteData ? { ...spriteData.currentPosition } : null;
  }

  setUnitAnimation(unitId: string, animation: UnitAnimationState): void {
    const spriteData = this.unitSprites.get(unitId);
    if (spriteData) {
      spriteData.animationState = animation;
    }
  }

  setUnitScale(unitId: string, scale: number): void {
    const spriteData = this.unitSprites.get(unitId);
    if (spriteData) {
      spriteData.container.scale.set(scale);
    }
  }

  setUnitAlpha(unitId: string, alpha: number): void {
    const spriteData = this.unitSprites.get(unitId);
    if (spriteData) {
      spriteData.container.alpha = alpha;
    }
  }

  setUnitRotation(unitId: string, rotation: number): void {
    const spriteData = this.unitSprites.get(unitId);
    if (spriteData) {
      spriteData.container.rotation = rotation;
    }
  }

  setTileSize(tileSize: number): void {
    this.currentTileSize = tileSize;
  }

  updateAnimations(): void {
    const time = performance.now();
    
    for (const [_unitId, spriteData] of this.unitSprites) {
      const { animationState } = spriteData;
      
      switch (animationState.type) {
        case 'idle':
          const idleOffset = getIdleAnimationOffset((time % 2000) / 2000);
          spriteData.container.position.y = spriteData.currentPosition.y + idleOffset.y;
          break;
          
        case 'move':
          if (animationState.path) {
            const pos = getPositionOnPath(
              animationState.path,
              animationState.progress,
              this.currentTileSize
            );
            spriteData.container.position.set(pos.x, pos.y);
            spriteData.currentPosition = pos;
          }
          break;
          
        case 'attack':
          const attackOffset = getAttackAnimationOffset(
            animationState.progress,
            animationState.isReturning || false
          );
          spriteData.container.position.set(
            spriteData.currentPosition.x + attackOffset.x,
            spriteData.currentPosition.y + attackOffset.y
          );
          break;
          
        case 'damage':
          const shakeOffset = getDamageShakeOffset(
            animationState.progress,
            animationState.shakeIntensity || 5
          );
          spriteData.container.position.set(
            spriteData.currentPosition.x + shakeOffset.x,
            spriteData.currentPosition.y + shakeOffset.y
          );
          break;
          
        case 'death':
          const deathScale = getDeathAnimationScale(animationState.progress);
          const deathAlpha = getDeathAnimationAlpha(animationState.progress);
          const deathRotation = getDeathAnimationRotation(animationState.progress);
          spriteData.container.scale.set(deathScale);
          spriteData.container.alpha = deathAlpha;
          spriteData.container.rotation = deathRotation;
          break;
          
        case 'spawn':
          const spawnScale = getSpawnAnimationScale(animationState.progress);
          const spawnAlpha = getSpawnAnimationAlpha(animationState.progress);
          spriteData.container.scale.set(spawnScale);
          spriteData.container.alpha = spawnAlpha;
          break;
      }
      
      if (this.selectedUnitId === spriteData.unit.id) {
        this.updateSelectionIndicator(spriteData, time);
      }
    }
  }

  clear(): void {
    for (const [_unitId, spriteData] of this.unitSprites) {
      this.unitsContainer.removeChild(spriteData.container);
      spriteData.container.destroy({ children: true });
    }
    this.unitSprites.clear();
    this.selectedUnitId = null;
  }

  destroy(): void {
    this.clear();
    this.container.parent?.removeChild(this.container);
    this.container.destroy();
  }

  getUnitAtPosition(worldX: number, worldY: number): Unit | null {
    for (const [_unitId, spriteData] of this.unitSprites) {
      const bounds = spriteData.container.getBounds();
      if (worldX >= bounds.x && worldX <= bounds.x + bounds.width &&
          worldY >= bounds.y && worldY <= bounds.y + bounds.height) {
        return spriteData.unit;
      }
    }
    return null;
  }

  getAllUnits(): Unit[] {
    return Array.from(this.unitSprites.values()).map(s => s.unit);
  }

  private drawUnitBody(graphics: Graphics, unit: Unit, tileSize: number): void {
    graphics.clear();
    
    const teamColor = parseInt(getTeamColor(unit.team).replace('#', ''), 16);
    const unitTypeColor = parseInt(getUnitTypeColor(unit.type).replace('#', ''), 16);
    
    const size = tileSize * 0.35;
    
    graphics.lineStyle(2, teamColor, 1);
    
    switch (unit.type) {
      case 'infantry':
        graphics.beginFill(unitTypeColor);
        graphics.drawCircle(0, 0, size);
        graphics.endFill();
        graphics.beginFill(0xffffff);
        graphics.drawCircle(-size * 0.3, -size * 0.1, size * 0.2);
        graphics.drawCircle(size * 0.3, -size * 0.1, size * 0.2);
        graphics.endFill();
        break;
        
      case 'tank':
        graphics.beginFill(unitTypeColor);
        graphics.drawRect(-size, -size * 0.6, size * 2, size * 1.2);
        graphics.endFill();
        graphics.beginFill(unitTypeColor);
        graphics.drawRect(-size * 0.5, -size * 0.8, size, size * 0.4);
        graphics.endFill();
        graphics.beginFill(teamColor);
        graphics.drawRect(0, -size * 0.1, size * 1.2, size * 0.2);
        graphics.endFill();
        break;
        
      case 'artillery':
        graphics.beginFill(unitTypeColor);
        graphics.drawCircle(0, 0, size * 0.8);
        graphics.endFill();
        graphics.beginFill(teamColor);
        graphics.drawRect(0, -size * 0.15, size * 1.5, size * 0.3);
        graphics.endFill();
        break;
        
      case 'aircraft':
        graphics.beginFill(unitTypeColor);
        graphics.moveTo(0, -size);
        graphics.lineTo(size, size * 0.5);
        graphics.lineTo(0, size * 0.3);
        graphics.lineTo(-size, size * 0.5);
        graphics.closePath();
        graphics.endFill();
        break;
        
      case 'ship':
        graphics.beginFill(unitTypeColor);
        graphics.moveTo(size, 0);
        graphics.lineTo(size * 0.5, size * 0.5);
        graphics.lineTo(-size, size * 0.5);
        graphics.lineTo(-size, -size * 0.3);
        graphics.lineTo(-size * 0.3, -size * 0.5);
        graphics.lineTo(size * 0.5, -size * 0.3);
        graphics.closePath();
        graphics.endFill();
        graphics.beginFill(teamColor);
        graphics.drawRect(-size * 0.1, -size * 0.8, size * 0.2, size * 0.4);
        graphics.endFill();
        break;
        
      case 'helicopter':
        graphics.beginFill(unitTypeColor);
        graphics.drawCircle(0, 0, size * 0.6);
        graphics.endFill();
        graphics.lineStyle(2, 0x94a3b8, 0.8);
        graphics.moveTo(-size * 1.5, 0);
        graphics.lineTo(size * 1.5, 0);
        graphics.lineStyle(2, teamColor, 1);
        graphics.moveTo(0, -size * 0.2);
        graphics.lineTo(size * 0.8, size * 0.3);
        break;
        
      case 'sniper':
        graphics.beginFill(unitTypeColor);
        graphics.drawCircle(0, 0, size * 0.7);
        graphics.endFill();
        graphics.beginFill(teamColor);
        graphics.drawRect(0, -size * 0.1, size * 1.3, size * 0.15);
        graphics.endFill();
        break;
        
      case 'engineer':
        graphics.beginFill(unitTypeColor);
        graphics.drawCircle(0, 0, size * 0.8);
        graphics.endFill();
        graphics.beginFill(0xfbbf24);
        graphics.drawRect(-size * 0.6, -size * 0.2, size * 0.4, size * 0.4);
        graphics.drawRect(size * 0.2, -size * 0.2, size * 0.4, size * 0.4);
        graphics.endFill();
        break;
        
      default:
        graphics.beginFill(unitTypeColor);
        graphics.drawCircle(0, 0, size);
        graphics.endFill();
    }
    
    if (unit.hasMoved && unit.hasAttacked) {
      graphics.beginFill(0x000000, 0.4);
      graphics.drawCircle(0, 0, size * 1.2);
      graphics.endFill();
    } else if (unit.hasMoved || unit.hasAttacked) {
      graphics.beginFill(0x000000, 0.2);
      graphics.drawCircle(0, 0, size * 1.1);
      graphics.endFill();
    }
  }

  private updateHealthBar(graphics: Graphics, unit: Unit, tileSize: number): void {
    graphics.clear();
    
    const healthPercent = unit.health / unit.maxHealth;
    const color = parseInt(getHealthColor(healthPercent).replace('#', ''), 16);
    const width = tileSize * 0.7 * healthPercent;
    
    graphics.beginFill(color);
    graphics.drawRect(-tileSize * 0.35, -tileSize * 0.45, width, tileSize * 0.08);
    graphics.endFill();
  }

  private getUnitLabel(unit: Unit): string {
    const labels: Record<string, string> = {
      infantry: '步',
      tank: '坦',
      artillery: '炮',
      aircraft: '机',
      ship: '舰',
      helicopter: '升',
      sniper: '狙',
      engineer: '工',
    };
    return labels[unit.type] || '?';
  }

  private showSelectionIndicator(spriteData: UnitSpriteData): void {
    const { selectionIndicator, unit } = spriteData;
    const tileSize = this.currentTileSize;
    
    selectionIndicator.clear();
    selectionIndicator.visible = true;
    
    const size = tileSize * 0.5;
    const color = parseInt(getTeamColor(unit.team).replace('#', ''), 16);
    
    selectionIndicator.lineStyle(3, color, getSelectionAlpha(performance.now()));
    selectionIndicator.drawCircle(0, 0, size * getSelectionPulseScale(performance.now()));
    
    selectionIndicator.beginFill(color, 0.2);
    selectionIndicator.drawCircle(0, 0, size * 0.8);
    selectionIndicator.endFill();
  }

  private updateSelectionIndicator(spriteData: UnitSpriteData, time: number): void {
    const { selectionIndicator, unit } = spriteData;
    const tileSize = this.currentTileSize;
    const size = tileSize * 0.5;
    const color = parseInt(getTeamColor(unit.team).replace('#', ''), 16);
    
    selectionIndicator.clear();
    selectionIndicator.lineStyle(3, color, getSelectionAlpha(time));
    selectionIndicator.drawCircle(0, 0, size * getSelectionPulseScale(time));
    selectionIndicator.beginFill(color, 0.2);
    selectionIndicator.drawCircle(0, 0, size * 0.8);
    selectionIndicator.endFill();
  }

  getUnitsContainer(): Container {
    return this.unitsContainer;
  }
}

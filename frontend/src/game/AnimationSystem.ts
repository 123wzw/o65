import type { Unit, Position, UnitAnimation } from '@/types';
import { UnitRenderer } from './UnitRenderer';
import { UnitAnimationService } from '@/services';

interface ActiveAnimation {
  unitId: string;
  type: string;
  startTime: number;
  duration: number;
  onComplete?: () => void;
}

export class AnimationSystem {
  private animationService: UnitAnimationService;
  private activeAnimations: Map<string, ActiveAnimation> = new Map();

  constructor() {
    this.animationService = UnitAnimationService.getInstance();
  }

  animateMove(
    unit: Unit,
    path: Position[],
    unitRenderer: UnitRenderer,
    onComplete?: () => void
  ): void {
    const animationId = this.getAnimationId(unit.id, 'move');
    
    unitRenderer.setUnitAnimation(unit.id, {
      type: 'move',
      progress: 0,
      path,
    });
    
    this.animationService.createMoveAnimation(
      unit,
      path,
      (animation, progress) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'move',
          progress,
          path,
        });
      },
      (animation) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'idle',
          progress: 0,
        });
        this.activeAnimations.delete(animationId);
        onComplete?.();
      }
    );
    
    this.activeAnimations.set(animationId, {
      unitId: unit.id,
      type: 'move',
      startTime: Date.now(),
      duration: path.length * 500,
      onComplete,
    });
  }

  animateAttack(
    attacker: Unit,
    target: Unit,
    unitRenderer: UnitRenderer,
    onComplete?: () => void
  ): void {
    const animationId = this.getAnimationId(attacker.id, 'attack');
    
    unitRenderer.setUnitAnimation(attacker.id, {
      type: 'attack',
      progress: 0,
      attackTargetId: target.id,
      isReturning: false,
    });
    
    this.animationService.createAttackAnimation(
      attacker,
      target.id,
      (animation, progress) => {
        const isReturning = progress > 0.5;
        unitRenderer.setUnitAnimation(attacker.id, {
          type: 'attack',
          progress,
          attackTargetId: target.id,
          isReturning,
        });
      },
      (animation) => {
        unitRenderer.setUnitAnimation(attacker.id, {
          type: 'idle',
          progress: 0,
        });
        this.activeAnimations.delete(animationId);
        onComplete?.();
      }
    );
    
    this.activeAnimations.set(animationId, {
      unitId: attacker.id,
      type: 'attack',
      startTime: Date.now(),
      duration: 300,
      onComplete,
    });
  }

  animateDamage(
    unit: Unit,
    unitRenderer: UnitRenderer,
    onComplete?: () => void
  ): void {
    const animationId = this.getAnimationId(unit.id, 'damage');
    
    unitRenderer.setUnitAnimation(unit.id, {
      type: 'damage',
      progress: 0,
      shakeIntensity: 8,
    });
    
    this.animationService.createDamageAnimation(
      unit,
      (animation, progress) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'damage',
          progress,
          shakeIntensity: 8,
        });
      },
      (animation) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'idle',
          progress: 0,
        });
        this.activeAnimations.delete(animationId);
        onComplete?.();
      }
    );
    
    this.activeAnimations.set(animationId, {
      unitId: unit.id,
      type: 'damage',
      startTime: Date.now(),
      duration: 200,
      onComplete,
    });
  }

  animateDeath(
    unit: Unit,
    unitRenderer: UnitRenderer,
    onComplete?: () => void
  ): void {
    const animationId = this.getAnimationId(unit.id, 'death');
    
    unitRenderer.setUnitAnimation(unit.id, {
      type: 'death',
      progress: 0,
    });
    
    this.animationService.createDeathAnimation(
      unit,
      (animation, progress) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'death',
          progress,
        });
      },
      (animation) => {
        this.activeAnimations.delete(animationId);
        onComplete?.();
      }
    );
    
    this.activeAnimations.set(animationId, {
      unitId: unit.id,
      type: 'death',
      startTime: Date.now(),
      duration: 1000,
      onComplete,
    });
  }

  animateSpawn(
    unit: Unit,
    unitRenderer: UnitRenderer,
    onComplete?: () => void
  ): void {
    const animationId = this.getAnimationId(unit.id, 'spawn');
    
    unitRenderer.setUnitAnimation(unit.id, {
      type: 'spawn',
      progress: 0,
    });
    
    this.animationService.createSpawnAnimation(
      unit,
      (animation, progress) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'spawn',
          progress,
        });
      },
      (animation) => {
        unitRenderer.setUnitAnimation(unit.id, {
          type: 'idle',
          progress: 0,
        });
        this.activeAnimations.delete(animationId);
        onComplete?.();
      }
    );
    
    this.activeAnimations.set(animationId, {
      unitId: unit.id,
      type: 'spawn',
      startTime: Date.now(),
      duration: 500,
      onComplete,
    });
  }

  isAnimating(unitId: string): boolean {
    return this.animationService.isAnimating(unitId);
  }

  cancelAnimation(unitId: string): void {
    this.animationService.cancelUnitAnimations(unitId);
    
    const animationIds = [...this.activeAnimations.keys()].filter(
      id => id.startsWith(unitId)
    );
    animationIds.forEach(id => this.activeAnimations.delete(id));
  }

  cancelAllAnimations(): void {
    this.animationService.cancelAllAnimations();
    this.activeAnimations.clear();
  }

  setAnimationSpeed(speed: number): void {
    this.animationService.setAnimationSpeed(speed);
  }

  getAnimationSpeed(): number {
    return this.animationService.getAnimationSpeed();
  }

  pause(): void {
    this.animationService.pause();
  }

  resume(): void {
    this.animationService.resume();
  }

  update(_deltaTime: number): void {
    // Animation updates handled by UnitAnimationService and UnitRenderer
  }

  destroy(): void {
    this.cancelAllAnimations();
  }

  getActiveAnimations(): UnitAnimation[] {
    return this.animationService.getActiveAnimations();
  }

  private getAnimationId(unitId: string, type: string): string {
    return `${unitId}-${type}-${Date.now()}`;
  }
}

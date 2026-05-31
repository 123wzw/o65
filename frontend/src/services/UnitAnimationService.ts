import type { Unit, UnitAnimation, Position, AnimationType } from '@/types';
import { getAnimationDuration, easeInOutQuad } from '@/utils';

type AnimationCompleteCallback = (animation: UnitAnimation) => void;
type AnimationUpdateCallback = (animation: UnitAnimation, progress: number) => void;

export class UnitAnimationService {
  private static instance: UnitAnimationService;
  private animations: Map<string, UnitAnimation> = new Map();
  private animationFrameId: number | null = null;
  private lastTime = 0;
  private completeHandlers: Map<string, AnimationCompleteCallback> = new Map();
  private updateHandlers: Map<string, AnimationUpdateCallback> = new Map();
  private animationSpeed = 1;

  private constructor() {}

  static getInstance(): UnitAnimationService {
    if (!UnitAnimationService.instance) {
      UnitAnimationService.instance = new UnitAnimationService();
    }
    return UnitAnimationService.instance;
  }

  setAnimationSpeed(speed: number): void {
    this.animationSpeed = Math.max(0.25, Math.min(4, speed));
  }

  getAnimationSpeed(): number {
    return this.animationSpeed;
  }

  createMoveAnimation(
    unit: Unit,
    path: Position[],
    onUpdate?: AnimationUpdateCallback,
    onComplete?: AnimationCompleteCallback
  ): UnitAnimation {
    const distance = path.length - 1;
    const animation: UnitAnimation = {
      unitId: unit.id,
      type: 'move',
      startTime: performance.now(),
      duration: getAnimationDuration('move', distance),
      from: path[0],
      to: path[path.length - 1],
      progress: 0,
    };

    this.addAnimation(animation, onUpdate, onComplete);
    return animation;
  }

  createAttackAnimation(
    unit: Unit,
    targetUnitId: string,
    onUpdate?: AnimationUpdateCallback,
    onComplete?: AnimationCompleteCallback
  ): UnitAnimation {
    const animation: UnitAnimation = {
      unitId: unit.id,
      type: 'attack',
      startTime: performance.now(),
      duration: getAnimationDuration('attack'),
      targetUnitId,
      progress: 0,
    };

    this.addAnimation(animation, onUpdate, onComplete);
    return animation;
  }

  createDamageAnimation(
    unit: Unit,
    onUpdate?: AnimationUpdateCallback,
    onComplete?: AnimationCompleteCallback
  ): UnitAnimation {
    const animation: UnitAnimation = {
      unitId: unit.id,
      type: 'damage',
      startTime: performance.now(),
      duration: getAnimationDuration('damage'),
      progress: 0,
    };

    this.addAnimation(animation, onUpdate, onComplete);
    return animation;
  }

  createDeathAnimation(
    unit: Unit,
    onUpdate?: AnimationUpdateCallback,
    onComplete?: AnimationCompleteCallback
  ): UnitAnimation {
    const animation: UnitAnimation = {
      unitId: unit.id,
      type: 'death',
      startTime: performance.now(),
      duration: getAnimationDuration('death'),
      progress: 0,
    };

    this.addAnimation(animation, onUpdate, onComplete);
    return animation;
  }

  createSpawnAnimation(
    unit: Unit,
    onUpdate?: AnimationUpdateCallback,
    onComplete?: AnimationCompleteCallback
  ): UnitAnimation {
    const animation: UnitAnimation = {
      unitId: unit.id,
      type: 'spawn',
      startTime: performance.now(),
      duration: getAnimationDuration('spawn'),
      progress: 0,
    };

    this.addAnimation(animation, onUpdate, onComplete);
    return animation;
  }

  addAnimation(
    animation: UnitAnimation,
    onUpdate?: AnimationUpdateCallback,
    onComplete?: AnimationCompleteCallback
  ): void {
    const animationId = this.getAnimationId(animation);
    this.animations.set(animationId, animation);
    
    if (onUpdate) {
      this.updateHandlers.set(animationId, onUpdate);
    }
    if (onComplete) {
      this.completeHandlers.set(animationId, onComplete);
    }

    this.startAnimationLoop();
  }

  cancelAnimation(animationId: string): void {
    this.animations.delete(animationId);
    this.updateHandlers.delete(animationId);
    this.completeHandlers.delete(animationId);

    if (this.animations.size === 0) {
      this.stopAnimationLoop();
    }
  }

  cancelUnitAnimations(unitId: string): void {
    const animationIds = [...this.animations.keys()].filter(id => id.startsWith(unitId));
    animationIds.forEach(id => this.cancelAnimation(id));
  }

  cancelAllAnimations(): void {
    this.animations.clear();
    this.updateHandlers.clear();
    this.completeHandlers.clear();
    this.stopAnimationLoop();
  }

  isAnimating(unitId: string): boolean {
    return [...this.animations.keys()].some(id => id.startsWith(unitId));
  }

  getAnimationType(unitId: string): AnimationType | null {
    for (const [id, animation] of this.animations) {
      if (id.startsWith(unitId)) {
        return animation.type;
      }
    }
    return null;
  }

  getActiveAnimations(): UnitAnimation[] {
    return [...this.animations.values()];
  }

  private startAnimationLoop(): void {
    if (this.animationFrameId !== null) return;
    
    this.lastTime = performance.now();
    this.animationFrameId = requestAnimationFrame(this.animate.bind(this));
  }

  private stopAnimationLoop(): void {
    if (this.animationFrameId !== null) {
      cancelAnimationFrame(this.animationFrameId);
      this.animationFrameId = null;
    }
  }

  private animate(currentTime: number): void {
    (currentTime - this.lastTime) * this.animationSpeed;
    this.lastTime = currentTime;

    const completedAnimations: string[] = [];

    for (const [animationId, animation] of this.animations) {
      const elapsed = currentTime - animation.startTime;
      const rawProgress = Math.min(1, elapsed / animation.duration);
      const easedProgress = easeInOutQuad(rawProgress);
      animation.progress = easedProgress;

      const updateHandler = this.updateHandlers.get(animationId);
      if (updateHandler) {
        updateHandler(animation, easedProgress);
      }

      if (rawProgress >= 1) {
        completedAnimations.push(animationId);
      }
    }

    completedAnimations.forEach(animationId => {
      const animation = this.animations.get(animationId);
      if (animation) {
        const completeHandler = this.completeHandlers.get(animationId);
        if (completeHandler) {
          completeHandler(animation);
        }
      }
      this.cancelAnimation(animationId);
    });

    if (this.animations.size > 0) {
      this.animationFrameId = requestAnimationFrame(this.animate.bind(this));
    } else {
      this.stopAnimationLoop();
    }
  }

  private getAnimationId(animation: UnitAnimation): string {
    return `${animation.unitId}-${animation.type}-${Date.now()}`;
  }

  pause(): void {
    this.stopAnimationLoop();
  }

  resume(): void {
    if (this.animations.size > 0) {
      this.lastTime = performance.now();
      this.startAnimationLoop();
    }
  }
}

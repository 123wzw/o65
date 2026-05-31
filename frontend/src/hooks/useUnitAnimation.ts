import { useEffect, useRef, useCallback } from 'react';
import type { UnitAnimation, AnimationType } from '@/types';
import { UnitAnimationService } from '@/services';

export const useUnitAnimation = () => {
  const animationServiceRef = useRef<UnitAnimationService | null>(null);
  const animationsRef = useRef<Map<string, UnitAnimation & { id: string; isPlaying: boolean; isLooping: boolean }>>(new Map());

  useEffect(() => {
    animationServiceRef.current = UnitAnimationService.getInstance();
    
    return () => {
      animationsRef.current.clear();
    };
  }, []);

  const playAnimation = useCallback((
    unitId: string,
    type: AnimationType,
    config: {
      duration?: number;
      loop?: boolean;
      onComplete?: () => void;
      onUpdate?: (progress: number) => void;
    } = {}
  ): string => {
    if (!animationServiceRef.current) return '';

    const animationId = `${unitId}-${type}-${Date.now()}`;
    const animation: UnitAnimation & { id: string; isPlaying: boolean; isLooping: boolean } = {
      id: animationId,
      unitId,
      type,
      progress: 0,
      duration: config.duration || 500,
      startTime: Date.now(),
      isPlaying: true,
      isLooping: config.loop || false,
    };

    animationsRef.current.set(animationId, animation);

    animationServiceRef.current.addAnimation(
      animation,
      (anim, progress) => {
        const a = animationsRef.current.get(animationId);
        if (a) {
          a.progress = progress;
          animationsRef.current.set(animationId, a);
        }
        config.onUpdate?.(progress);
      },
      (anim) => {
        if (!config.loop) {
          animationsRef.current.delete(animationId);
        }
        config.onComplete?.();
      }
    );

    return animationId;
  }, []);

  const stopAnimation = useCallback((animationId: string) => {
    if (!animationServiceRef.current) return;
    animationServiceRef.current.cancelAnimation(animationId);
    animationsRef.current.delete(animationId);
  }, []);

  const stopAllUnitAnimations = useCallback((unitId: string) => {
    if (!animationServiceRef.current) return;
    animationServiceRef.current.cancelUnitAnimations(unitId);
    animationsRef.current.forEach((anim, id) => {
      if (anim.unitId === unitId) {
        animationsRef.current.delete(id);
      }
    });
  }, []);

  const getAnimationProgress = useCallback((animationId: string): number => {
    return animationsRef.current.get(animationId)?.progress || 0;
  }, []);

  const isUnitAnimating = useCallback((unitId: string): boolean => {
    for (const anim of animationsRef.current.values()) {
      if (anim.unitId === unitId && anim.isPlaying) {
        return true;
      }
    }
    return false;
  }, []);

  return {
    playAnimation,
    stopAnimation,
    stopAllUnitAnimations,
    getAnimationProgress,
    isUnitAnimating,
  };
};

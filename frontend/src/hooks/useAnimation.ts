import { useEffect, useRef, useCallback } from 'react';
import type { AnimationType } from '@/types';
import { easeInOutQuad } from '@/utils';

interface AnimationState<T> {
  currentValue: T;
  isAnimating: boolean;
  fromValue: T;
  toValue: T;
}

interface UseAnimationReturn<T> {
  value: T;
  start: () => void;
  stop: () => void;
  reset: () => void;
  isAnimating: boolean;
}

export function useAnimation<T extends number | number[]>(
  from: T,
  to: T,
  duration: number = 500,
  easing: (t: number) => number = easeInOutQuad,
  onComplete?: () => void
): UseAnimationReturn<T> {
  const animationRef = useRef<number | null>(null);
  const startTimeRef = useRef<number | null>(null);
  const stateRef = useRef<AnimationState<T>>({
    currentValue: from,
    isAnimating: false,
    fromValue: from,
    toValue: to,
  });

  const animate = useCallback((timestamp: number) => {
    if (startTimeRef.current === null) {
      startTimeRef.current = timestamp;
    }

    const elapsed = timestamp - startTimeRef.current;
    const progress = Math.min(elapsed / duration, 1);
    const easedProgress = easing(progress);

    if (Array.isArray(from) && Array.isArray(to)) {
      stateRef.current.currentValue = from.map((start, index) => {
        const delta = to[index] - start;
        return (start + delta * easedProgress) as any;
      }) as T;
    } else {
      const delta = (to as number) - (from as number);
      stateRef.current.currentValue = ((from as number) + delta * easedProgress) as T;
    }

    if (progress < 1) {
      animationRef.current = requestAnimationFrame(animate);
    } else {
      stateRef.current.isAnimating = false;
      stateRef.current.currentValue = to;
      onComplete?.();
    }
  }, [from, to, duration, easing, onComplete]);

  const start = useCallback(() => {
    if (stateRef.current.isAnimating) return;

    stateRef.current.isAnimating = true;
    stateRef.current.fromValue = from;
    stateRef.current.toValue = to;
    startTimeRef.current = null;
    animationRef.current = requestAnimationFrame(animate);
  }, [from, to, animate]);

  const stop = useCallback(() => {
    if (animationRef.current) {
      cancelAnimationFrame(animationRef.current);
      animationRef.current = null;
    }
    stateRef.current.isAnimating = false;
  }, []);

  const reset = useCallback(() => {
    stop();
    stateRef.current.currentValue = from;
  }, [from, stop]);

  useEffect(() => {
    return () => {
      stop();
    };
  }, [stop]);

  return {
    value: stateRef.current.currentValue,
    start,
    stop,
    reset,
    isAnimating: stateRef.current.isAnimating,
  };
}

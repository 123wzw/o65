import { useState, useEffect, useRef, useCallback } from 'react';

interface MousePosition {
  x: number;
  y: number;
  screenX: number;
  screenY: number;
  movementX: number;
  movementY: number;
}

interface MousePositionOptions {
  trackMovement?: boolean;
  elementRef?: React.RefObject<HTMLElement>;
  throttleMs?: number;
}

export const useMousePosition = (options: MousePositionOptions = {}) => {
  const { trackMovement = false, elementRef, throttleMs = 0 } = options;
  const [position, setPosition] = useState<MousePosition>({
    x: 0,
    y: 0,
    screenX: 0,
    screenY: 0,
    movementX: 0,
    movementY: 0,
  });
  const lastThrottleTimeRef = useRef<number>(0);
  const lastPositionRef = useRef<{ x: number; y: number }>({ x: 0, y: 0 });

  const handleMouseMove = useCallback((e: MouseEvent) => {
    if (throttleMs > 0) {
      const now = Date.now();
      if (now - lastThrottleTimeRef.current < throttleMs) {
        return;
      }
      lastThrottleTimeRef.current = now;
    }

    let x = e.clientX;
    let y = e.clientY;

    if (elementRef?.current) {
      const rect = elementRef.current.getBoundingClientRect();
      x = e.clientX - rect.left;
      y = e.clientY - rect.top;
    }

    const movementX = trackMovement ? x - lastPositionRef.current.x : 0;
    const movementY = trackMovement ? y - lastPositionRef.current.y : 0;

    lastPositionRef.current = { x, y };

    setPosition({
      x,
      y,
      screenX: e.clientX,
      screenY: e.clientY,
      movementX,
      movementY,
    });
  }, [elementRef, throttleMs, trackMovement]);

  useEffect(() => {
    const target = elementRef?.current || window;
    target.addEventListener('mousemove', handleMouseMove as EventListener);

    return () => {
      target.removeEventListener('mousemove', handleMouseMove as EventListener);
    };
  }, [handleMouseMove, elementRef]);

  return position;
};

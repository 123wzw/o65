import { useEffect, useRef, useCallback } from 'react';

interface KeyboardOptions {
  preventDefault?: boolean;
  enabled?: boolean;
}

type KeyHandler = (e: KeyboardEvent) => void;

export const useKeyboard = (options: KeyboardOptions = {}) => {
  const { preventDefault = false, enabled = true } = options;
  const keyDownHandlersRef = useRef<Map<string, KeyHandler>>(new Map());
  const keyUpHandlersRef = useRef<Map<string, KeyHandler>>(new Map());
  const pressedKeysRef = useRef<Set<string>>(new Set());

  const handleKeyDown = useCallback((e: KeyboardEvent) => {
    if (!enabled) return;
    if (preventDefault) {
      e.preventDefault();
    }

    pressedKeysRef.current.add(e.key);
    
    const handler = keyDownHandlersRef.current.get(e.key.toLowerCase());
    if (handler) {
      handler(e);
    }
  }, [enabled, preventDefault]);

  const handleKeyUp = useCallback((e: KeyboardEvent) => {
    if (!enabled) return;
    
    pressedKeysRef.current.delete(e.key);
    
    const handler = keyUpHandlersRef.current.get(e.key.toLowerCase());
    if (handler) {
      handler(e);
    }
  }, [enabled]);

  useEffect(() => {
    window.addEventListener('keydown', handleKeyDown);
    window.addEventListener('keyup', handleKeyUp);

    return () => {
      window.removeEventListener('keydown', handleKeyDown);
      window.removeEventListener('keyup', handleKeyUp);
      pressedKeysRef.current.clear();
    };
  }, [handleKeyDown, handleKeyUp]);

  const onKeyDown = useCallback((key: string, handler: KeyHandler) => {
    keyDownHandlersRef.current.set(key.toLowerCase(), handler);
    return () => keyDownHandlersRef.current.delete(key.toLowerCase());
  }, []);

  const onKeyUp = useCallback((key: string, handler: KeyHandler) => {
    keyUpHandlersRef.current.set(key.toLowerCase(), handler);
    return () => keyUpHandlersRef.current.delete(key.toLowerCase());
  }, []);

  const onKeyPress = useCallback((key: string, handler: KeyHandler) => {
    const unregisterDown = onKeyDown(key, handler);
    return unregisterDown;
  }, [onKeyDown]);

  const isKeyPressed = useCallback((key: string): boolean => {
    return pressedKeysRef.current.has(key.toLowerCase());
  }, []);

  const onCombination = useCallback((keys: string[], handler: KeyHandler) => {
    const checkCombination = (e: KeyboardEvent) => {
      const allPressed = keys.every(key => pressedKeysRef.current.has(key.toLowerCase()));
      if (allPressed) {
        handler(e);
      }
    };

    keys.forEach(key => {
      keyDownHandlersRef.current.set(key.toLowerCase(), checkCombination);
    });

    return () => {
      keys.forEach(key => {
        keyDownHandlersRef.current.delete(key.toLowerCase());
      });
    };
  }, []);

  return {
    onKeyDown,
    onKeyUp,
    onKeyPress,
    isKeyPressed,
    onCombination,
  };
};

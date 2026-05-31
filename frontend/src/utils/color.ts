export const hexToRgb = (hex: string): { r: number; g: number; b: number } => {
  const result = /^#?([a-f\d]{2})([a-f\d]{2})([a-f\d]{2})$/i.exec(hex);
  return result
    ? {
        r: parseInt(result[1], 16),
        g: parseInt(result[2], 16),
        b: parseInt(result[3], 16),
      }
    : { r: 0, g: 0, b: 0 };
};

export const rgbToHex = (r: number, g: number, b: number): string => {
  return '#' + ((1 << 24) + (r << 16) + (g << 8) + b).toString(16).slice(1);
};

export const rgbToHsl = (
  r: number,
  g: number,
  b: number
): { h: number; s: number; l: number } => {
  r /= 255;
  g /= 255;
  b /= 255;
  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  let h = 0;
  let s = 0;
  const l = (max + min) / 2;

  if (max !== min) {
    const d = max - min;
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
    switch (max) {
      case r:
        h = ((g - b) / d + (g < b ? 6 : 0)) / 6;
        break;
      case g:
        h = ((b - r) / d + 2) / 6;
        break;
      case b:
        h = ((r - g) / d + 4) / 6;
        break;
    }
  }

  return { h: h * 360, s: s * 100, l: l * 100 };
};

export const hslToRgb = (
  h: number,
  s: number,
  l: number
): { r: number; g: number; b: number } => {
  h /= 360;
  s /= 100;
  l /= 100;
  let r, g, b;

  if (s === 0) {
    r = g = b = l;
  } else {
    const hue2rgb = (p: number, q: number, t: number) => {
      if (t < 0) t += 1;
      if (t > 1) t -= 1;
      if (t < 1 / 6) return p + (q - p) * 6 * t;
      if (t < 1 / 2) return q;
      if (t < 2 / 3) return p + (q - p) * (2 / 3 - t) * 6;
      return p;
    };
    const q = l < 0.5 ? l * (1 + s) : l + s - l * s;
    const p = 2 * l - q;
    r = hue2rgb(p, q, h + 1 / 3);
    g = hue2rgb(p, q, h);
    b = hue2rgb(p, q, h - 1 / 3);
  }

  return {
    r: Math.round(r * 255),
    g: Math.round(g * 255),
    b: Math.round(b * 255),
  };
};

export const lerpColor = (color1: string, color2: string, t: number): string => {
  const c1 = hexToRgb(color1);
  const c2 = hexToRgb(color2);
  const r = Math.round(c1.r + (c2.r - c1.r) * t);
  const g = Math.round(c1.g + (c2.g - c1.g) * t);
  const b = Math.round(c1.b + (c2.b - c1.b) * t);
  return rgbToHex(r, g, b);
};

export const getTeamColor = (team: number): string => {
  const colors: Record<number, string> = {
    0: '#3b82f6',
    1: '#ef4444',
    2: '#10b981',
    3: '#f59e0b',
    4: '#8b5cf6',
    5: '#ec4899',
  };
  return colors[team] || '#6b7280';
};

export const getTerrainColor = (terrain: string): string => {
  const colors: Record<string, string> = {
    grass: '#22c55e',
    forest: '#15803d',
    mountain: '#78716c',
    water: '#0ea5e9',
    road: '#d4a574',
    sand: '#fcd34d',
    snow: '#f1f5f9',
    urban: '#64748b',
    swamp: '#365314',
  };
  return colors[terrain] || '#22c55e';
};

export const getUnitTypeColor = (unitType: string): string => {
  const colors: Record<string, string> = {
    infantry: '#22c55e',
    tank: '#f59e0b',
    artillery: '#ef4444',
    aircraft: '#3b82f6',
    ship: '#0ea5e9',
    helicopter: '#8b5cf6',
    sniper: '#64748b',
    engineer: '#10b981',
  };
  return colors[unitType] || '#6b7280';
};

export const getHealthColor = (healthPercent: number): string => {
  if (healthPercent > 0.6) return '#10b981';
  if (healthPercent > 0.3) return '#f59e0b';
  return '#ef4444';
};

export const getUnitTypeName = (unitType: string): string => {
  const names: Record<string, string> = {
    infantry: '步兵',
    tank: '坦克',
    artillery: '火炮',
    aircraft: '飞机',
    ship: '舰船',
    helicopter: '直升机',
    sniper: '狙击手',
    engineer: '工程兵',
  };
  return names[unitType] || '未知单位';
};

export const getUnitTypeIcon = (unitType: string): string => {
  const icons: Record<string, string> = {
    infantry: '⚔️',
    tank: '🛡️',
    artillery: '💥',
    aircraft: '✈️',
    ship: '🚢',
    helicopter: '🚁',
    sniper: '🎯',
    engineer: '🔧',
  };
  return icons[unitType] || '❓';
};

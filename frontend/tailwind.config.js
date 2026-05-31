/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        'game-dark': '#0a0e1a',
        'game-panel': '#141a2e',
        'game-border': '#2a3552',
        'game-primary': '#3b82f6',
        'game-secondary': '#6366f1',
        'game-accent': '#f59e0b',
        'game-success': '#10b981',
        'game-danger': '#ef4444',
        'game-warning': '#f59e0b',
        'game-text': '#e2e8f0',
        'game-text-muted': '#94a3b8',
      },
      animation: {
        'pulse-slow': 'pulse 3s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        'glow': 'glow 2s ease-in-out infinite alternate',
      },
      keyframes: {
        glow: {
          '0%': { boxShadow: '0 0 5px #3b82f6, 0 0 10px #3b82f6' },
          '100%': { boxShadow: '0 0 10px #3b82f6, 0 0 20px #3b82f6, 0 0 30px #6366f1' },
        },
      },
    },
  },
  plugins: [],
}

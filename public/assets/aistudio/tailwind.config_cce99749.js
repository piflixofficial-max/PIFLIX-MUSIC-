/** Same theme that used to sit inline in templates/index.html */
module.exports = {
  content: ['./templates/**/*.html', './*.html', './*.py'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        canvas: '#030303',
        surface: '#0a0a0a',
        elevated: '#111111',
        netflix: { red: '#E50914', hover: '#F6121D' },
        spotify: { green: '#1DB954', hover: '#1ED760' },
        subtle: '#222222'
      },
      fontFamily: {
        mono: ['"JetBrains Mono"', '"Fira Code"', 'Consolas', 'monospace'],
        sans: ['-apple-system', 'BlinkMacSystemFont', '"SF Pro Display"', 'sans-serif'],
      },
      boxShadow: {
        'neon-red': '0 0 15px rgba(229, 9, 20, 0.5), inset 0 0 10px rgba(229, 9, 20, 0.2)',
        'neon-white': '0 0 15px rgba(255, 255, 255, 0.3), inset 0 0 10px rgba(255, 255, 255, 0.1)',
        'hard': '4px 4px 0px 0px rgba(255,255,255,0.1)'
      }
    }
  },
  plugins: []
};

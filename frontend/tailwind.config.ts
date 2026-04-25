import type { Config } from 'tailwindcss'

export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        // Stitch "Pitch Velocity" tokens
        surface: {
          DEFAULT: '#0b1326',
          dim: '#0b1326',
          bright: '#31394d',
          container: '#171f33',
          'container-low': '#131b2e',
          'container-high': '#222a3d',
          'container-highest': '#2d3449',
          'container-lowest': '#060e20',
        },
        primary: {
          DEFAULT: '#00FF41',
          container: '#00ff41',
          on: '#003907',
        },
        tertiary: {
          DEFAULT: '#FFD700',
          container: '#ffda37',
        },
        secondary: {
          DEFAULT: '#b1c6f9',
          container: '#314671',
        },
        'on-surface': '#dae2fd',
        'on-surface-variant': '#b9ccb2',
        outline: '#84967e',
        error: '#ffb4ab',
      },
      fontFamily: {
        sans: ['Lexend', 'system-ui', 'sans-serif'],
        display: ['"Space Grotesk"', 'monospace'],
      },
      fontSize: {
        'display-hero': ['64px', { lineHeight: '1.1', fontWeight: '800', letterSpacing: '-0.04em' }],
        'headline-lg': ['32px', { lineHeight: '1.2', fontWeight: '700', letterSpacing: '-0.02em' }],
        'headline-md': ['24px', { lineHeight: '1.3', fontWeight: '600' }],
        'body-lg': ['18px', { lineHeight: '1.6' }],
        'body-md': ['16px', { lineHeight: '1.5' }],
        'label-caps': ['12px', { lineHeight: '1.0', fontWeight: '700', letterSpacing: '0.1em' }],
        'stat-value': ['48px', { lineHeight: '1.0', fontWeight: '700' }],
      },
      borderRadius: {
        DEFAULT: '0.5rem',
        sm: '0.25rem',
        md: '0.75rem',
        lg: '1rem',
        xl: '1.5rem',
      },
    },
  },
  plugins: [],
} satisfies Config

/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,jsx,ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        display: ['"Plus Jakarta Sans"', 'Inter', 'sans-serif'],
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
      colors: {
        ink: '#0F172A',
        slate: {
          muted: '#64748B',
        },
        tealbrand: {
          DEFAULT: '#00BFA6',
          500: '#14B8A6',
          600: '#0D9488',
        },
        skybrand: '#0EA5E9',
        midnight: '#0B1120',
        cta: '#111827',
        pastel: {
          mint: '#F0FDFA',
          sky: '#EFF6FF',
          blue: '#F0F9FF',
          lavender: '#F5F3FF',
        },
      },
      boxShadow: {
        soft: '0 2px 12px -2px rgba(15, 23, 42, 0.06), 0 1px 3px rgba(15, 23, 42, 0.04)',
        card: '0 10px 30px -10px rgba(15, 23, 42, 0.08), 0 1px 3px rgba(15, 23, 42, 0.04)',
        float: '0 20px 50px -15px rgba(15, 23, 42, 0.14)',
        tealGlow: '0 0 60px rgba(20, 184, 166, 0.35)',
      },
      keyframes: {
        'fade-in-up': {
          '0%': { opacity: '0', transform: 'translateY(10px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
      },
      animation: {
        'fade-in-up': 'fade-in-up 0.35s ease-out both',
      },
    },
  },
  plugins: [],
};

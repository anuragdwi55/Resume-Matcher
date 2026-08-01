/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        surface: {
          DEFAULT: '#f7f8fa',
          raised: '#ffffff',
          muted: '#eef1f5',
          border: '#d8dee8',
          borderStrong: '#b8c2d1',
        },
        navy: {
          950: '#0c1524',
          900: '#142033',
          800: '#1c2d45',
          700: '#2a3f5c',
          600: '#3a5272',
          500: '#4d6788',
          400: '#6b829e',
          300: '#93a5ba',
          200: '#c0cbd8',
          100: '#e2e8ef',
          50: '#f2f5f8',
        },
        accent: {
          DEFAULT: '#1b5e8a',
          hover: '#154a6d',
          soft: '#e8f1f7',
          muted: '#d0e3ef',
        },
        success: {
          DEFAULT: '#1f6b4a',
          soft: '#e8f5ef',
          text: '#145338',
        },
        warning: {
          DEFAULT: '#9a5b12',
          soft: '#f8efe3',
          text: '#7a470e',
        },
        danger: {
          DEFAULT: '#a33b3b',
          soft: '#f8eaea',
          text: '#822e2e',
        },
      },
      fontFamily: {
        sans: ['"IBM Plex Sans"', 'system-ui', 'sans-serif'],
        mono: ['"IBM Plex Mono"', 'ui-monospace', 'monospace'],
      },
      fontSize: {
        '2xs': ['0.6875rem', { lineHeight: '1rem' }],
      },
      boxShadow: {
        card: '0 1px 2px rgba(12, 21, 36, 0.06), 0 1px 3px rgba(12, 21, 36, 0.04)',
        elevated: '0 4px 16px rgba(12, 21, 36, 0.08)',
        focus: '0 0 0 3px rgba(27, 94, 138, 0.22)',
      },
      maxWidth: {
        content: '72rem',
      },
    },
  },
  plugins: [],
}

/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        foreground: 'rgb(var(--theme-foreground) / <alpha-value>)',
        canvas: 'rgb(var(--theme-canvas) / <alpha-value>)',
        surface: 'rgb(var(--theme-surface) / <alpha-value>)',
        raised: 'rgb(var(--theme-raised) / <alpha-value>)',
        popover: 'rgb(var(--theme-popover) / <alpha-value>)',
        'surface-hover': 'rgb(var(--theme-hover) / <alpha-value>)',
        input: 'rgb(var(--theme-input) / <alpha-value>)',
        inverse: 'rgb(var(--theme-inverse) / <alpha-value>)',
        'inverse-canvas': 'rgb(var(--theme-inverse-canvas) / <alpha-value>)',
        'accent-text': 'rgb(var(--theme-accent-text) / <alpha-value>)',
        'danger-text': 'rgb(var(--theme-danger-text) / <alpha-value>)',
        'warning-text': 'rgb(var(--theme-warning-text) / <alpha-value>)',
      },
    },
  },
  plugins: [],
};

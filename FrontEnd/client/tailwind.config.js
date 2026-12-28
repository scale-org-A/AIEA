/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx,js,jsx}'],
  theme: {
    extend: {
      colors: {
        surface: '#0f172a',
        'surface-alt': '#111827',
        accent: '#3b82f6',
      },
    },
  },
  plugins: [],
}

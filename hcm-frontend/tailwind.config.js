/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#f0f7ff',
          100: '#e0effe',
          200: '#bae0fd',
          300: '#7cc5fb',
          400: '#38a5f6',
          500: '#0e87ea',
          600: '#026ac8',
          700: '#0354a2',
          800: '#074885',
          900: '#0c3d6e',
          950: '#082749',
        },
        navy: {
          50: '#f5f7fa',
          100: '#eaeef4',
          200: '#cfd9e6',
          300: '#a6bad3',
          400: '#7594bc',
          500: '#5275a5',
          600: '#3f5d88',
          700: '#344c6f',
          800: '#2b3f5c',
          900: '#1b263b',
          950: '#0d131f',
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'BlinkMacSystemFont', 'Segoe UI', 'Roboto', 'sans-serif'],
      }
    },
  },
  plugins: [],
}


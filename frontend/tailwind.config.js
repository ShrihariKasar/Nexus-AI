/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        // Brand
        primary:   { DEFAULT: '#635BDB', hover: '#5248C7' },
        secondary: { DEFAULT: '#8B5CF6', hover: '#7C3AED' },
        accent:    { DEFAULT: '#38BDF8', hover: '#0EA5E9' },
        success:   '#10B981',
        warning:   '#F59E0B',
        error:     '#EF4444',
        // Dark theme surfaces
        dark: {
          bg:       '#0B1020',
          sidebar:  '#10172A',
          card:     '#151E32',
          elevated: '#1C2740',
          border:   '#29344B',
          text:     '#F1F5F9',
          muted:    '#94A3B8',
        },
        // Light theme surfaces
        light: {
          bg:       '#F8FAFC',
          sidebar:  '#FFFFFF',
          card:     '#FFFFFF',
          elevated: '#F1F5F9',
          border:   '#E2E8F0',
          text:     '#172033',
          muted:    '#64748B',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
      borderRadius: {
        card: '12px',
        lg:   '10px',
        xl:   '16px',
      },
      boxShadow: {
        card: '0 1px 3px 0 rgba(0,0,0,.18), 0 1px 2px -1px rgba(0,0,0,.18)',
        elevated: '0 4px 16px 0 rgba(0,0,0,.24)',
        glow: '0 0 24px rgba(99,91,219,.35)',
      },
    },
  },
  plugins: [],
}

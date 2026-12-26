import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // In local work the API runs separately. In Docker both share one address.
    proxy: { '/api': 'http://localhost:8080' },
  },
})

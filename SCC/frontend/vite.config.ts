import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react()],
  server: {
    // Passes /api requests on to the Spring Boot API. The browser then only talks
    // to one address, so the API does not have to allow requests from other sites.
    proxy: { '/api': 'http://127.0.0.1:8080' },
  },
  // Gives tests a simulated browser page to render into.
  test: { environment: 'jsdom' },
})

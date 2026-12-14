import { fileURLToPath, URL } from 'node:url'
import tailwindcss from '@tailwindcss/vite'
import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vitest/config'

// The backend port must match `server.port` in backend/src/main/resources/application.yml.
const backendPort = process.env.BACKEND_PORT ?? '8080'

export default defineConfig({
  plugins: [vue(), tailwindcss()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    // Everything under /api is forwarded to Spring Boot, so the browser only ever
    // talks to one origin and CORS never comes up.
    proxy: {
      '/api': {
        target: `http://localhost:${backendPort}`,
        changeOrigin: true,
      },
    },
  },
  test: {
    // happy-dom over jsdom: it sets the environment up in ~1s instead of ~17s,
    // which is most of what `make quick` costs. jsdom stays installed as a
    // one-word fallback if a component ever needs its fuller DOM.
    environment: 'happy-dom',
    include: ['src/**/*.spec.ts'],
    restoreMocks: true,
  },
})

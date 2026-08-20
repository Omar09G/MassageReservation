import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const apiTarget = env.VITE_API_PROXY_TARGET || 'http://localhost:8080'
  const port = Number(env.VITE_PORT || 3000)

  return {
    plugins: [react(), tailwindcss()],
    server: {
      port,
      proxy: {
        '/api': {
          target: apiTarget,
          changeOrigin: true,
        },
        '/v1/traces': {
          target: env.VITE_OTEL_EXPORTER_OTLP_ENDPOINT || 'http://localhost:4318',
          changeOrigin: true,
        },
      },
    },
    preview: {
      port,
    },
    build: {
      rollupOptions: {
        output: {
          manualChunks: {
            react: ['react', 'react-dom', 'react-router-dom'],
            query: ['@tanstack/react-query'],
            charts: ['recharts'],
            forms: ['react-hook-form', 'zod', '@hookform/resolvers'],
            state: ['zustand'],
            ui: ['lucide-react', 'sonner', 'date-fns', 'clsx'],
          },
        },
      },
    },
  }
})

import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Mirrors Traefik's strip-api-prefix middleware in Kubernetes:
// /api/* in the browser -> http://localhost:8080/* during local dev.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
    },
  },
});

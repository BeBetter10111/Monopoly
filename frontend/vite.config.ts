import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the Spring Boot server runs on :8080 and Vite proxies API + WebSocket calls to it.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/health': 'http://localhost:8080',
      '/ws': { target: 'ws://localhost:8080', ws: true },
    },
  },
  build: {
    outDir: 'dist',
    emptyOutDir: true,
  },
});

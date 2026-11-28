import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// En développement, les appels /api/... sont redirigés vers Spring Boot (port 8080 par défaut).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8081', changeOrigin: true },
    },
  },
});

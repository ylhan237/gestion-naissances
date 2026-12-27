import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react()],
  server: {
    // Même adresse pour le site et l'API, comme en production : pas de CORS et les cookies fonctionnent
    proxy: { '/api': process.env.API_URL ?? 'http://localhost:8080' },
  },
  test: { include: ['src/**/*.test.ts'] },
});

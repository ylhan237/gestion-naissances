import { defineConfig, devices } from '@playwright/test';

// L'API doit tourner sur le port 8080, avec une base jetable (voir README.md)
export default defineConfig({
  testDir: 'e2e',
  globalSetup: './e2e/aides.ts',
  fullyParallel: true,
  workers: 3,
  reporter: 'list',
  use: {
    // E2E_URL : tester un site déjà lancé, par exemple celui de Docker Compose
    baseURL: process.env.E2E_URL ?? 'http://localhost:4173',
    locale: 'fr-FR',
    // Certificat du cluster local, inconnu du navigateur
    ignoreHTTPSErrors: (process.env.E2E_URL ?? '').startsWith('https://localhost'),
    // Navigateur déjà installé : « msedge » sous Windows. Vide : le Chromium de Playwright
    channel: process.env.E2E_NAVIGATEUR || undefined,
    screenshot: 'only-on-failure',
  },
  webServer: process.env.E2E_URL ? undefined : { command: 'npm run build && npm run preview', url: 'http://localhost:4173', reuseExistingServer: true },
  projects: [
    { name: 'ordinateur', use: { ...devices['Desktop Chrome'], channel: process.env.E2E_NAVIGATEUR || undefined, viewport: { width: 1440, height: 900 } } },
    { name: 'telephone', use: { ...devices['Pixel 7'], channel: process.env.E2E_NAVIGATEUR || undefined, viewport: { width: 375, height: 760 } } },
  ],
});

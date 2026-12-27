import { defineConfig, devices } from '@playwright/test';

// L'API doit tourner sur le port 8080, avec une base jetable (voir README.md)
export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  workers: 3,
  reporter: 'list',
  use: {
    baseURL: 'http://localhost:4173',
    locale: 'fr-FR',
    // Navigateur déjà installé : « msedge » sous Windows. Vide : le Chromium de Playwright
    channel: process.env.E2E_NAVIGATEUR || undefined,
    screenshot: 'only-on-failure',
  },
  webServer: { command: 'npm run build && npm run preview', url: 'http://localhost:4173', reuseExistingServer: true },
  projects: [
    { name: 'ordinateur', use: { ...devices['Desktop Chrome'], channel: process.env.E2E_NAVIGATEUR || undefined, viewport: { width: 1440, height: 900 } } },
    { name: 'telephone', use: { ...devices['Pixel 7'], channel: process.env.E2E_NAVIGATEUR || undefined, viewport: { width: 375, height: 760 } } },
  ],
});

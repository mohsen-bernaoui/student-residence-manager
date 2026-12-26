import { defineConfig, devices } from '@playwright/test';

// Runs against the Docker Compose stack: `docker compose up --build` first.
export default defineConfig({
  testDir: './tests',
  timeout: 120_000,
  // The tests share one database, so they run one at a time.
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: process.env['BASE_URL'] ?? 'http://localhost:4500',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
});

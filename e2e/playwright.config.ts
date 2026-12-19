import { defineConfig } from '@playwright/test'

/** Runs against an already started stack: API on :8080 and the Vite dev server on :5173 (see .github/workflows/ci.yml). */
export default defineConfig({
  testDir: './tests',
  timeout: 60_000,
  workers: 1,
  reporter: [['list']],
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5173',
    locale: 'en-US',
    launchOptions: process.env.E2E_CHROMIUM ? { executablePath: process.env.E2E_CHROMIUM } : {},
  },
})

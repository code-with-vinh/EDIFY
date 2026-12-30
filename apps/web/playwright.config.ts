import { defineConfig, devices } from "@playwright/test";

const baseURL = process.env.E2E_BASE_URL ?? "http://localhost:3000";

/**
 * Playwright E2E config.
 *
 * Prerequisites to run locally:
 *   1. Database:  docker compose up -d
 *   2. Backend:   cd apps/api && ./mvnw spring-boot:run   (https://api.edify.io.vn)
 *   3. Frontend:  cd apps/web && npm run dev               (http://localhost:3000)
 *   4. Browsers:  npx playwright install
 * Then:           npm run test:e2e
 *
 * Set E2E_BASE_URL to point at a different running instance.
 */
export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: process.env.CI ? "github" : "list",
  use: {
    baseURL,
    trace: "on-first-retry",
    screenshot: "only-on-failure",
  },
  projects: [
    { name: "chromium", use: { ...devices["Desktop Chrome"] } },
    { name: "mobile", use: { ...devices["Pixel 7"] } },
  ],
});

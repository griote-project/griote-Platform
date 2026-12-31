import { defineConfig, devices } from "@playwright/test"

const baseURL = process.env.E2E_BASE_URL ?? "http://localhost:5173"
const isCI = Boolean(process.env.CI)
const realBackend = process.env.E2E_REAL_BACKEND === "1"
// Use Playwright's bundled Chromium in CI; keep the system Chrome locally.
const browserChannel = isCI ? {} : { channel: "chrome" as const }

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: false,
  workers: 1,
  retries: isCI ? 1 : 0,
  reporter: isCI ? [["list"], ["html", { open: "never" }]] : [["list"]],
  use: { baseURL, trace: "retain-on-failure", locale: "fr-FR" },
  webServer:
    isCI && !realBackend
      ? {
          command: "VITE_MOCK_API=1 VITE_API_BASE_URL=/api pnpm dev --host 127.0.0.1 --port 5173",
          url: baseURL,
          reuseExistingServer: false,
          timeout: 60_000,
        }
      : undefined,
  projects: [
    { name: "mobile", use: { ...devices["Pixel 7"], ...browserChannel } },
    { name: "desktop", use: { ...devices["Desktop Chrome"], ...browserChannel } },
  ],
})

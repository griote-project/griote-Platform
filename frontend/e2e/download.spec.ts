import { expect, test } from "@playwright/test"

import { PASSWORD } from "./helpers"

// Runs against the demonstration API (VITE_MOCK_API=1).
test.describe("downloading a thesis", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  test("a visitor signs in from a thesis, reads it and saves the file", async ({ page }) => {
    await page.goto("/depots/1")
    await page.getByRole("link", { name: "Se connecter pour lire" }).click()
    await page.getByLabel("Adresse e-mail").fill("membre@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill(PASSWORD)
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await expect(page).toHaveURL(/\/depots\/[a-z][a-z0-9-]+\/lire$/)
    await page.getByRole("link", { name: "Revenir à la présentation" }).click()

    const download = page.waitForEvent("download")
    await page.getByRole("button", { name: "Télécharger le mémoire" }).click()
    const file = await download
    expect(file.suggestedFilename()).toBe("memoire.pdf")
    expect(await file.failure()).toBeNull()
    await expect(page).toHaveURL(/\/depots\/[a-z][a-z0-9-]+$/)
  })
})

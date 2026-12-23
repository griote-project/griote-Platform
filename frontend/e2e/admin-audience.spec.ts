import { expect, test } from "@playwright/test"

import { expectNoHorizontalScroll } from "./helpers"

// Runs against the demonstration API (VITE_MOCK_API=1).
test.describe("audience page of the back office", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  test("says who comes, from where and when, with its definitions, and fits a phone", async ({ page }) => {
    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill("admin@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill("Griote-Test-2026!")
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await page.waitForURL(/admin|interface|mon-compte/)

    await page.goto("/admin/audience")
    await expect(page.getByText("est une personne comptée une seule fois")).toBeVisible()
    for (const title of ["Visiteurs", "Lectures", "Téléchargements", "Inscriptions"]) {
      await expect(page.getByText(title, { exact: true }).first()).toBeVisible()
    }
    await expect(page.getByRole("heading", { name: "Fréquentation" })).toBeVisible()
    await expect(page.getByRole("heading", { name: "D'où viennent-ils ?" })).toBeVisible()
    await expect(page.getByText("des visiteurs sont en Afrique")).toBeVisible()
    await expect(page.getByRole("heading", { name: "Quand viennent-ils ?" })).toBeVisible()
    await expect(page.getByText("en heure de Douala")).toBeVisible()
    await page.waitForTimeout(1200)
    await expectNoHorizontalScroll(page)
  })
})

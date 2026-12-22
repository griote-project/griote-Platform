import { expect, test } from "@playwright/test"

// Runs against the demonstration API (VITE_MOCK_API=1).
test.describe("institutions in the back office", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  test("an admin finds the list of schools and adds one", async ({ page }) => {
    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill("admin@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill("Griote-Test-2026!")
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await page.waitForURL(/admin|interface|mon-compte/)

    await page.goto("/admin/institutions")
    await expect(page.getByRole("heading", { name: "Établissements" })).toBeVisible()
    await expect(page.getByText("Université de Yaoundé I")).toBeVisible()

    await page.getByRole("button", { name: /Nouvel établissement/ }).first().click()
    await page.getByLabel("Nom", { exact: true }).fill("Université de Garoua")
    await page.getByLabel("Sigle").fill("UG")
    await page.getByRole("button", { name: "Créer", exact: true }).click()
    await expect(page.getByText("Université de Garoua")).toBeVisible()
  })
})

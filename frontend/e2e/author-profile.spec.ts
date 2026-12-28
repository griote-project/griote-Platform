import { expect, test } from "@playwright/test"

import { PASSWORD } from "./helpers"

// Runs against the demonstration API (VITE_MOCK_API=1).
test.describe("the page of an author", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  test("a reader opens the author from the end of a thesis, signs in and writes to them", async ({ page }) => {
    await page.goto("/depots/2")
    await page.getByRole("link", { name: /Voir le profil/ }).click()
    await expect(page).toHaveURL(/\/auteurs\/3$/)
    await expect(page.getByRole("heading", { level: 1 })).toContainText("Fatou Ndiaye")
    await expect(page.getByRole("heading", { level: 1 }).getByRole("img", { name: /A publié/ })).toBeVisible()

    await page.getByRole("link", { name: "Se connecter pour écrire" }).click()
    await page.getByLabel("Adresse e-mail").fill("membre@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill(PASSWORD)
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await expect(page).toHaveURL(/\/auteurs\/3$/)

    await page.getByLabel("Votre message").fill("Bonjour, votre travail m'intéresse.")
    await page.getByRole("button", { name: "Envoyer" }).click()
    await expect(page.getByRole("status").filter({ hasText: "Message envoyé" })).toBeVisible()
  })

  test("a member shows their address, then hides it", async ({ page }) => {
    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill("membre@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill(PASSWORD)
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await expect(page).toHaveURL(/mon-compte/)

    await page.goto("/mon-compte?onglet=profil")
    const visible = page.getByRole("switch", { name: "Montrer mon adresse e-mail à tous" })
    await expect(visible).not.toBeChecked()
    await visible.click()
    await expect(visible).toBeChecked()
    await expect(visible).toBeEnabled()
    await page.reload()
    await expect(visible).toBeChecked()
    await visible.click()
    await expect(visible).toBeEnabled()
    await expect(visible).not.toBeChecked()
  })
})

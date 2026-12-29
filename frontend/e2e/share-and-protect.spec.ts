import { expect, test, type Page } from "@playwright/test"

import { PASSWORD } from "./helpers"

async function signIn(page: Page, email: string) {
  await page.goto("/connexion")
  await page.getByLabel("Adresse e-mail").fill(email)
  await page.locator('input[autocomplete="current-password"]').fill(PASSWORD)
  await page.getByRole("button", { name: /Se connecter/ }).click()
  await expect(page).not.toHaveURL(/connexion/)
}

// Runs against the demonstration API (VITE_MOCK_API=1).
test.describe("sharing and protecting a thesis", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  test("a link by number opens the work under the words of its title, and sharing shows the preview and that link", async ({ page }) => {
    await page.goto("/depots/3")
    await expect(page).toHaveURL(/\/depots\/[a-z][a-z0-9-]+$/)
    const address = page.url()

    await page.getByRole("button", { name: "Partager", exact: true }).click()
    const dialog = page.getByRole("dialog")
    await expect(dialog.getByRole("img", { name: /^Aperçu/ })).toBeVisible()
    await expect(dialog.getByLabel("Lien")).toHaveValue(address)
    await expect(dialog.getByRole("link", { name: "WhatsApp" })).toHaveAttribute("href", new RegExp(encodeURIComponent(address)))
  })

  test("sharing from a card does not open the work", async ({ page }) => {
    await page.goto("/depots")
    await page.getByRole("button", { name: /^Partager / }).first().click()
    await expect(page.getByRole("dialog")).toBeVisible()
    await expect(page).toHaveURL(/\/depots$/)
  })

  test("an author forbids downloads from their space; another reader sees the pages but gets no file", async ({ page, request }) => {
    await signIn(page, "membre@exemple.org")
    await page.goto("/mon-compte?onglet=memoires")
    const choice = page.getByRole("switch", { name: /Autoriser le téléchargement/ }).first()
    await choice.click()
    await expect(choice).not.toBeChecked()
    await choice.click()
    await expect(choice).toBeChecked()

    // The fifth work belongs to someone else, who forbids downloads.
    await request.patch("/api/depots/5/downloadable", { data: { downloadable: false } })
    await page.goto("/depots/5")
    await expect(page.getByRole("link", { name: "Contacter l'auteur" })).toBeVisible()
    await expect(page.getByRole("button", { name: /Télécharger/ })).toHaveCount(0)
    await page.getByRole("link", { name: "Lire en ligne" }).click()
    const first = page.getByRole("img", { name: "Page 1", exact: true })
    await expect.poll(() => first.evaluate((canvas: HTMLCanvasElement) => canvas.width)).toBe(620)

    await page.evaluate(() => window.dispatchEvent(new Event("blur")))
    await expect(page.getByText("Lecture masquée")).toBeVisible()
    await page.getByText("Lecture masquée").click()
    await expect(page.getByText("Lecture masquée")).toHaveCount(0)
    await request.patch("/api/depots/5/downloadable", { data: { downloadable: true } })
  })
})

import { expect, test } from "@playwright/test"

import { PASSWORD } from "./helpers"

// Runs against the demonstration API (VITE_MOCK_API=1).
test.describe("reading a thesis", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  test("a visitor finds a thesis by its reading count, signs in and lands in the reader", async ({ page }) => {
    await page.goto("/depots")
    const card = page.getByRole("article").filter({ hasText: /Architecture en microservices/ })
    await expect(card).toContainText(/consultation/)
    await card.getByRole("link").click()
    await expect(page).toHaveURL(/\/depots\/architecture-en-microservices[a-z0-9-]*$/)

    await page.getByRole("link", { name: "Se connecter pour lire" }).click()
    await page.getByLabel("Adresse e-mail").fill("membre@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill(PASSWORD)
    await page.getByRole("button", { name: /Se connecter/ }).click()

    await expect(page).toHaveURL(/\/depots\/architecture-en-microservices[a-z0-9-]*\/lire$/)
    const first = page.getByRole("img", { name: "Page 1" })
    await expect(first).toBeVisible()
    // The page is really drawn: a canvas starts at 300 pixels, and is blank until then.
    await expect
      .poll(() => first.evaluate((canvas: HTMLCanvasElement) => {
        const pixels = canvas.width ? canvas.getContext("2d")!.getImageData(0, 0, canvas.width, canvas.height).data : []
        return pixels.some((value, index) => index % 4 === 0 && value < 100 && pixels[index + 3] > 0)
      }))
      .toBe(true)

    await page.getByRole("link", { name: "Revenir à la présentation" }).click()
    await expect(page.getByRole("button", { name: "Télécharger le mémoire" })).toHaveCount(1)
    await expect(page.getByRole("heading", { name: "Annexes" })).toBeVisible()
    // The work itself is not offered a second time among its annexes.
    await expect(page.getByRole("button", { name: /^Télécharger Architecture/ })).toHaveCount(0)
  })
})

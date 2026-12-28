import { expect, test } from "@playwright/test"

import { expectNoHorizontalScroll } from "./helpers"

const PAGES = [
  "/",
  "/depots",
  "/publications",
  "/articles",
  "/annonces",
  "/a-propos",
  "/cgu",
  "/confidentialite",
  "/securite",
  "/mentions-legales",
  "/connexion",
  "/inscription",
  "/mot-de-passe-oublie",
  "/reset-password?token=abc",
  "/verify-email?token=abc",
  "/verify-email",
]

test.describe("phone layout", () => {
  test.skip(({ isMobile }) => !isMobile, "phone viewport only")

  for (const path of PAGES) {
    test(`${path} does not scroll sideways`, async ({ page }) => {
      await page.goto(path)
      await page.waitForLoadState("networkidle")
      await expect(page.locator("h1").first()).toBeVisible()
      await expectNoHorizontalScroll(page)
    })
  }

  test("the email-link page sits in the auth layout with a margin around its text", async ({ page }) => {
    await page.goto("/verify-email")
    const heading = page.getByRole("heading", { name: "Lien invalide" })
    await expect(heading).toBeVisible()
    const box = await heading.boundingBox()
    expect(box?.x ?? 0).toBeGreaterThanOrEqual(16)
  })
})

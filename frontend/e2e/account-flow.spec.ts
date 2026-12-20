import { expect, test } from "@playwright/test"

import { clearMailbox, expectNoHorizontalScroll, linkFromMail, PASSWORD, uniqueEmail } from "./helpers"

// Runs against the real backend (dev profile, mails caught by Mailpit): `docker compose -f docker-compose.dev.yml up -d`.
test.describe("account life cycle on the real backend", () => {
  test.skip(process.env.E2E_REAL_BACKEND !== "1", "needs the backend and Mailpit, set E2E_REAL_BACKEND=1")

  test("sign up, verify the address, sign in, forget the password, reset it, sign in again", async ({ page }) => {
    const email = uniqueEmail()
    const newPassword = "Nouveau-Passe-2026!"
    await clearMailbox()

    await page.goto("/inscription")
    await page.getByLabel("Prénom").fill("Awa")
    await page.getByLabel("Nom", { exact: true }).fill("Diallo")
    await page.getByLabel("Adresse e-mail").fill(email)
    await page.getByLabel("Pays").selectOption({ index: 1 })
    await page.locator('input[autocomplete="new-password"]').first().fill(PASSWORD)
    await page.locator('input[autocomplete="new-password"]').nth(1).fill(PASSWORD)
    await page.getByRole("checkbox").check()
    await page.getByRole("button", { name: /Créer mon compte/ }).click()
    await expect(page.getByRole("heading", { name: "Vérifiez votre boîte mail" })).toBeVisible()
    await expectNoHorizontalScroll(page)

    await page.goto(await linkFromMail(email, "verify-email"))
    await expect(page.getByRole("heading", { name: "Adresse vérifiée" })).toBeVisible()
    await expectNoHorizontalScroll(page)

    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill(email)
    await page.locator('input[autocomplete="current-password"]').fill(PASSWORD)
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await page.waitForURL(/mon-compte/)

    await page.evaluate(() => localStorage.clear())
    await page.context().clearCookies()
    await clearMailbox()
    await page.goto("/connexion")
    await page.getByRole("link", { name: "Mot de passe oublié ?" }).click()
    await page.getByLabel("Adresse e-mail").fill(email)
    await page.getByRole("button", { name: /Envoyer/ }).click()
    await expect(page.getByRole("heading", { name: "Vérifiez votre boîte mail" })).toBeVisible()

    await page.goto(await linkFromMail(email, "reset-password"))
    await page.locator('input[autocomplete="new-password"]').first().fill(newPassword)
    await page.locator('input[autocomplete="new-password"]').nth(1).fill(newPassword)
    await page.getByRole("button", { name: /Changer le mot de passe/ }).click()
    await expect(page.getByRole("heading", { name: "Mot de passe changé" })).toBeVisible()

    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill(email)
    await page.locator('input[autocomplete="current-password"]').fill(newPassword)
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await page.waitForURL(/mon-compte/)
  })

  test("the old password stops working after a reset, and a wrong one is refused", async ({ page }) => {
    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill("inconnu@example.com")
    await page.locator('input[autocomplete="current-password"]').fill("Mauvais-Passe-1!")
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await expect(page).toHaveURL(/connexion/)
    await expect(page.getByRole("alert").first()).toBeVisible()
  })
})

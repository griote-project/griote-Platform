import { expect, test, type Page } from "@playwright/test"

import { expectNoHorizontalScroll } from "./helpers"

// Runs against the demonstration API (VITE_MOCK_API=1): the journey of a member who files a thesis.
test.describe("thesis submission", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  async function signIn(page: Page) {
    await page.goto("/connexion")
    await page.getByLabel("Adresse e-mail").fill("aminata.diallo@exemple.org")
    await page.locator('input[autocomplete="current-password"]').fill("Griote-Test-2026!")
    await page.getByRole("button", { name: /Se connecter/ }).click()
    await page.waitForURL(/mon-compte/)
  }

  const next = (page: Page) => page.getByRole("button", { name: /Continuer|Passer cette étape/ }).click()

  test("every required field is starred, and an empty first step says what is missing", async ({ page }) => {
    await signIn(page)
    await page.goto("/mon-compte/depot-creation")
    for (const label of ["Titre", "Résumé", "Domaine"]) {
      await expect(page.locator("label", { hasText: label }).first().getByText("*")).toBeVisible()
    }
    await next(page)
    await expect(page.getByText("Donnez un titre à votre mémoire.")).toBeVisible()
    await expect(page.getByText("Choisissez un domaine, ou ajoutez le vôtre.")).toBeVisible()
  })

  test("a member files a thesis with a new field, a new keyword and a new school, and no proofs", async ({ page }) => {
    await signIn(page)
    await page.goto("/mon-compte/depot-creation")

    await page.getByLabel("Titre").fill("Détection d'intrusions par apprentissage profond")
    await page.getByLabel("Résumé").fill("Une étude de la détection d'intrusions sur les réseaux d'entreprise.")

    await page.getByRole("combobox", { name: /Domaine/ }).click()
    await page.getByPlaceholder("Chercher un domaine").fill("Informatique quantique")
    await page.getByRole("option", { name: /Ajouter le domaine « Informatique quantique »/ }).click()
    await expect(page.getByRole("combobox", { name: /Domaine/ })).toContainText("Informatique quantique")

    await page.getByLabel("Ajouter un mot-clé").fill("Réseaux de neurones")
    await page.getByRole("button", { name: "Ajouter", exact: true }).click()
    await expect(page.getByRole("list", { name: "Mots-clés choisis" })).toContainText("Réseaux de neurones")
    await expectNoHorizontalScroll(page)
    await next(page)

    await page.getByRole("combobox", { name: /Établissement/ }).click()
    await page.getByPlaceholder(/Chercher/).fill("Institut Supérieur de Bafoussam")
    await page.getByRole("option", { name: /Ajouter l'établissement/ }).click()
    await page.getByRole("button", { name: "Privé" }).click()
    await expect(page.getByRole("combobox", { name: /Établissement/ })).toContainText("Institut Supérieur de Bafoussam")
    await page.getByLabel("Année de soutenance").fill("2024")
    await expect(page.getByLabel("Langue")).toHaveValue("Français")
    await page.getByLabel("Langue").selectOption("Anglais")
    await expectNoHorizontalScroll(page)
    await next(page)

    // Nothing is sent yet: the step refuses to go on, next to the field.
    await next(page)
    await expect(page.getByText("Le texte intégral au format PDF est obligatoire.")).toBeVisible()
    await page.locator('input[type="file"][accept*="pdf"]').setInputFiles({ name: "memoire.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4 test") })
    await expect(page.getByRole("list", { name: "Fichiers ajoutés" })).toContainText("Ajouté")
    await expectNoHorizontalScroll(page)
    await next(page)

    await expect(page.getByText("Facultatif").first()).toBeVisible()
    await page.getByRole("button", { name: "Passer cette étape" }).click()

    await expect(page.getByRole("heading", { name: "Tout est prêt" })).toBeVisible()
    await expect(page.getByText("Informatique quantique")).toBeVisible()
    await expect(page.getByText("Aucun pour l'instant")).toBeVisible()
    await expect(page.getByRole("button", { name: "Envoyer pour vérification" })).toBeEnabled()
  })
})

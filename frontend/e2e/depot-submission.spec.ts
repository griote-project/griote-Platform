import { writeFileSync } from "node:fs"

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
    await page.goto("/mon-compte/depot-creation?type=memoire")
    for (const label of ["Titre", "Résumé", "Domaine"]) {
      await expect(page.locator("label", { hasText: label }).first().getByText("*")).toBeVisible()
    }
    await next(page)
    await expect(page.getByText("Donnez un titre à votre mémoire.")).toBeVisible()
    await expect(page.getByText("Choisissez un domaine, ou ajoutez le vôtre.")).toBeVisible()
  })

  test("a member files a thesis with a new field, a new keyword and a new school, and no proofs", async ({ page }, testInfo) => {
    // Both mobile and desktop share the same in-memory mock server, so use unique names per run.
    const suffix = `${testInfo.project.name} ${Date.now().toString(36)}`
    const field = `Informatique quantique ${suffix}`
    const keyword = `Réseaux de neurones ${suffix}`
    const school = `Institut Supérieur de Bafoussam ${suffix}`

    await signIn(page)
    await page.goto("/mon-compte/depot-creation?type=memoire")

    await page.getByLabel("Titre").fill("Détection d'intrusions par apprentissage profond")
    await page.getByLabel("Résumé").fill("Une étude de la détection d'intrusions sur les réseaux d'entreprise.")

    await page.getByRole("combobox", { name: /Domaine/ }).click()
    await page.getByPlaceholder("Chercher un domaine").fill(field)
    await page.getByRole("option", { name: `Ajouter le domaine « ${field} »` }).click()
    await expect(page.getByRole("combobox", { name: /Domaine/ })).toContainText(field)

    await page.getByLabel("Ajouter un mot-clé").fill(keyword)
    await page.getByRole("button", { name: "Ajouter", exact: true }).click()
    await expect(page.getByRole("list", { name: "Mots-clés choisis" })).toContainText(keyword)
    await expectNoHorizontalScroll(page)
    await next(page)

    await page.getByRole("combobox", { name: /Établissement/ }).click()
    await page.getByPlaceholder(/Chercher/).fill(school)
    await page.getByRole("option", { name: /Ajouter l'établissement/ }).click()
    await page.getByRole("button", { name: "Privé" }).click()
    await expect(page.getByRole("combobox", { name: /Établissement/ })).toContainText(school)
    await page.getByLabel("Année de soutenance").fill("2024")
    await expect(page.getByLabel("Langue")).toHaveValue("Français")
    await page.getByLabel("Langue").selectOption("Anglais")
    await page.getByLabel("E-mail de l'encadreur").fill("pas une adresse")
    await next(page)
    await expect(page.getByText("Cette adresse e-mail n'est pas valide.")).toBeVisible()
    await page.getByLabel("E-mail de l'encadreur").fill("prof@univ.cm")
    await expectNoHorizontalScroll(page)
    await next(page)

    // Nothing is sent yet: the step refuses to go on, next to the field.
    await next(page)
    await expect(page.getByText("Le texte intégral au format PDF est obligatoire.")).toBeVisible()
    await page.locator('input[type="file"][accept*="pdf"]').setInputFiles({ name: "memoire.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4 test") })
    await expect(page.getByRole("list", { name: "Fichiers ajoutés" })).toContainText("Mémoire · ")
    await expectNoHorizontalScroll(page)
    await next(page)

    await expect(page.getByText("Facultatif").first()).toBeVisible()
    await page.getByRole("button", { name: "Passer cette étape" }).click()

    await expect(page.getByRole("heading", { name: "Tout est prêt" })).toBeVisible()
    await expect(page.getByText(field)).toBeVisible()
    await expect(page.getByText("Aucun pour l'instant")).toBeVisible()

    // Nothing leaves without the declaration of rights and of the supervisor's agreement.
    const send = page.getByRole("button", { name: "Envoyer pour vérification" })
    await send.click()
    await expect(page.getByText("Cochez cette case pour envoyer votre travail.")).toBeInViewport()
    await expectNoHorizontalScroll(page)
    await page.getByRole("checkbox", { name: /l'accord de mon encadreur/ }).check()
    await send.click()
    await page.waitForURL(/mon-compte\?onglet=memoires/)
    await expect(page.getByText("Détection d'intrusions par apprentissage profond")).toBeVisible()
  })

  test("the member chooses what to file, and a publication asks for a research unit instead of a school", async ({ page }) => {
    await signIn(page)
    await page.goto("/mon-compte/depot-creation")
    await expect(page.getByRole("heading", { name: "Que souhaitez-vous déposer ?" })).toBeVisible()
    await page.getByRole("button", { name: /Une publication de recherche/ }).click()
    await expect(page.getByRole("heading", { name: "Déposer une publication" })).toBeVisible()

    await page.getByLabel("Titre").fill("Réseaux de capteurs à faible énergie")
    await page.getByLabel("Résumé").fill("Une architecture pour des capteurs sans batterie.")
    await page.getByRole("combobox", { name: /Domaine/ }).click()
    await page.getByRole("option").first().click()
    await next(page)

    await expect(page.getByText("Les détails")).toBeVisible()
    await next(page)
    await expect(page.getByText("Indiquez votre laboratoire, centre ou institut de recherche.")).toBeVisible()
    await page.getByLabel("Unité de recherche").fill("Laboratoire de systèmes embarqués")
    await page.getByLabel("Année de publication").fill("2024")
    await page.getByLabel("DOI").fill("pas un doi")
    await next(page)
    await expect(page.getByText("Ce DOI n'est pas valide.")).toBeVisible()
    await page.getByLabel("DOI").fill("https://doi.org/10.1000/xyz123")
    await next(page)

    await page.locator('input[type="file"][accept*="pdf"]').setInputFiles({ name: "papier.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.4 test") })
    await expect(page.getByRole("list", { name: "Fichiers ajoutés" })).toContainText("Article · ")
    await next(page)

    // No proofs step for a publication: the next screen is the sending.
    await expect(page.getByRole("heading", { name: "Tout est prêt" })).toBeVisible()
    await expect(page.getByText("Laboratoire de systèmes embarqués")).toBeVisible()
    await expectNoHorizontalScroll(page)
  })

  test("a file that is not a PDF or is too large is refused with its reason, a PDF without a type is accepted", async ({ page }, testInfo) => {
    await signIn(page)
    await page.goto("/mon-compte/depot-creation?type=memoire")
    await page.getByLabel("Titre").fill("Un mémoire")
    await page.getByLabel("Résumé").fill("Un résumé.")
    await page.getByRole("combobox", { name: /Domaine/ }).click()
    await page.getByRole("option").first().click()
    await next(page)
    await page.getByRole("combobox", { name: /Établissement/ }).click()
    await page.locator("[cmdk-item]").first().click()
    await page.getByLabel("Année de soutenance").fill("2024")
    await next(page)

    const input = page.locator('input[type="file"][accept*="pdf"]')
    await input.setInputFiles({ name: "notes.docx", mimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document", buffer: Buffer.from("x") })
    await expect(page.getByText("Seuls les fichiers PDF sont acceptés")).toBeVisible()

    const huge = testInfo.outputPath("enorme.pdf")
    writeFileSync(huge, Buffer.alloc(51 * 1024 * 1024))
    await input.setInputFiles(huge)
    await expect(page.getByText("« enorme.pdf » est trop volumineux : 50 Mo au maximum.")).toBeVisible()

    await input.setInputFiles({ name: "memoire-sans-type.pdf", mimeType: "", buffer: Buffer.from("%PDF-1.4 test") })
    await expect(page.getByRole("list", { name: "Fichiers ajoutés" })).toContainText("Mémoire · ")
  })
})

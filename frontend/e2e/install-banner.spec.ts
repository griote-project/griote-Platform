import { expect, test, type Page } from "@playwright/test"

// The banner waits 20 seconds before it shows, and a faked clock freezes its animations: these tests wait for real.
const SHOWS_AFTER = 22_000

const bannerOf = (page: Page) => page.getByRole("dialog", { name: "Installer l'application" })
const stored = (page: Page, key: string) => page.evaluate((name) => localStorage.getItem(name), key)

/** What Chrome on Android sends when the site is installable. */
async function offerInstall(page: Page) {
  await page.evaluate(() => {
    const event = new Event("beforeinstallprompt", { cancelable: true }) as Event & { prompt: () => Promise<void>; userChoice: Promise<{ outcome: string }> }
    const counter = window as unknown as { __prompted: number }
    counter.__prompted = 0
    event.prompt = async () => {
      counter.__prompted += 1
    }
    event.userChoice = Promise.resolve({ outcome: "accepted" })
    window.dispatchEvent(event)
  })
}

async function arrive(page: Page) {
  await page.goto("/")
  await page.waitForLoadState("networkidle")
  await offerInstall(page)
}

test.describe("install banner", () => {
  test.skip(({ isMobile }) => !isMobile, "phone viewport only")
  test.setTimeout(90_000)

  test("appears after a while and installs with one tap", async ({ page }) => {
    await arrive(page)
    await expect(bannerOf(page)).toBeHidden()
    await expect(bannerOf(page)).toBeVisible({ timeout: SHOWS_AFTER + 8_000 })

    await bannerOf(page).getByRole("button", { name: "Installer l'application" }).click()
    expect(await page.evaluate(() => (window as unknown as { __prompted: number }).__prompted)).toBe(1)
    await expect(bannerOf(page)).toBeHidden()
    expect(await stored(page, "griote.install.done")).toBe("1")
  })

  test("stays away for two weeks after Plus tard", async ({ page }) => {
    await arrive(page)
    await expect(bannerOf(page)).toBeVisible({ timeout: SHOWS_AFTER + 8_000 })
    await bannerOf(page).getByRole("button", { name: "Plus tard" }).first().click()
    await expect(bannerOf(page)).toBeHidden()
    const until = Number(await stored(page, "griote.install.snoozedUntil"))
    expect(until).toBeGreaterThan(Date.now() + 13 * 86_400_000)

    await page.reload()
    await offerInstall(page)
    await page.waitForTimeout(SHOWS_AFTER)
    await expect(bannerOf(page)).toBeHidden()
  })

  test("is not offered once the app runs installed", async ({ page }) => {
    await page.addInitScript(() => {
      const original = window.matchMedia.bind(window)
      window.matchMedia = (query: string) => (query.includes("display-mode: standalone") ? ({ ...original("all"), matches: true, media: query } as MediaQueryList) : original(query))
    })
    await arrive(page)
    await page.waitForTimeout(SHOWS_AFTER)
    await expect(bannerOf(page)).toBeHidden()
  })

  test("the web manifest, its icons and the worker are served", async ({ request }) => {
    const manifest = await request.get("/manifest.webmanifest")
    expect(manifest.ok()).toBe(true)
    const body = await manifest.json()
    expect(body.display).toBe("standalone")
    for (const icon of body.icons) expect((await request.get(icon.src)).ok(), icon.src).toBe(true)
    expect((await request.get("/sw.js")).ok()).toBe(true)
  })
})

test.describe("install banner on iPhone Safari", () => {
  test.skip(({ isMobile }) => !isMobile, "phone viewport only")
  test.setTimeout(60_000)
  test.use({ userAgent: "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1" })

  test("explains Share then Add to Home Screen", async ({ page }) => {
    await page.goto("/")
    await expect(bannerOf(page)).toBeVisible({ timeout: SHOWS_AFTER + 8_000 })
    await bannerOf(page).getByRole("button", { name: "Installer l'application" }).click()
    await expect(bannerOf(page).getByText("Sur l'écran d'accueil")).toBeVisible()
  })
})

import { expect, test, type Page } from "@playwright/test"

// Runs against the demonstration API (VITE_MOCK_API=1); the refresh route is played by the test.
test.describe("staying signed in", () => {
  test.skip(process.env.E2E_REAL_BACKEND === "1", "written for the demonstration API")

  const b64 = (value: object) => Buffer.from(JSON.stringify(value)).toString("base64url")
  const jwt = (expiresInSeconds: number) => `${b64({ alg: "HS256" })}.${b64({ sub: "2", exp: Math.floor(Date.now() / 1000) + expiresInSeconds })}.sig`
  const member = { user_id: 2, first_name: "Kwame", last_name: "Mensah", email: "kwame.mensah@exemple.org", role: "AUTHOR" }

  async function withExpiredSession(page: Page) {
    const expired = jwt(-600)
    await page.addInitScript(([token, user]) => {
      localStorage.setItem("accessToken", token)
      localStorage.setItem("user", user)
    }, [expired, JSON.stringify(member)])
    return expired
  }

  test("an expired token is renewed once, however many requests wait for it, and is never sent to the API", async ({ page }) => {
    const expired = await withExpiredSession(page)
    const fresh = jwt(3600)
    let refreshes = 0
    const sentWithExpired: string[] = []
    page.on("request", (request) => {
      if (request.url().includes("/api/") && request.headers()["authorization"] === `Bearer ${expired}`) sentWithExpired.push(request.url())
    })
    await page.route("**/api/auth/refresh", async (route) => {
      refreshes += 1
      await new Promise((resolve) => setTimeout(resolve, 400))
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify({ accessToken: fresh, user: member }) })
    })

    await page.goto("/depots")
    await expect(page.locator("h1").first()).toBeVisible()
    await page.waitForLoadState("networkidle")

    expect(refreshes).toBe(1)
    expect(sentWithExpired).toEqual([])
    expect(await page.evaluate(() => localStorage.getItem("accessToken"))).toBe(fresh)
    expect(await page.evaluate(() => localStorage.getItem("user"))).not.toBeNull()
  })

  test("a lost connection during the renewal keeps the member signed in", async ({ page }) => {
    await withExpiredSession(page)
    await page.route("**/api/auth/refresh", (route) => route.abort("connectionfailed"))

    await page.goto("/depots")
    await page.waitForLoadState("networkidle")

    expect(await page.evaluate(() => localStorage.getItem("user"))).not.toBeNull()
    await expect(page.getByRole("link", { name: "Mon espace" }).or(page.getByRole("button", { name: "Mon compte" })).first()).toBeVisible()
  })

  test("a refusal of the refresh cookie ends the session and the screens let go of the member", async ({ page }) => {
    await withExpiredSession(page)
    await page.route("**/api/auth/refresh", (route) =>
      route.fulfill({ status: 401, contentType: "application/json", body: JSON.stringify({ code: "UNAUTHENTICATED", message: "Votre session a expiré, reconnectez-vous." }) }),
    )

    await page.goto("/depots")
    await page.waitForLoadState("networkidle")

    expect(await page.evaluate(() => localStorage.getItem("accessToken"))).toBeNull()
    expect(await page.evaluate(() => localStorage.getItem("user"))).toBeNull()
    await expect(page.getByRole("link", { name: /Connexion|Se connecter/ }).first()).toBeVisible()
  })
})

import { expect, type Page } from "@playwright/test"

const MAILPIT = process.env.E2E_MAILPIT_URL ?? "http://localhost:8025"

interface MailSummary {
  ID: string
  To: { Address: string }[]
  Subject: string
}

/** Waits for the newest message sent to `address` and returns the first link of its body that contains `fragment`. */
export async function linkFromMail(address: string, fragment: string): Promise<string> {
  let link = ""
  await expect
    .poll(
      async () => {
        const list = (await (await fetch(`${MAILPIT}/api/v1/messages`)).json()) as { messages: MailSummary[] }
        const mail = list.messages.find((message) => message.To.some((to) => to.Address === address))
        if (!mail) return ""
        const body = (await (await fetch(`${MAILPIT}/api/v1/message/${mail.ID}`)).json()) as { HTML: string; Text: string }
        const match = `${body.HTML} ${body.Text}`.match(new RegExp(`https?://[^\\s"'<>]*${fragment}[^\\s"'<>]*`))
        link = match ? match[0].replace(/&amp;/g, "&") : ""
        return link
      },
      { timeout: 20_000, message: `no mail with ${fragment} for ${address}` },
    )
    .not.toBe("")
  return link
}

export async function clearMailbox() {
  await fetch(`${MAILPIT}/api/v1/messages`, { method: "DELETE" })
}

/** The page never scrolls sideways: an overflow here is what makes a phone view look broken. */
export async function expectNoHorizontalScroll(page: Page) {
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
  expect(overflow, "horizontal overflow in px").toBeLessThanOrEqual(0)
}

export function uniqueEmail() {
  return `e2e-${Date.now()}-${Math.floor(Math.random() * 1e4)}@example.com`
}

export const PASSWORD = "Griote-Test-2026!"

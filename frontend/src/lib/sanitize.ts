import DOMPurify from "dompurify"

const ALLOWED_TAGS = ["p", "br", "hr", "h1", "h2", "h3", "h4", "strong", "b", "em", "i", "u", "s", "code", "pre", "blockquote", "ul", "ol", "li", "a"]

// A link written by the team opens elsewhere: it must not hand that page a handle on this one.
DOMPurify.addHook("afterSanitizeAttributes", (node) => {
  if (node.tagName === "A" && node.hasAttribute("href")) node.setAttribute("rel", "noopener noreferrer nofollow")
})

/**
 * The HTML of an article or an announcement, reduced to the formatting the editor offers. The API
 * already cleans what it stores; this covers text saved before it did, and a response that was
 * altered on the way.
 */
export function sanitizeHtml(html: string): string {
  return DOMPurify.sanitize(html, { ALLOWED_TAGS, ALLOWED_ATTR: ["href", "target", "rel"], ALLOWED_URI_REGEXP: /^(?:https?:|mailto:)/i })
}

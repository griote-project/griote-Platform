// Chrome only offers "Install the app" to a site with a service worker that handles fetch. This one
// caches nothing on purpose: pages and the API always come from the network, so a release is never
// hidden behind a stale copy.
self.addEventListener("install", () => self.skipWaiting())
self.addEventListener("activate", (event) => event.waitUntil(self.clients.claim()))
self.addEventListener("fetch", () => {})

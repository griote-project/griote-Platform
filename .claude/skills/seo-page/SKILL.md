---
name: seo-page
description: Make a public Griote page visible to search engines. Use whenever an indexable public page or a new slug-based content type (article, depot, announcement) is added.
---

# Search visibility

## What exists

The site is a client-rendered SPA: a crawler that does not execute JavaScript receives the shell
of `frontend/index.html` on every route. That file carries the title, description, Open Graph,
canonical and JSON-LD tags that every page inherits, plus `public/apercu-site.jpg` (2400x1260, a picture of the real home page, under
300 KB so WhatsApp keeps it) and `public/favicon.svg`.

For what the shell cannot say, the `seo` module of the backend writes, from the public lists of
the `depot` and `content` application services (never their tables):

- `/robots.txt`, `/sitemap.xml` and `/llms.txt`, answered by nginx from `/api/seo/*` and written
  for `app.site.url` (`FRONTEND_URL`), so a change of domain needs no code change;
- a snapshot of every published thesis, article and announcement, with its own title,
  description, image, canonical address and JSON-LD. nginx gives it to the user-agents listed in
  `frontend/nginx.conf` (search engines, link previews, AI assistants) for `/depots/<id>`,
  `/articles/<id>` and `/annonces/<id>`; people get the application.

## For a new public page

1. Give the page its own title and description at the top of the component, so a crawler that
   runs JavaScript, and a person sharing the link, see the right ones.
2. A page that owns content (a new kind like theses or articles) is added to `SeoKind`, to
   `SeoCatalogImpl` and to the `nginx.conf` location; a fixed page goes to `STATIC_PATHS` in
   `SeoDocuments`. A page nobody should find (account, sign-in, back office) goes to
   `PRIVATE_PATHS` instead.
3. Only published content is public: the catalog reads as a visitor, so a draft, pending or
   rejected item is never described to a crawler. Never link one.
4. The static tags of `frontend/index.html` name the canonical domain: they change with it.

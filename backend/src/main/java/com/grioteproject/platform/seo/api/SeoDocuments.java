package com.grioteproject.platform.seo.api;

import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;

import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** The texts crawlers read, written for one public address of the site. */
final class SeoDocuments {

    private static final String NAME = "Griote Project";
    private static final String TAGLINE = "Valorisons la recherche tech africaine : mémoires de master en technologies, blog et annonces.";
    private static final String DEFAULT_IMAGE = "/apercu-site.jpg";

    /** Pages worth indexing that no content owns; the account, sign-in and back-office pages are left out. */
    private static final List<String> STATIC_PATHS = List.of("/", "/depots", "/articles", "/annonces", "/a-propos",
            "/a-propos/bureau-executif", "/cgu", "/confidentialite", "/securite", "/mentions-legales");

    private static final List<String> PRIVATE_PATHS = List.of("/admin", "/mon-compte", "/connexion", "/inscription",
            "/mot-de-passe-oublie", "/reset-password", "/verify-email");

    /** Assistants and search engines of AI services: named so that welcoming them is a visible choice. */
    private static final List<String> AI_CRAWLERS = List.of("GPTBot", "OAI-SearchBot", "ChatGPT-User", "ClaudeBot",
            "Claude-SearchBot", "Claude-User", "PerplexityBot", "Google-Extended", "Applebot-Extended");

    private final String site;
    private final ObjectMapper json;

    SeoDocuments(String siteUrl, ObjectMapper json) {
        this.site = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
        this.json = json;
    }

    String robots() {
        String rules = PRIVATE_PATHS.stream().map(path -> "Disallow: " + path).collect(Collectors.joining("\n"))
                + "\nDisallow: /api/\nAllow: /api/files/\nAllow: /\n";
        // A crawler that finds a group of its own ignores the "*" group, so each one repeats the rules.
        String ai = AI_CRAWLERS.stream().map(agent -> "User-agent: " + agent + "\n" + rules).collect(Collectors.joining("\n"));
        return "User-agent: *\n" + rules + "\n" + ai + "\nSitemap: " + site + "/sitemap.xml\n";
    }

    String sitemap(List<SeoPage> pages) {
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        STATIC_PATHS.forEach(path -> xml.append("  <url><loc>").append(xml(site + ("/".equals(path) ? "/" : path))).append("</loc></url>\n"));
        for (SeoPage page : pages) {
            xml.append("  <url><loc>").append(xml(site + page.path())).append("</loc>");
            if (page.modified() != null) xml.append("<lastmod>").append(page.modified().atOffset(ZoneOffset.UTC).toLocalDate()).append("</lastmod>");
            xml.append("</url>\n");
        }
        return xml.append("</urlset>\n").toString();
    }

    String llms(List<SeoPage> pages) {
        StringBuilder text = new StringBuilder("# " + NAME + "\n\n> " + TAGLINE + "\n\n"
                + "Griote Project met en avant la recherche africaine en technologies. Les descriptions des mémoires, "
                + "le blog et les annonces sont ouverts à tous ; le texte intégral d'un mémoire est réservé aux membres.\n\n"
                + "## Pages\n\n"
                + "- [Mémoires](" + site + "/depots): les travaux de recherche en technologies\n"
                + "- [Blog](" + site + "/articles): articles de l'équipe\n"
                + "- [Annonces](" + site + "/annonces): les nouvelles de la plateforme\n"
                + "- [À propos](" + site + "/a-propos): le projet et son équipe\n");
        for (SeoKind kind : SeoKind.values()) {
            List<SeoPage> ofKind = pages.stream().filter(page -> page.kind() == kind).limit(30).toList();
            if (ofKind.isEmpty()) continue;
            text.append("\n## ").append(switch (kind) {
                case DEPOT -> "Mémoires récents";
                case ARTICLE -> "Articles récents";
                case ANNOUNCEMENT -> "Annonces récentes";
            }).append("\n\n");
            ofKind.forEach(page -> text.append("- [").append(oneLine(page.title())).append("](").append(site).append(page.path()).append(")")
                    .append(page.description().isBlank() ? "" : ": " + oneLine(page.description())).append("\n"));
        }
        return text.toString();
    }

    /** The page a crawler is given instead of the application shell: its own tags, and its text. */
    String snapshot(SeoPage page) {
        String url = site + page.path();
        String image = absolute(page.imagePath() == null ? DEFAULT_IMAGE : page.imagePath());
        String title = page.title() + " — " + NAME;
        String description = page.description().isBlank() ? TAGLINE : page.description();
        StringBuilder html = new StringBuilder("<!doctype html>\n<html lang=\"fr\">\n<head>\n<meta charset=\"UTF-8\">\n");
        html.append("<title>").append(html(title)).append("</title>\n");
        tag(html, "name", "description", description);
        html.append("<meta name=\"robots\" content=\"index, follow, max-image-preview:large, max-snippet:-1\">\n");
        html.append("<link rel=\"canonical\" href=\"").append(html(url)).append("\">\n");
        tag(html, "property", "og:type", "article");
        tag(html, "property", "og:site_name", NAME);
        tag(html, "property", "og:locale", "fr_FR");
        tag(html, "property", "og:url", url);
        tag(html, "property", "og:title", title);
        tag(html, "property", "og:description", description);
        tag(html, "property", "og:image", image);
        if (page.imagePath() != null && page.imagePath().startsWith(SeoPage.DRAWN)) {
            // Without its size, a network shows the first shared link before it has measured the picture: small, or none.
            tag(html, "property", "og:image:type", "image/jpeg");
            tag(html, "property", "og:image:width", "1200");
            tag(html, "property", "og:image:height", "630");
        }
        tag(html, "property", "og:image:alt", page.title());
        if (page.published() != null) tag(html, "property", "article:published_time", page.published().toString());
        if (page.modified() != null) tag(html, "property", "article:modified_time", page.modified().toString());
        if (page.section() != null) tag(html, "property", "article:section", page.section());
        page.keywords().forEach(keyword -> tag(html, "property", "article:tag", keyword));
        tag(html, "name", "twitter:card", "summary_large_image");
        tag(html, "name", "twitter:title", title);
        tag(html, "name", "twitter:description", description);
        tag(html, "name", "twitter:image", image);
        html.append("<script type=\"application/ld+json\">").append(structured(page, url, image, description)).append("</script>\n");
        html.append("</head>\n<body>\n<main>\n<h1>").append(html(page.title())).append("</h1>\n");
        if (page.author() != null) html.append("<p>").append(html(page.author())).append(page.institution() == null ? "" : ", " + html(page.institution())).append("</p>\n");
        html.append("<p>").append(html(description)).append("</p>\n");
        html.append("<p><a href=\"").append(html(url)).append("\">Lire sur ").append(NAME).append("</a></p>\n</main>\n</body>\n</html>\n");
        return html.toString();
    }

    private String structured(SeoPage page, String url, String image, String description) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("@context", "https://schema.org");
        data.put("@type", switch (page.kind()) {
            case DEPOT -> page.research() ? "ScholarlyArticle" : "Thesis";
            case ARTICLE -> "Article";
            case ANNOUNCEMENT -> "NewsArticle";
        });
        data.put("headline", page.title());
        data.put("name", page.title());
        data.put("description", description);
        data.put("url", url);
        data.put("mainEntityOfPage", url);
        data.put("image", image);
        data.put("inLanguage", "fr");
        if (page.published() != null) data.put("datePublished", page.published().toString());
        if (page.modified() != null) data.put("dateModified", page.modified().toString());
        if (page.author() != null) data.put("author", Map.of("@type", "Person", "name", page.author()));
        if (page.institution() != null) data.put("sourceOrganization", Map.of("@type", "Organization", "name", page.institution()));
        if (page.section() != null) data.put("about", page.section());
        if (!page.keywords().isEmpty()) data.put("keywords", String.join(", ", page.keywords()));
        data.put("publisher", Map.of("@type", "Organization", "name", NAME, "url", site + "/"));
        try {
            // No "<" survives in the block, so a title can neither end it nor open a comment in it.
            return json.writeValueAsString(data).replace("<", "\\u003c");
        } catch (JacksonException unwritable) {
            return "{}";
        }
    }

    private String absolute(String path) {
        return path.startsWith("http") ? path : site + (path.startsWith("/") ? path : "/" + path);
    }

    private static void tag(StringBuilder html, String attribute, String name, String content) {
        html.append("<meta ").append(attribute).append("=\"").append(name).append("\" content=\"").append(html(content)).append("\">\n");
    }

    private static String oneLine(String text) {
        return text.replaceAll("\\s+", " ").replace("[", "(").replace("]", ")").trim();
    }

    static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String xml(String text) {
        return html(text);
    }
}

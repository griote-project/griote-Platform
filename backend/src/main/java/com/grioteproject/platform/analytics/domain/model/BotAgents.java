package com.grioteproject.platform.analytics.domain.model;

/**
 * The browsers that are not people: search engine and social crawlers, link-preview fetchers, uptime probes and
 * command-line clients. They are left out of the audience (visitors, countries, rhythm), which counts people.
 */
public final class BotAgents {

    /** A case-insensitive regular expression, matched against the user agent. */
    public static final String PATTERN = "bot|crawl|spider|slurp|preview|facebookexternalhit|monitor|uptime|blackbox|prometheus"
            + "|curl|wget|python-requests|httpclient|headless|lighthouse|pingdom|go-http-client";

    private BotAgents() {
    }
}

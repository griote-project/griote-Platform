package com.grioteproject.platform.analytics.domain.model;

/**
 * One country's share of the audience: {@code totalEvents} are the actions of people there (a reading, a download,
 * a sign-up…, never the API requests every page makes), {@code uniqueIps} the distinct visitors (a signed-in member
 * counts once, by account, the others by address).
 */
public record CountryActivity(String countryCode, long totalEvents, long uniqueAccounts, long uniqueIps) {
}

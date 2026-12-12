-- The nightly erasure of old addresses reads only the rows that still carry one.
CREATE INDEX analytics_events_address_idx ON analytics_events (created_at)
    WHERE ip_address IS NOT NULL OR user_agent IS NOT NULL;

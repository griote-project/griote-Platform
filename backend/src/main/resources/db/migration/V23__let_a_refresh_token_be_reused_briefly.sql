-- A page that loads several requests at once, or two tabs, can send the same refresh token twice within
-- moments. The second use used to find nothing and signed the member out. The first use now only marks
-- the row, and the row stays usable for a short window (set by the application) before it is swept.
ALTER TABLE refresh_tokens ADD COLUMN consumed_at TIMESTAMPTZ;

CREATE INDEX refresh_tokens_consumed_idx ON refresh_tokens (consumed_at) WHERE consumed_at IS NOT NULL;

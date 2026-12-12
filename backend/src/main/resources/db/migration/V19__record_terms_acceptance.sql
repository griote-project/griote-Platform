-- When the member accepted the terms of use at sign-up; empty for accounts opened before there were any.
ALTER TABLE accounts ADD COLUMN terms_accepted_at TIMESTAMPTZ;

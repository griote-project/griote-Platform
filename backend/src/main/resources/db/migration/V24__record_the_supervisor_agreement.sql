-- Whoever files a work declares, at each submission, that they hold the rights and have their supervisor's
-- agreement: the date is the trace of that declaration. Null for what was submitted before it was asked.
-- The supervisor's address is optional and never public: only the depositor and the team read it.
ALTER TABLE depots
    ADD COLUMN supervisor_email    VARCHAR(255),
    ADD COLUMN rights_confirmed_at TIMESTAMPTZ;

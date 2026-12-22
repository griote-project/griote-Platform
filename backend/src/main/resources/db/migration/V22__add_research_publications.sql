-- A depot is a master's thesis or, new, a research publication by someone attached to a research unit
-- (a laboratory, a centre, an institute), with or without a university. Both go through the same review.
ALTER TABLE depots
    ADD COLUMN kind          VARCHAR(20) NOT NULL DEFAULT 'THESIS' CHECK (kind IN ('THESIS', 'PUBLICATION')),
    ADD COLUMN research_unit VARCHAR(255),
    ADD COLUMN doi           VARCHAR(255),
    ADD COLUMN venue         VARCHAR(255);

CREATE INDEX depots_kind_idx ON depots (kind);

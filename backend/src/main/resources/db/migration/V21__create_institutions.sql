-- The universities and schools a thesis is defended at: a list to choose from, kept clean by the back office.
-- A member whose school is missing adds it (proposed_by); a depot keeps the name it was filed under.
CREATE TABLE institutions (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    acronym     VARCHAR(30),
    slug        VARCHAR(255) NOT NULL,
    kind        VARCHAR(20)  NOT NULL CHECK (kind IN ('PUBLIC', 'PRIVATE')),
    proposed_by BIGINT       REFERENCES accounts (id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX institutions_name_lower_idx ON institutions (lower(name));
CREATE UNIQUE INDEX institutions_slug_idx ON institutions (slug);
CREATE INDEX institutions_proposed_by_idx ON institutions (proposed_by, created_at) WHERE proposed_by IS NOT NULL;

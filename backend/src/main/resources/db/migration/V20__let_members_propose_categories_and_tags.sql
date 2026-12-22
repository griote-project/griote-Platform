-- A member who does not find their field or keyword in the lists adds it; the back office then keeps it,
-- renames it or removes it. The column tells which ones are still unreviewed (an admin edit clears it)
-- and bounds how many a member can add in a day.
ALTER TABLE categories ADD COLUMN proposed_by BIGINT REFERENCES accounts (id) ON DELETE SET NULL;
ALTER TABLE tags       ADD COLUMN proposed_by BIGINT REFERENCES accounts (id) ON DELETE SET NULL;

CREATE INDEX categories_proposed_by_idx ON categories (proposed_by, created_at) WHERE proposed_by IS NOT NULL;
CREATE INDEX tags_proposed_by_idx       ON tags (proposed_by, created_at) WHERE proposed_by IS NOT NULL;

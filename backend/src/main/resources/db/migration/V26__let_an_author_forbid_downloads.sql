-- The author decides whether readers may save the file, or only read it on the site.
ALTER TABLE depots ADD COLUMN downloadable BOOLEAN NOT NULL DEFAULT TRUE;

-- Slugs become the address of a work. None was in an address before, so this is the last moment to
-- shorten the long ones, cut on a word; the id keeps apart two that would become the same.
WITH shortened AS (
    SELECT id, regexp_replace(left(slug, 81), '-[^-]*$', '') AS short FROM depots WHERE length(slug) > 80
), judged AS (
    SELECT s.id, s.short,
           count(*) OVER (PARTITION BY s.short) > 1
               OR EXISTS (SELECT 1 FROM depots d WHERE d.slug = s.short) AS taken
    FROM shortened s
)
UPDATE depots d SET slug = CASE WHEN j.taken THEN j.short || '-' || j.id ELSE j.short END
FROM judged j WHERE j.id = d.id;

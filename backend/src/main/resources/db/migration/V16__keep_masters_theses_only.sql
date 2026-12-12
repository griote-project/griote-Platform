-- The platform takes master's theses only. A doctoral deposit made before is not passed off as a
-- master's: it loses its level and is archived, out of sight but not destroyed.
UPDATE depots
SET level = NULL,
    status = 'ARCHIVED',
    updated_at = NOW()
WHERE level = 'DOCTORATE';

ALTER TABLE depots DROP CONSTRAINT depots_level_check;
ALTER TABLE depots ADD CONSTRAINT depots_level_check CHECK (level IN ('MASTER'));

-- Hidden unless the member asks for it: nobody's address becomes public with this migration.
ALTER TABLE member_profiles ADD COLUMN email_public BOOLEAN NOT NULL DEFAULT FALSE;

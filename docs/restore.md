# Restoring a backup

The nightly `Backup` workflow (`.github/workflows/backup.yml`) runs at `02:00 UTC` and keeps the
seven most recent copies of the database and of the object storage.

## Where the copies live

| Data | Directory | Filename pattern | Retention |
| --- | --- | --- | --- |
| PostgreSQL dump | `/root/backups/griote/nightly` | `backup-YYYYMMDD-HHMMSS.sql.gz` | 7 copies |
| MinIO volume archive | `/root/backups/griote/files` | `backup-YYYYMMDD-HHMMSS.tar.gz` (`chmod 600`) | 7 copies |

The MinIO archive contains both the public bucket and the private bucket (identity proofs), so
keep downloaded copies private and delete them from your laptop once the check is finished.

List the available copies:

```bash
ls -lh /root/backups/griote/nightly
ls -lh /root/backups/griote/files
```

## Verify a database dump in a scratch container

Always test a dump before touching production. `scripts/restore-check.sh` starts a throw-away
`postgres:16-alpine` container, restores the dump with `ON_ERROR_STOP=1`, checks that `accounts`,
`depots`, `documents` and `flyway_schema_history` exist, checks row counts and Flyway history,
and removes the container automatically:

```bash
scripts/restore-check.sh /path/to/backup-YYYYMMDD-HHMMSS.sql.gz
```

Expected output:

```text
OK: restore verified (accounts=..., depots=..., migrations=...)
```

Any corrupt archive, SQL error, missing table or failed Flyway migration exits with a non-zero
status and prints `FAIL: ...`.

To inspect a dump manually on your laptop without affecting the dev database:

```bash
docker run -d --name griote-scratch-pg \
  -e POSTGRES_USER=scratch \
  -e POSTGRES_PASSWORD=scratch \
  -e POSTGRES_DB=scratch \
  postgres:16-alpine

gzip -dc /path/to/backup-YYYYMMDD-HHMMSS.sql.gz | \
  docker exec -i griote-scratch-pg psql -v ON_ERROR_STOP=1 -U scratch -d scratch

docker exec -it griote-scratch-pg psql -U scratch -d scratch -c '\dt'
docker rm -f griote-scratch-pg
```

## Full production restore order

Restore the **database and object storage together** from matching timestamps so stored file
keys line up with database rows. Always stop the application first so no new writes arrive
during the restore.

1. **Stop the app containers and exporter** so nothing writes to PostgreSQL or holds open connections:

   ```bash
   docker compose -f docker-compose.prod.yml stop griote-frontend griote-backend postgres-exporter
   ```

2. **Restore PostgreSQL** (load `DB_USER` and `DB_NAME` from `.env` without printing secrets):

   ```bash
   DB_USER=$(sed -n 's/^DB_USER=//p' .env | tail -n 1)
   DB_NAME=$(sed -n 's/^DB_NAME=//p' .env | tail -n 1)

   docker compose -f docker-compose.prod.yml exec -T postgres \
     psql -v ON_ERROR_STOP=1 -U "$DB_USER" -d postgres \
     -c "DROP DATABASE IF EXISTS \"$DB_NAME\";" \
     -c "CREATE DATABASE \"$DB_NAME\" OWNER \"$DB_USER\";"

   gzip -dc /root/backups/griote/nightly/backup-YYYYMMDD-HHMMSS.sql.gz | \
     docker compose -f docker-compose.prod.yml exec -T postgres \
     psql -v ON_ERROR_STOP=1 -U "$DB_USER" -d "$DB_NAME"
   ```

3. **Restore MinIO object storage** (verify the archive first so a corrupt file never wipes `/data`, then stop `minio` before replacing its volume contents):

   ```bash
   ARCHIVE=/root/backups/griote/files/backup-YYYYMMDD-HHMMSS.tar.gz
   tar -tzf "$ARCHIVE" >/dev/null

   docker compose -f docker-compose.prod.yml stop minio

   docker run --rm -v griote_minio_data:/data -v /root/backups/griote/files:/backup:ro alpine:3.20 \
     sh -c "find /data -mindepth 1 -delete && tar xzf /backup/$(basename "$ARCHIVE") -C /data"

   docker compose -f docker-compose.prod.yml start minio
   ```

4. **Start the application and exporter, then verify health:**

   ```bash
   docker compose -f docker-compose.prod.yml start postgres-exporter griote-backend griote-frontend
   docker compose -f docker-compose.prod.yml ps
   ```

## Recovery expectations

- **Possible data loss (RPO):** up to **24 hours** (everything created or edited between the last
  `02:00 UTC` run and the incident).
- **Expected restore time (RTO):** typically **5 to 15 minutes** for the database and files once
  the server and backup archives are accessible; longer if the MinIO volume has grown large or
  the archive must be transferred over a slow link.

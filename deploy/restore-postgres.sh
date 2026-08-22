#!/bin/sh
set -eu

if [ "${RESTORE_CONFIRMED:-}" != "YES" ]; then
  printf '%s\n' "Set RESTORE_CONFIRMED=YES after confirming the target database is disposable."
  exit 2
fi

backup=${1:?Usage: restore-postgres.sh path/to/movieclub-backup.sql.gz}
: "${POSTGRES_HOST:?Set POSTGRES_HOST}"
: "${POSTGRES_DB:?Set POSTGRES_DB}"
: "${POSTGRES_USER:?Set POSTGRES_USER}"
: "${POSTGRES_PASSWORD:?Set POSTGRES_PASSWORD}"

gzip -t "$backup"
gunzip -c "$backup" | PGPASSWORD="$POSTGRES_PASSWORD" psql --host "$POSTGRES_HOST" --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set ON_ERROR_STOP=on
printf '%s\n' "Restore completed from $backup"

#!/bin/sh
set -eu

: "${POSTGRES_HOST:?Set POSTGRES_HOST}"
: "${POSTGRES_DB:?Set POSTGRES_DB}"
: "${POSTGRES_USER:?Set POSTGRES_USER}"
: "${POSTGRES_PASSWORD:?Set POSTGRES_PASSWORD}"

backup_dir=${BACKUP_DIR:-/var/backups/movie-club}
retention_days=${BACKUP_RETENTION_DAYS:-14}
timestamp=$(date -u +%Y%m%dT%H%M%SZ)
destination="$backup_dir/movieclub-$timestamp.sql.gz"

umask 077
mkdir -p "$backup_dir"
PGPASSWORD="$POSTGRES_PASSWORD" pg_dump --host "$POSTGRES_HOST" --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --no-owner --no-privileges | gzip -9 > "$destination"
gzip -t "$destination"
find "$backup_dir" -type f -name 'movieclub-*.sql.gz' -mtime "+$retention_days" -delete
printf '%s\n' "Verified backup: $destination"

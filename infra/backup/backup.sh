#!/bin/sh
# Usage: backup run | daily | check | restore <file>
set -eu

dir=/backups
keep_days="${BACKUP_KEEP_DAYS:-30}"

run() {
  mkdir -p "$dir/images"
  file="$dir/db-$(date -u +%Y%m%dT%H%M%SZ).dump"
  pg_dump --format=custom --file="$file.part"
  # Uploaded images never change, so only new ones are copied and none is deleted here.
  rclone copy store:images "$dir/images"
  mv "$file.part" "$file"
  find "$dir" -maxdepth 1 -name 'db-*.dump*' -mtime "+$keep_days" -delete
  psql -qc "insert into backup_run default values"
  echo "Backup written: $(basename "$file")"
}

daily() {
  while true; do
    # A separate process, because "||" would switch off "set -e" inside the function.
    "$0" run || echo "Backup failed" >&2
    sleep 86400
  done
}

counts() {
  psql -qAt -d "$1" -c "
    select format('select %L, count(*) from %I;', tablename, tablename)
      from pg_tables where schemaname = 'public' order by tablename" | psql -qAt -d "$1"
}

# Restores the newest backup into a separate database and compares it with the live one.
check() {
  before=$(counts "$PGDATABASE")
  run
  newest=$(ls "$dir"/db-*.dump | tail -n 1)
  dropdb --if-exists restore_check
  createdb restore_check
  trap 'dropdb --if-exists restore_check' EXIT
  pg_restore --exit-on-error --no-owner --dbname=restore_check "$newest"
  restored=$(counts restore_check)
  if [ "$before" != "$restored" ]; then
    echo "The restored data differs from the live data. FIX: run this while nobody uses the site." >&2
    echo "live:     $before" >&2
    echo "restored: $restored" >&2
    exit 1
  fi
  rclone check store:images "$dir/images" --one-way
  echo "Restore check passed: $(echo "$restored" | wc -l) tables"
}

restore() {
  file="$dir/$(basename "$1")"
  test -f "$file" || { echo "Not found: $file" >&2; exit 1; }
  dropdb --if-exists "$PGDATABASE"
  createdb "$PGDATABASE"
  pg_restore --exit-on-error --no-owner --dbname="$PGDATABASE" "$file"
  rclone copy "$dir/images" store:images
  echo "Restored: $(basename "$file")"
}

case "${1:-}" in
  run | daily | check) "$1" ;;
  restore) restore "${2:?Name the backup file}" ;;
  *) sed -n 2p "$0" >&2; exit 2 ;;
esac

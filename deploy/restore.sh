#!/usr/bin/env bash
# Puts one encrypted backup into an EMPTY database. It stops if the database already has tables.
# Usage: ./restore.sh <backup file> <database>
# Uses the same DB_LOGIN_FILE and BACKUP_KEY_FILE as backup.sh.
set -euo pipefail

file="$1"
database="$2"

tables=$(mysql --defaults-extra-file="$DB_LOGIN_FILE" --batch --skip-column-names \
  -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$database'" | tr -d '\r')
if [ "$tables" != "0" ]; then
  echo "Stopped: $database already has $tables tables. Restore into an empty database." >&2
  exit 1
fi

gpg --batch --quiet --pinentry-mode loopback --passphrase-file "$BACKUP_KEY_FILE" --decrypt "$file" \
  | gunzip \
  | mysql --defaults-extra-file="$DB_LOGIN_FILE" "$database"

echo "Restored $file into $database"

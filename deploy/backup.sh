#!/usr/bin/env bash
# Makes one encrypted backup of the database and deletes backups older than 14 days.
# Usage: ./backup.sh <database> <backup folder>
# DB_LOGIN_FILE: MySQL option file with the user and password. BACKUP_KEY_FILE: file with the encryption password.
set -euo pipefail
umask 077

database="$1"
folder="$2"
file="$folder/$database-$(date +%Y%m%d-%H%M%S).sql.gz.gpg"

mkdir -p "$folder"

# Write to a .part file first, so a backup that failed halfway never looks finished.
mysqldump --defaults-extra-file="$DB_LOGIN_FILE" --single-transaction --no-tablespaces "$database" \
  | gzip \
  | gpg --batch --yes --pinentry-mode loopback --passphrase-file "$BACKUP_KEY_FILE" \
      --symmetric --cipher-algo AES256 --output "$file.part"
mv "$file.part" "$file"

# The privacy notice says 14 days. Change both together.
find "$folder" -name "$database-*.sql.gz.gpg*" -mtime +13 -delete

echo "Backup saved: $file"

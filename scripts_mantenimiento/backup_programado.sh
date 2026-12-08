#!/usr/bin/env bash
set -e
APP_DIR="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$APP_DIR/backups_sqlite"
TS=$(date +"%Y%m%d_%H%M%S")
zip -qr "$APP_DIR/backups_sqlite/cron_backup_${TS}.zip" "$APP_DIR/logs" "$APP_DIR/src/main/resources/schema_sqlite.sql" 2>/dev/null || true
find "$APP_DIR/backups_sqlite" -type f -name "*.zip" -mtime +30 -delete

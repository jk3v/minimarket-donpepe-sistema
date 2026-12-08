#!/usr/bin/env bash
APP_DIR="$(cd "$(dirname "$0")/.." && pwd)"
SCRIPT="$APP_DIR/scripts_mantenimiento/backup_programado.sh"
chmod +x "$SCRIPT"
(crontab -l 2>/dev/null | grep -v "$SCRIPT"; echo "30 22 * * * $SCRIPT") | crontab -
echo "Tarea cron instalada (22:30 diario)."

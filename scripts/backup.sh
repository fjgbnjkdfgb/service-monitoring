#!/usr/bin/env bash
set -euo pipefail

PGHOST="${PGHOST:-localhost}"
PGPORT="${PGPORT:-5432}"
PGDATABASE="${PGDATABASE:-service_monitoring}"
PGUSER="${PGUSER:-postgres}"
PGPASSWORD="${PGPASSWORD:-postgres}"
BACKUP_DIR="${BACKUP_DIR:-$(cd "$(dirname "$0")/.." && pwd)/backups}"
export PGPASSWORD PGTZ=UTC

mkdir -p "$BACKUP_DIR"
STARTED_AT="$(date -u +%Y-%m-%d\ %H:%M:%S.%6N)"
STAMP="$(date -u +%Y%m%d_%H%M%S)"
FILE_PATH="$BACKUP_DIR/service_monitoring_${STAMP}.dump"

LOG_ID="$(psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" -X -q -v ON_ERROR_STOP=1 -Atc \
  "INSERT INTO backup_log (started_at, backup_type, file_path, status, message)
   VALUES ('$STARTED_AT', 'FULL', '$FILE_PATH', 'STARTED', 'Запущено резервное копирование')
   RETURNING id;")"

START_MS="$(date +%s%3N)"
if pg_dump -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" -Fc -f "$FILE_PATH"; then
  STATUS="SUCCESS"
  MESSAGE="Резервная копия создана успешно"
  EXIT_CODE=0
else
  STATUS="FAILED"
  MESSAGE="Ошибка pg_dump"
  EXIT_CODE=1
fi
END_MS="$(date +%s%3N)"
DURATION=$((END_MS - START_MS))
FINISHED_AT="$(date -u +%Y-%m-%d\ %H:%M:%S.%6N)"
SIZE=0
[ -f "$FILE_PATH" ] && SIZE="$(stat -c%s "$FILE_PATH" 2>/dev/null || stat -f%z "$FILE_PATH")"

psql -h "$PGHOST" -p "$PGPORT" -U "$PGUSER" -d "$PGDATABASE" -X -v ON_ERROR_STOP=1 -q -c \
  "UPDATE backup_log
      SET finished_at = '$FINISHED_AT',
          file_size_bytes = $SIZE,
          duration_ms = $DURATION,
          status = '$STATUS',
          message = '$MESSAGE'
    WHERE id = $LOG_ID;"

echo "BACKUP $STATUS id=$LOG_ID file=$FILE_PATH size=$SIZE bytes duration=$DURATION ms"
exit $EXIT_CODE

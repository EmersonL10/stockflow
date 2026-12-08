#!/bin/bash
set -euo pipefail
umask 077

destino="/mnt/c/StockFlow/backups"
marca=$(date +%Y%m%d_%H%M%S)
archivo="$destino/stockflow_db_$marca.sql"
temporal="$archivo.partial"
dump="/mnt/c/Program Files/MySQL/MySQL Server 8.0/bin/mysqldump.exe"

mkdir -p "$destino"
trap 'rm -f -- "$temporal"' EXIT

"$dump" \
  --login-path=stockflow-respaldo \
  --single-transaction \
  --no-tablespaces \
  --set-gtid-purged=OFF \
  --result-file="C:/StockFlow/backups/stockflow_db_$marca.sql.partial" \
  stockflow_db

test -s "$temporal"
grep -q '^-- Dump completed' "$temporal"
mv -- "$temporal" "$archivo"

printf '%s RESPALDO_OK archivo=%s\n' "$(date -Is)" "$archivo"
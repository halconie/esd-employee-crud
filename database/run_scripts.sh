#!/usr/bin/env bash
# Runs the database scripts in the required order.
#   ./run_scripts.sh            create tables, add foreign keys, insert data
#   ./run_scripts.sh --reset    drop everything first (development only)
set -euo pipefail
cd "$(dirname "$0")"

export PGPASSWORD="${DB_PASSWORD:-esd}"
PSQL=(psql -h "${DB_HOST:-localhost}" -U "${DB_USER:-esd}" -d "${DB_NAME:-employee_db}" -v ON_ERROR_STOP=1 -q)

if [[ "${1:-}" == "--reset" ]]; then
  "${PSQL[@]}" -f drop_tables.sql
fi
"${PSQL[@]}" -f create_tables.sql -f alter_tables.sql -f insert_data.sql
echo "Database ready."

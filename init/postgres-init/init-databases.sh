#!/bin/bash

set -euo pipefail

PG_USER="${POSTGRES_USER:-postgres}"
PG_DB="${POSTGRES_DB:-postgres}"

psql -v ON_ERROR_STOP=1 --username "$PG_USER" --dbname "$PG_DB" <<-EOSQL
    CREATE DATABASE appointment_db;
    CREATE DATABASE branch_db;
    CREATE DATABASE keycloak;
EOSQL
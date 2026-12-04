#!/bin/sh
set -eu
if [ ! -s "$PGDATA/PG_VERSION" ]; then
  rm -rf "${PGDATA:?}"/*
  until pg_isready -h primary -U lottery -d lottery; do sleep 2; done
  PGPASSWORD="$PGPASSWORD" pg_basebackup -h primary -U lottery -D "$PGDATA" -Fp -Xs -P -R
fi
chown -R postgres:postgres "$PGDATA"
exec docker-entrypoint.sh postgres

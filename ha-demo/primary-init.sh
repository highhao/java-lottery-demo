#!/bin/sh
set -eu
echo 'host replication lottery all scram-sha-256' >> "$PGDATA/pg_hba.conf"

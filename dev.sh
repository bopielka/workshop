#!/usr/bin/env sh
# Only the database, published on 127.0.0.1:5432, for the backend started from the IDE
# (Spring profile "local") and `npm start` in carshopFE. Extra arguments go to `docker compose up`, e.g. -d.
exec docker compose -f docker-compose.yml -f docker-compose.dev.yml up carshop-db "$@"

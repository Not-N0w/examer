FROM postgres:19

COPY --chown=postgres:postgres init.sql /docker-entrypoint-initdb.d/01-init.sql
COPY --chown=postgres:postgres triggers.sql /docker-entrypoint-initdb.d/02-triggers.sql
COPY --chown=postgres:postgres functions.sql /docker-entrypoint-initdb.d/03-functions.sql
COPY --chown=postgres:postgres indexes.sql /docker-entrypoint-initdb.d/04-indexes.sql

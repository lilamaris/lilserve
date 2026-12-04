#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 || -z "$1" ]]; then
    printf 'Usage: %s TEST_COMPOSE_PROJECT\n' "$0" >&2
    printf 'Deletes all reservations and reserved schedules from that project.\n' >&2
    exit 2
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
project=$1
container=$(docker ps \
    --filter "label=com.docker.compose.project=$project" \
    --filter 'label=com.docker.compose.service=postgres' \
    --filter 'label=com.docker.compose.oneoff=False' \
    --format '{{.ID}}')

if [[ -z "$container" ]]; then
    printf 'No running postgres container found for Compose project %s.\n' "$project" >&2
    exit 1
fi

if [[ "$container" == *$'\n'* ]]; then
    printf 'Multiple postgres containers found for Compose project %s.\n' "$project" >&2
    exit 1
fi

docker exec -i "$container" sh -ec '
    export PGPASSWORD="$POSTGRES_PASSWORD"
    exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"
' < "$script_dir/reset-reservations.sql"

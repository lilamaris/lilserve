#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
    printf 'Usage: %s OUTPUT.json\n' "$0" >&2
    exit 2
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
output=$1
if [[ -d "$output" ]]; then
    printf 'Expected an output file, got a directory: %s\n' "$output" >&2
    exit 2
fi

project=${COMPOSE_PROJECT_NAME:-lilserve}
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

temporary_output=$(mktemp -- "${output}.XXXXXX")
trap 'rm -f -- "$temporary_output"' EXIT

docker exec -i "$container" sh -ec '
        export PGPASSWORD="$POSTGRES_PASSWORD"
        exec psql -XqAt -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"
    ' < "$script_dir/export-reservation-data.sql" > "$temporary_output"

if [[ ! -s "$temporary_output" ]] || [[ $(head -c 3 -- "$temporary_output") == '[]' ]]; then
    printf 'No reservable resources found. Wait for seeding to finish and retry.\n' >&2
    exit 1
fi

mv -fT -- "$temporary_output" "$output"

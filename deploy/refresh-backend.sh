#!/bin/sh
set -eu

cd "$HOME/simbg3-deploy"
image="${1:?Expected a registry image reference}"
deployed_image=simbg3-backend:deployed

if ! docker compose config --images backend | grep -Fxq "$deployed_image"; then
    echo "Configure the Compose backend service with image: $deployed_image" >&2
    exit 1
fi

previous_image=$(docker compose images -q backend)
docker pull "$image"
docker image tag "$image" "$deployed_image"

if docker compose up -d --no-deps --no-build --pull never backend &&
    api_key=$(docker compose exec -T backend printenv API_KEY </dev/null) &&
    curl --fail --silent --show-error --output /dev/null \
        --max-time 5 --retry 20 --retry-delay 3 --retry-all-errors \
        -H "X-API-KEY: $api_key" http://127.0.0.1:8083/api/internal/dapur; then
    printf 'MBG3 deployed and API verified: %s\n' "$image"
    exit 0
fi

docker compose logs --tail=50 backend >&2 || true
if [ -n "$previous_image" ]; then
    printf 'Deploy check failed. Restoring backend image %s\n' "$previous_image" >&2
    docker image tag "$previous_image" "$deployed_image"
    docker compose up -d --no-deps --no-build --pull never backend
fi
exit 1

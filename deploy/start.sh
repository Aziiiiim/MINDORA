#!/bin/sh
# Starts Mindora in its container. The learning content lives in a private repository: it is cloned
# here, at start-up, with a read-only token given as a runtime variable, so that the token never ends
# up in the image. Restarting the service therefore picks up the latest content.
set -eu

CONTENT_DIR=/app/content

if [ -n "${CONTENT_REPOSITORY:-}" ] && [ -n "${CONTENT_TOKEN:-}" ]; then
    echo "Fetching the content from ${CONTENT_REPOSITORY}"
    rm -rf "$CONTENT_DIR"
    git clone --quiet --depth 1 \
        "https://x-access-token:${CONTENT_TOKEN}@github.com/${CONTENT_REPOSITORY}.git" "$CONTENT_DIR"
    # Only the files are needed; this also drops the token from the clone's configuration.
    rm -rf "$CONTENT_DIR/.git"
else
    echo "CONTENT_REPOSITORY or CONTENT_TOKEN is not set: starting without content." >&2
fi

exec java -jar app.jar

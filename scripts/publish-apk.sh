#!/usr/bin/env bash
# Puts an APK on the one "latest-build" GitHub release, replacing the build that was there.
# Runs in GitHub Actions, with GH_TOKEN allowed to write releases.
# Usage: scripts/publish-apk.sh path/to/obdii-scanner.apk
set -euo pipefail

apk=$1
tag=latest-build
title="Latest build (${GITHUB_SHA:0:7})"
notes="Optimized build of \`main\` at $GITHUB_SHA, from [this run]($GITHUB_SERVER_URL/$GITHUB_REPOSITORY/actions/runs/$GITHUB_RUN_ID).
Published $(date -u '+%Y-%m-%d %H:%M') UTC. Every merge replaces it.

SHA-256: \`$(sha256sum "$apk" | cut -d ' ' -f 1)\`"

found=$(gh api "repos/$GITHUB_REPOSITORY/releases?per_page=100" --jq ".[] | select(.tag_name == \"$tag\") | .id")
if [ -z "$found" ]; then
    gh release create "$tag" "$apk" --target "$GITHUB_SHA" --title "$title" --notes "$notes"
    exit
fi

gh release upload "$tag" "$apk" --clobber
gh release edit "$tag" --title "$title" --notes "$notes"
# The tag only decides which source code the release page offers, so the APK stands without it.
gh api -X PATCH "repos/$GITHUB_REPOSITORY/git/refs/tags/$tag" -f sha="$GITHUB_SHA" -F force=true --silent ||
    echo "::warning::The new APK is published, but the $tag tag still points at an older commit."

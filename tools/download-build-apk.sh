#!/usr/bin/env bash
set -euo pipefail

repo=${GITHUB_REPOSITORY:?}
branch=${GITHUB_REF_NAME:?}
sha=${GITHUB_SHA:?}
destination=${1:?}
mkdir -p "$destination"

run_id=''
for ((attempt=0; attempt<90; attempt++)); do
    run_id=$(gh run list --repo "$repo" --workflow build-android.yml --branch "$branch" --limit 30 \
        --json databaseId,headSha --jq "[.[] | select(.headSha == \"$sha\")][0].databaseId // empty")
    if [[ -n "$run_id" ]]; then break; fi
    sleep 10
done
if [[ -z "$run_id" ]]; then
    printf 'No Build Android run found for %s on %s\n' "$sha" "$branch" >&2
    exit 1
fi
printf 'Build Android run: https://github.com/%s/actions/runs/%s\n' "$repo" "$run_id" | tee "$destination/build-run.txt"
gh run watch "$run_id" --repo "$repo" --exit-status --interval 10
gh run download "$run_id" --repo "$repo" --name app-debug.apk --dir "$destination"
size=$(stat -c %s "$destination/app-debug.apk")
if (( size >= 250000000 )); then
    printf 'APK is not below 250 MB: %s bytes\n' "$size" >&2
    exit 1
fi
printf 'APK size: %s bytes\n' "$size" | tee "$destination/apk-size.txt"
sha256sum "$destination/app-debug.apk" | tee "$destination/apk-sha256.txt"

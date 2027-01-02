#!/usr/bin/env bash
# SY-specific file
# Gets the screenshots and logs of a finished run from its GitHub log: fetch_results.sh <run id> <output dir>
# The log is readable from every environment, unlike GitHub's file storage.
set -euo pipefail
repo=DrainLife0/TachiyomiSY_Z
mkdir -p "$2"
job=$(gh api "repos/$repo/actions/runs/$1/jobs" --jq '.jobs[0].id')
gh api "repos/$repo/actions/jobs/$job/logs" > "$2/job.log"
sed -n '/RESULTS-BEGIN$/,/RESULTS-END$/p' "$2/job.log" | grep -v 'RESULTS-' | sed 's/^[^ ]* //' | base64 -d | tar xz -C "$2"
ls "$2"

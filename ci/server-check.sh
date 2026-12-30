#!/usr/bin/env bash
# Only retry when Minecraft has sat at an empty progress bar without entering the test.
set -euo pipefail
stage=$1
limit=$2
for attempt in 1 2; do
  log="$RUNNER_TEMP/$stage-$attempt.log"
  code=0
  timeout --kill-after=20 "$limit" ./gradlew -Psmoke runGameTestServer |
    awk '/GameTestServer\]: \[ \]$/ { if (++idle == 2500) print "Waiting for test structure"; next } { print }' |
    tee "$log" || code=$?
  if [[ "$code" == 0 ]]; then
    grep -q '^CHECK entered test' "$log" || exit 1
    exit 0
  fi
  if [[ "$attempt" == 2 || "$code" != 124 ]] || grep -q '^CHECK entered test' "$log" || ! grep -q '^Waiting for test structure' "$log"; then
    exit "$code"
  fi
  echo "GameTest never started. Trying once with a fresh disposable test world."
  mv run/gameTestServer/world "$RUNNER_TEMP/$stage-stalled-world"
done

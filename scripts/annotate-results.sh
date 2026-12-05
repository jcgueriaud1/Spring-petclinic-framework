#!/usr/bin/env bash
# Turns a Parity Check run's results into GitHub Actions annotations: the totals as a notice, each failing test
# (from the Surefire reports) as an error, and the end of the Maven log when no test ran.
# Usage: scripts/annotate-results.sh <run name> <maven log>
name="$1"
log="$2"
totals=$(grep -E '^\[(INFO|ERROR|WARNING)\] Tests run: [0-9]+, Failures' "$log" 2>/dev/null | tail -1 | sed 's/^\[[A-Z]*\] //')
if [ -z "$totals" ]; then
  tail_text=$(grep -E 'ERROR|Exception|FAIL' "$log" 2>/dev/null | head -15 | tr '\n' ' ' | cut -c1-1500)
  echo "::error title=$name: no test results::${tail_text:-no Maven log}"
  exit 0
fi
echo "::notice title=$name::$totals"
# the distinct root causes, which the per-test annotations below may cut off
cat target/surefire-reports/*.txt 2>/dev/null | grep -E '^Caused by: ' | sed 's/[[:space:]]*$//' | sort | uniq -c | sort -rn |
  head -5 | while read -r cause; do
    echo "::warning title=$name cause::$(echo "$cause" | cut -c1-1800)"
  done
for f in target/surefire-reports/*.txt; do
  [ -f "$f" ] || continue
  # each failure: the test, then its first lines (the failed step and the message), on one line
  awk '/<<< (FAILURE|ERROR)!/{if (f != "") print f; f=$0; n=12; next} n>0{f=f " " $0; n--} END{if (f != "") print f}' "$f" |
    while read -r failure; do
      echo "::error title=$name failure::$(echo "$failure" | tr -s ' \t' ' ' | cut -c1-1800)"
    done
done

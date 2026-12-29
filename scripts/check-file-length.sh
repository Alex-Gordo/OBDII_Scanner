#!/usr/bin/env bash
# Fails when a code file in the repository is longer than 200 lines. Third-party code is not checked.
set -euo pipefail
cd "$(dirname "$0")/.."

max=200
count=0
too_long=0
while IFS= read -r -d '' file; do
    [ -f "$file" ] || continue # Deleted, but not committed yet.
    count=$((count + 1))
    lines=$(awk 'END { print NR }' "$file")
    if [ "$lines" -gt "$max" ]; then
        echo "$file has $lines lines. The limit is $max, so split it."
        too_long=$((too_long + 1))
    fi
done < <(git ls-files -z --cached --others --exclude-standard -- \
    '*.kt' '*.kts' '*.java' '*.c' '*.cpp' '*.h' '*.hpp' '*.py' '*.sh' '*.swift' \
    ':(exclude,glob)**/third_party/**')

[ "$count" -gt 0 ] || { echo "No code files found."; exit 1; }
[ "$too_long" -eq 0 ] || exit 1
echo "All $count code files have at most $max lines."

#!/usr/bin/env bash
set -euo pipefail
base=${1:-origin/main}
failed=0

git rev-parse --verify --quiet "$base^{commit}" >/dev/null || {
  echo "$base [missing-base] Cannot compare with $base. FIX: run 'git fetch origin main'."
  exit 1
}

while read -r file; do
  [ -z "$file" ] && continue
  echo "$file [applied-migration] This migration is already on main and Flyway checks its content, comments included."
  echo "  FIX: run 'git checkout $base -- $file' and put the change in a new V<n>__<name>.sql."
  failed=1
done < <(git diff --name-only --no-renames --diff-filter=MD "$base"...HEAD -- backend/src/main/resources/db/migration)

while read -r commit; do
  [ -z "$commit" ] && continue
  echo "$commit [commit-attribution] The message credits a co-author or a tool."
  echo "  FIX: remove only that line from this commit message."
  failed=1
done < <(git log "$base"..HEAD --format=%h -i -E --grep='^co-authored-by:' --grep='generated with')

exit $failed

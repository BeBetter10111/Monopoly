#!/usr/bin/env bash
# Run from the ROOT of your Monopoly repository:
#   bash ../monopoly-update-3/apply.sh
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ ! -f pom.xml ] || [ ! -d frontend ]; then
  echo "Run this from the repository root (the folder with pom.xml and frontend/)." >&2
  exit 1
fi

# 1. Delete first (files that were committed in the wrong place).
while IFS= read -r f; do
  [ -z "$f" ] && continue
  git rm -q --ignore-unmatch -- "$f" || true
  rm -f -- "$f"
done < "$HERE/DELETED_FILES.txt"

# 2. Copy the new / changed files, keeping their folders (including .github/).
cp -R "$HERE/files/." .

echo "Done. Now check:"
echo "  mvn test"
echo "  cd frontend && npm install && npm run build"
echo "Then: git add -A && git status   (review before committing)"

#!/usr/bin/env bash
set -uo pipefail

payload=$(cat)
file_path=$(printf '%s' "$payload" | jq -r '.tool_input.file_path // empty')
[[ "$file_path" == *.ts || "$file_path" == *.tsx ]] || exit 0

root="${CLAUDE_PROJECT_DIR:-$(pwd)}"
module="rfr-gql-client"
rel="${file_path#"$root"/}"
[[ "$rel" == "$module"/* ]] || exit 0

cd "$root/$module" || exit 0

if [[ ! -x node_modules/.bin/tsc ]]; then
  printf 'Type checking of %s skipped: %s/node_modules is missing. Run `npm ci` in %s first.\n' "$module" "$module" "$module" >&2
  exit 2
fi

if output=$(npx --silent tsc --noEmit 2>&1); then
  exit 0
fi

printf 'Type checking of %s failed (npx tsc --noEmit). Fix the errors below:\n%s\n' "$module" "$output" >&2
exit 2

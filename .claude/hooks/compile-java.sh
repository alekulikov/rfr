#!/usr/bin/env bash
set -uo pipefail

payload=$(cat)
file_path=$(printf '%s' "$payload" | jq -r '.tool_input.file_path // empty')
[[ "$file_path" == *.java ]] || exit 0

root="${CLAUDE_PROJECT_DIR:-$(pwd)}"
rel="${file_path#"$root"/}"
settings=$(ls "$root"/settings.gradle* 2>/dev/null | head -1)
[[ -n "$settings" ]] || exit 0

project=""
IFS='/' read -ra parts <<< "$rel"
for part in "${parts[@]}"; do
  candidate="${project:+$project:}$part"
  if grep -qE "^[[:space:]]*include[^a-zA-Z0-9_].*['\"]$candidate['\"]" "$settings"; then
    project="$candidate"
  else
    break
  fi
done
[[ -n "$project" ]] || exit 0

cd "$root" || exit 0
task=":$project:compileTestJava"

if output=$(./gradlew -q --console=plain "$task" 2>&1); then
  exit 0
fi

printf 'Compilation of %s failed. Fix the errors below:\n%s\n' "$task" "$output" >&2
exit 2

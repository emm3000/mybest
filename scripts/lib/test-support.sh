set -euo pipefail

command -v timeout >/dev/null || { echo "timeout is not installed" >&2; exit 69; }
if [ -z "${IS_BOUNDED:-}" ]; then
  IS_BOUNDED=1 exec timeout -k 1 60 "$0" "$@"
fi

scripts=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd -P)
sandbox=$(cd "$(mktemp -d "${TMPDIR:-/tmp}/mybest-test.XXXXXX")" && pwd -P)
trap 'rm -rf "${sandbox:?}"' EXIT

while read -r variable; do
  unset "$variable"
done < <(compgen -e | grep -E '^(GIT_|GH_|HERDR_|CLAUDE_)' || true)
export GIT_CONFIG_NOSYSTEM=1 GIT_CONFIG_GLOBAL=/dev/null GIT_ALLOW_PROTOCOL=file GIT_CEILING_DIRECTORIES="$sandbox"
export GIT_AUTHOR_NAME=test GIT_AUTHOR_EMAIL=test@example.invalid
export GIT_COMMITTER_NAME=test GIT_COMMITTER_EMAIL=test@example.invalid
export HOME="$sandbox" PATH="$sandbox/bin:$PATH"

mkdir "$sandbox/bin"

write_stub() {
  { echo '#!/usr/bin/env bash'; cat; } >"$sandbox/bin/$1"
  chmod +x "$sandbox/bin/$1"
}

for command in gh herdr ps lsof kill sleep; do
  write_stub "$command" <<<'echo "unexpected call: $(basename "$0") $*" >&2; exit 70'
done

make_repository() {
  git init -q --bare -b main origin.git
  git init -q -b main MyBest
  mkdir -p MyBest/docs/agents
  cp -R "$scripts" MyBest/scripts
  git -C MyBest add .
  git -C MyBest commit -q -m "chore: start"
  git -C MyBest remote add origin "$PWD/origin.git"
  git -C MyBest push -q -u origin main
}

fails() {
  local status=0
  "$@" || status=$?
  [ "$status" -ne 0 ]
}

run_tests() {
  local test pid running="" failed=0
  for test in $(compgen -A function test_); do
    mkdir "$sandbox/$test"
    (
      set -E
      trap 'echo "failed: $BASH_COMMAND"' ERR
      cd "$sandbox/$test"
      "$test"
    ) >"$sandbox/$test.log" 2>&1 </dev/null &
    running+="$! $test"$'\n'
  done
  while read -r pid test; do
    if wait "$pid"; then
      echo "ok   $test"
    else
      echo "FAIL $test"
      awk '{ print "       " $0 }' "$sandbox/$test.log"
      failed=1
    fi
  done <<<"${running%$'\n'}"
  exit "$failed"
}

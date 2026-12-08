#!/usr/bin/env bash
# setup.sh [ref]: builds the test app from a commit (default HEAD) in its own worktree and makes a fresh work area.
#   tests/web/.cache/harness/rt  detached worktree at <ref>, built with installDist (the hooks are in the code; no patching)
#   tests/web/.cache/harness/w   work area: cwd/ (the app's working dir), libbase/ (library copy + tt_* fixtures), out/, xdg/
# The user's library/ is only read. Safe to rerun; it resets rt to <ref>.
set -euo pipefail
ROOT=$(dirname "$(readlink -f "$(git rev-parse --git-common-dir)")"); # the main checkout, also from a worktree
 C=$ROOT/tests/web/.cache/harness; H=$(dirname "$(readlink -f "$0")")
REF=$(git rev-parse "${1:-HEAD}")  # HEAD of the checkout this is run from
mkdir -p "$C/w/cwd" "$C/w/out" "$C/w/scripts" "$C/w/xdg"
git -C "$ROOT" worktree prune
if [ -d "$C/rt" ]; then git -C "$C/rt" reset -q --hard; git -C "$C/rt" checkout -q --detach "$REF"; else git -C "$ROOT" worktree add -q --detach "$C/rt" "$REF"; fi
python3 "$H/fixtures.py" "$ROOT/library" "$C/w/libbase"
# Audio fixture for tours with music: 60 s of the synthetic dance128 track (tests/web/make_tracks.py; nobody's music).
[ -f "$ROOT/tests/web/.cache/dance128.ogg" ] || python3 "$ROOT/tests/web/make_tracks.py" >/dev/null
[ -f "$C/w/scripts/m60.wav" ] || ffmpeg -v error -y -i "$ROOT/tests/web/.cache/dance128.ogg" -t 60 -ar 48000 -ac 2 "$C/w/scripts/m60.wav"
(cd "$C/rt" && ./gradlew installDist -q --no-daemon -x test 2>&1 | grep -v '^w:\|warning' | tail -5 || true)
echo "$REF" > "$C/w/BUILT_FROM"
echo "built $(git -C "$ROOT" log --oneline -1 "$REF")"

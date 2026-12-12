#!/usr/bin/env bash
# Build the site and publish it: videos and posters (<build>/tour/media) to the media server by rsync over SSH
# (MEDIA_SSH, served at build_website.py's MEDIA_URL), everything else to the liquid-lsd-site repo (GitHub Pages,
# liquid-lsd.greenjon.com) through greenjon-web's kit/publish_site.sh. rsync compares checksums, so only changed
# videos upload. The site repo holds no media.
# Usage: scripts/publish_site.sh [--squash] [--tours DIR] [--site-repo DIR]
#   --squash  replace the site repo's history with one commit
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
KIT="${GREENJON_WEB:-$ROOT/../greenjon-web}/kit"
SITE_REPO="$ROOT/../liquid-lsd-site"
MEDIA_SSH="gj@spaz.org:public_html/public/liquid-lsd-files/"
ARGS=()
TOURS=()
while [ $# -gt 0 ]; do
  case "$1" in
    --squash) ARGS+=(--squash) ;;
    --tours) TOURS=(--tours "$2"); shift ;;
    --site-repo) SITE_REPO="$2"; shift ;;
    *) echo "unknown option $1" >&2; exit 2 ;;
  esac
  shift
done

# The connection can be flaky: retry until it goes through. A stalled transfer is noticed (rsync --timeout, SSH
# keepalives) and restarted; rsync --partial resumes the file it was on, and -c skips files already there.
retry() {
  local n=1
  until "$@"; do
    [ "$n" -ge 100 ] && { echo "giving up after $n tries: $*" >&2; return 1; }
    echo "$(date +%T) attempt $n failed, retrying in 60 s: $1 ..." >&2
    n=$((n + 1)); sleep 60
  done
}
export RSYNC_RSH="ssh -o ServerAliveInterval=15 -o ServerAliveCountMax=4 -o BatchMode=yes"
export GIT_SSH_COMMAND="$RSYNC_RSH"

BUILD="$(mktemp -d)"
trap 'rm -rf "$BUILD"' EXIT
python3 "$ROOT/scripts/build_website.py" --out "$BUILD/site" "${TOURS[@]}"

# Media first, so the pages never link to a video that is not there yet.
retry rsync -rlc --delete --partial --timeout=120 --info=stats1,progress2 --chmod=D755,F644 "$BUILD/site/tour/media/" "$MEDIA_SSH"
"$KIT/publish_site.sh" "${ARGS[@]}" --exclude /tour/media/ "$BUILD/site" "$SITE_REPO" https://github.com/greenjon/liquid-lsd-site.git

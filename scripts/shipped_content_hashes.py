#!/usr/bin/env python3
"""
shipped_content_hashes.py — the list of every version of every factory preset, FX chain, transition, playlist and Style.

At startup the app brings unedited factory files in the user's library up to date (presets/FactoryContent.kt). A file is
unedited when its content is some version on this list. The script writes the list from git history plus the working copy.

Run it after changing factory content (defaults/, web/presets, web/fxchains): ./scripts/shipped_content_hashes.py
FactoryContentTest.everyBundledFileIsInTheShippedList fails while a current file is missing from the list.
--check writes nothing: it exits 1 when a current file is missing, 0 when the list is complete.

Lines are tab separated, paths are relative to library/:
  <look hash> <full hash> <path>   one shipped version; the look hash leaves out "name" and "tags"
  first <epoch seconds> <path>     when the path was first shipped
Entries already in the list are kept, so a squashed or shallow history loses nothing.

The hashing rules are in FactoryContent.kt too; change both together, then delete the list and run this again.
"""
import hashlib
import json
import subprocess
import sys
import time
from decimal import Decimal
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/shipped_content_hashes.txt"
KINDS = ("presets", "playlists", "fx_chains", "transitions", "transition_playlists", "styles")
WEB = {"web/presets/": "presets/", "web/fxchains/": "fx_chains/"}
WEB_SHIPPED = 1794514748  # 3ea7b52: the web-* files became the desktop's factory content
JSON_EXT = {"lsd", "lsdfxchain", "lsdtrans", "lsdtransplay", "lsdstyle"}
EXT = JSON_EXT | {"lsdplay", "png"}


def git(*args: str) -> bytes:
    return subprocess.run(["git", *args], cwd=ROOT, check=True, capture_output=True).stdout


def library_path(repo_path: str) -> str | None:
    """Where the build puts a repo file in library/, or None when it isn't factory content."""
    if repo_path.rsplit(".", 1)[-1] not in EXT:
        return None
    for src, dst in WEB.items():
        name = repo_path[len(src):]
        if repo_path.startswith(src):
            return dst + name[4:] if name.startswith("web-") and "/" not in name else None
    if repo_path.startswith("defaults/") and repo_path.split("/")[1] in KINDS:
        return repo_path[len("defaults/"):]
    return None


def canonical(v) -> str:
    if v is None:
        return "null"
    if v is True:
        return "true"
    if v is False:
        return "false"
    if isinstance(v, Decimal):
        s = format(v, "f")
        if "." in s:
            s = s.rstrip("0").rstrip(".")
        return "0" if s in ("-0", "") else s
    if isinstance(v, str):
        return f"s{len(v.encode())}:{v}"
    if isinstance(v, list):
        return "[" + ",".join(map(canonical, v)) + "]"
    return "{" + ",".join(canonical(k) + "=" + canonical(v[k]) for k in sorted(v)) + "}"


def short(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()[:16]


def hashes(path: str, data: bytes, web: bool) -> tuple[str, str] | None:
    ext = path.rsplit(".", 1)[-1]
    if ext in JSON_EXT:
        try:
            d = json.loads(data, parse_float=Decimal, parse_int=Decimal)
        except ValueError:
            return None
        if not isinstance(d, dict):
            return None
        if web:  # what shipWebContent in build.gradle.kts does
            d["name"] = d.get("name", "").removeprefix("web-") or path.rsplit("/", 1)[-1].rsplit(".", 1)[0]
            if "tags" in d:
                d["tags"] = [t for t in d["tags"] if t != "web"]
        look = {k: v for k, v in d.items() if k not in ("name", "tags")}
        return short(canonical(look).encode()), short(canonical(d).encode())
    if ext == "lsdplay":
        lines = [l.strip() for l in data.decode().splitlines()]
        data = "\n".join(l for l in lines if l and not l.startswith("#")).encode()
    h = short(data)
    return h, h


def main() -> int:
    versions: set[tuple[str, str, str]] = set()
    first: dict[str, int] = {}
    for line in OUT.read_text().splitlines() if OUT.exists() else []:
        if line and not line.startswith("#"):
            a, b, path = line.split("\t")
            if a == "first":
                first[path] = int(b)
            else:
                versions.add((path, a, b))

    current: set[tuple[str, str, str]] = set()
    for d in ("defaults", "web/presets", "web/fxchains"):
        for f in (ROOT / d).rglob("*"):
            repo = f.relative_to(ROOT).as_posix()
            path = library_path(repo) if f.is_file() else None
            h = path and hashes(path, f.read_bytes(), repo.startswith("web/"))
            if h:
                current.add((path, *h))
    if "--check" in sys.argv[1:]:
        missing = sorted({p for p, a, b in current - versions} | {p for p, _, _ in current if p not in first})
        for p in missing:
            print(f"missing: {p}")
        print(f"{OUT.name}: " + (f"{len(missing)} current files missing. Run scripts/shipped_content_hashes.py." if missing else "complete"))
        return 1 if missing else 0

    seen: set[tuple[str, str]] = set()
    history_first: dict[str, int] = {}
    for line in git("log", "--reverse", "--format=%H %ct", "--", "defaults", "web/presets", "web/fxchains").decode().splitlines():
        commit, when = line.split()
        for entry in git("ls-tree", "-r", "-z", commit, "--", "defaults", "web/presets", "web/fxchains").decode().split("\0"):
            if not entry:
                continue
            meta, repo = entry.split("\t", 1)
            blob = meta.split()[2]
            path = library_path(repo)
            if path is None or (path, blob) in seen:
                continue
            seen.add((path, blob))
            web = repo.startswith("web/")
            history_first.setdefault(path, max(int(when), WEB_SHIPPED if web else 0))
            h = hashes(path, git("cat-file", "blob", blob), web)
            if h:
                versions.add((path, *h))
    versions |= current
    for path in {p for p, _, _ in versions}:
        first.setdefault(path, history_first.get(path, int(time.time())))
    lines = [f"{a}\t{b}\t{p}" for p, a, b in sorted(versions)] + [f"first\t{first[p]}\t{p}" for p in sorted(first)]
    OUT.write_text("# Every shipped version of each factory file, and when each was first shipped.\n"
                   "# Generated by scripts/shipped_content_hashes.py; do not edit.\n" + "\n".join(lines) + "\n")
    print(f"Wrote {len(versions)} versions of {len(first)} files to {OUT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

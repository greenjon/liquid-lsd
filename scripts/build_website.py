#!/usr/bin/env python3
"""Build the Liquid LSD site into ./greenjon (gitignored; published by scripts/publish_site.sh).

Landing page: website/templates/index.html + website/assets.
Docs:         user guide only, built with MkDocs Material from docs/ into greenjon/docs/.
              Developer docs, release notes and the archive are left out of the public site.

Layout, the web ring strip, header and footer come from greenjon-web's kit (a sibling checkout, or $GREENJON_WEB).
Pages link root-relative (/docs/, /assets/...), as the site is served at the root of its domain.

Usage: python3 scripts/build_website.py [--out DIR]
"""
import argparse
import html
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent.parent
GITHUB_URL = "https://github.com/greenjon/liquid-lsd"
SITE_HOST = "liquid-lsd.greenjon.com"
SITE_URL = f"https://{SITE_HOST}"
# Videos and their posters are served from here, not GitHub Pages (bandwidth and repo size); the build writes them to
# <out>/tour/media/ and scripts/publish_site.sh rsyncs that folder to the server. Captions (.vtt) stay on the site:
# browsers refuse cross-origin caption tracks.
MEDIA_URL = "https://www.spaz.org/~gj/liquid-lsd-files"
PUBLIC_NAV_DROP = ("Developer Reference", "Operations & Tuning", "Release Notes")
STAGE_DROP = ("developer", "archive", "licenses", "release_notes.md")
KIT = Path(os.environ.get("GREENJON_WEB", ROOT.parent / "greenjon-web")) / "kit"
if not (KIT / "sitekit.py").exists():
    sys.exit(f"greenjon-web's kit not found at {KIT}: clone github.com/greenjon/greenjon-web next to this repo, or set GREENJON_WEB")
sys.path.insert(0, str(KIT))
import sitekit  # noqa: E402

SITE = sitekit.Site(
    id="liquid-lsd", name="Liquid LSD", host=SITE_HOST, icon="/assets/images/logo.svg",
    nav=[("Features", "/#features"), ("Tour", "/tour/"), ("Docs", "/docs/"), ("Source", GITHUB_URL)],
    cta=("Download", "/#download"),
    footer=f"""<p>Audio-reactive visuals for live performance. Free software under the <a href="{GITHUB_URL}/blob/main/LICENSE">GPL-3.0</a>.</p>
      <p><a href="{GITHUB_URL}">Source code</a> · <a href="{GITHUB_URL}/releases">All releases</a> · <a href="{GITHUB_URL}/issues">Report a bug</a> · <a href="/tour/">Guided tour</a> · <a href="/docs/">Documentation</a></p>""")




def clip_block(video: dict, chapters: list, rel: str) -> str:
    """HTML for the chapter clips of one tour video, inserted into the docs page it explains."""
    cards = "\n".join(
        f'<figure><video controls muted loop playsinline preload="none" poster="{MEDIA_URL}/{video["id"]}/{c["id"]}.jpg" src="{MEDIA_URL}/{video["id"]}/{c["id"]}.mp4"></video>'
        f'<figcaption><a href="{rel}tour/#{video["id"]}/{c["id"]}">{html.escape(c["title"])}</a></figcaption></figure>'
        for c in chapters
    )
    return (f'<div class="tour-clips">\n<p class="tour-clips-head">Watch: <strong>{html.escape(video["title"])}</strong> '
            f'&mdash; <a href="{rel}tour/">open the guided tour</a></p>\n<div class="tour-clips-grid">\n{cards}\n</div>\n</div>\n')


def inject_clips(stage: Path, tours: Path) -> None:
    """After the intro paragraph of each page, add the clips of the videos that explain it."""
    by_page: dict[str, list[str]] = {}
    for v in json.loads((ROOT / "website/data/tour.json").read_text()):
        chap = tours / v["id"] / "chapters.json"
        if not chap.exists():
            continue
        page = v["docs"].removeprefix("docs/").rstrip("/") + ".md"
        chapters = [c for c in json.loads(chap.read_text()) if (tours / v["id"] / "clips" / f'{c["id"]}.mp4').exists()]
        if chapters and (stage / page).exists():
            rel = "../" * (len(Path(page).parts) + 1)
            by_page.setdefault(page, []).append(clip_block(v, chapters, rel))
    for page, blocks in by_page.items():
        f = stage / page
        text = f.read_text()
        m = re.search(r"^# [^\n]*\n\n.+?\n\n", text, flags=re.S | re.M)
        at = m.end() if m else 0
        f.write_text(text[:at] + "\n".join(blocks) + "\n" + text[at:])


def stage_docs(stage: Path, tours: Path) -> None:
    shutil.copytree(ROOT / "docs", stage, ignore=shutil.ignore_patterns(*STAGE_DROP))
    index = stage / "index.md"
    text = index.read_text()
    # Cut the Developer Reference and Release Notes sections from the home page.
    text = re.sub(r"## Developer Reference.*", "", text, flags=re.S).rstrip()
    text = text.rstrip("-").rstrip() + "\n"
    index.write_text(text)
    inject_clips(stage, tours)
    (stage / "assets").mkdir(exist_ok=True)
    shutil.copy(ROOT / "website/assets/css/docs-clips.css", stage / "assets/docs-clips.css")


def build_docs(out: Path, tours: Path) -> None:
    cfg = yaml.load((ROOT / "mkdocs.yml").read_text(), Loader=yaml.SafeLoader)
    cfg["nav"] = [e for e in cfg["nav"] if not any(k in PUBLIC_NAV_DROP for k in e)]
    cfg.pop("exclude_docs", None)
    cfg["site_url"] = f"{SITE_URL}/docs/"
    cfg["repo_url"] = GITHUB_URL
    cfg["extra_css"] = ["assets/docs-clips.css"]
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        stage = tmp / "docs"
        stage_docs(stage, tours)
        cfg["docs_dir"] = str(stage)
        cfg["site_dir"] = str(out / "docs")
        conf = tmp / "mkdocs.yml"
        conf.write_text(yaml.safe_dump(cfg, sort_keys=False))
        subprocess.run(["mkdocs", "build", "-q", "-f", str(conf)], check=True)


def landing_section(steps: list, hero: dict | None) -> str:
    cfg = json.loads((ROOT / "website/data/landing.json").read_text())
    by_slug = {st["slug"]: st for st in steps}
    cards = []
    for f in cfg["featured"]:
        st = by_slug.get(f["slug"])
        if not st:
            continue
        cards.append(
            f'<a class="card action-card" href="/tour/#{st["slug"]}">'
            f'<video muted loop playsinline preload="none" data-loop data-src="{st["loop"]}" poster="{st["poster"]}"></video>'
            f'<span class="action-card-body"><strong>{html.escape(st["title"])}</strong>{html.escape(f["blurb"])}</span></a>')
    if not cards:
        return ""
    player = f'<div class="action-player">{facade(hero, "/", "Watch the overview")}</div>' if hero else ""
    return (
        '<section id="in-action" class="section"><div class="container">'
        '<h2>See it in action</h2><p class="section-lede">The real app.</p>'
        f'{player}<div class="grid">{"".join(cards)}</div>'
        f'<p class="action-cta"><a href="/tour/" class="btn btn-primary">Take the full tour ({len(steps)} chapters)</a></p>'
        '</div></section>')


def build_landing(out: Path, section: str, has_tour: bool) -> None:
    subs = sitekit.chrome(SITE) | {"{{GITHUB_URL}}": GITHUB_URL, "{{TOUR_SECTION}}": section}
    sitekit.write_page(ROOT / "website/templates/index.html", out / "index.html", subs)
    shutil.copytree(ROOT / "website/assets", out / "assets", dirs_exist_ok=True)
    pages = ["", "docs/"] + [
        f"docs/{p.parent.relative_to(out / 'docs')}/"
        for p in sorted((out / "docs").rglob("index.html"))
        if p.parent != out / "docs" and p.parent.name != "search"
    ] + (["tour/"] if has_tour else [])
    sitekit.finalize(out, SITE, pages)


def fmt_time(t: float) -> str:
    return f"{int(t) // 60}:{int(t) % 60:02d}"


def make_poster(clip: Path, dst: Path, dur: float) -> None:
    """Thumbnail for a chapter clip: a frame a few seconds in, when the UI has settled."""
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", f"{min(4.0, dur / 2):.2f}", "-i", str(clip),
                    "-frames:v", "1", "-vf", "scale=800:-2", "-q:v", "4", str(dst)], check=True)


def web_encode(src: Path) -> Path:
    """1080p30 H.264 web copy of a hero video, cached in tours/web-cache (the encode takes a while)."""
    cache = ROOT / "tours/web-cache"
    cache.mkdir(parents=True, exist_ok=True)
    st = src.stat()
    dst = cache / f"{src.parent.name}-{st.st_size}-{int(st.st_mtime)}.mp4"
    if not dst.exists():
        tmp = dst.with_suffix(".part.mp4")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(src), "-map", "0:v", "-map", "0:a?",
                        "-vf", "fps=30,scale='min(1920,iw)':-2", "-c:v", "libx264", "-crf", "30", "-preset", "slow",
                        "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "128k", "-movflags", "+faststart", str(tmp)], check=True)
        tmp.rename(dst)
    return dst


def copy_hero(out: Path, tours: Path, video: str) -> dict | None:
    src = tours / video / "hero.mp4"
    if not src.exists():
        return None
    media = out / "tour/media" / video
    media.mkdir(parents=True, exist_ok=True)
    shutil.copy(web_encode(src), media / f"{video}.mp4")
    shutil.copy(tours / video / "poster.jpg", media / f"{video}.jpg")
    (out / "tour/captions").mkdir(parents=True, exist_ok=True)
    shutil.copy(tours / video / "hero.vtt", out / "tour/captions" / f"{video}.vtt")
    return {"src": f"{MEDIA_URL}/{video}/{video}.mp4", "poster": f"{MEDIA_URL}/{video}/{video}.jpg",
            "vtt": f"tour/captions/{video}.vtt"}


def facade(hero: dict, prefix: str, label: str) -> str:
    """Click-to-load video player: only a poster until clicked, so the page stays light. [prefix] reaches the site root (captions)."""
    return (f'<div class="video-facade" data-src="{hero["src"]}" data-vtt="{prefix}{hero["vtt"]}" '
            f'style="background-image:url({hero["poster"]})">'
            f'<button type="button" class="video-facade-play" aria-label="{html.escape(label)}"><span>&#9654;</span> {html.escape(label)}</button></div>')


def build_tour(out: Path, tours: Path, hero: dict | None) -> list:
    """Interactive tour page at /tour/, generated from each video's chapters.json + captions.json.

    Each chapter plays as a whole (silent clips/<id>.mp4); the landing cards use the short loops/<id>.mp4 (only those
    are copied).
    Hero videos are not copied (the overview's web copy is, for "Watch the full overview").
    Returns the steps (empty = no rendered tours found, page skipped).
    """
    meta = json.loads((ROOT / "website/data/tour.json").read_text())
    featured = {f["slug"] for f in json.loads((ROOT / "website/data/landing.json").read_text())["featured"]}
    steps, nav, transcript = [], [], []
    for v in meta:
        src = tours / v["id"]
        if not (src / "chapters.json").exists():
            print(f"tour: skipping {v['id']} (no render in {tours})")
            continue
        chapters = json.loads((src / "chapters.json").read_text())
        captions = json.loads((src / "captions.json").read_text())
        nav.append(f'        <h3>{html.escape(v["title"])}</h3>')
        transcript.append(f'      <h3>{html.escape(v["title"])}</h3>')
        for ch in chapters:
            clip = src / "clips" / f'{ch["id"]}.mp4'
            if not clip.exists():
                continue
            dst = out / "tour/media" / v["id"] / clip.name
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy(clip, dst)
            dur = ch["end"] - ch["start"]
            make_poster(clip, dst.with_suffix(".jpg"), dur)
            loop = src / "loops" / f'{ch["id"]}.mp4'
            loop_rel = f'{MEDIA_URL}/{v["id"]}/{clip.name}'
            if loop.exists() and f'{v["id"]}/{ch["id"]}' in featured:  # only the landing cards play loops
                (out / "tour/media" / v["id"] / "loops").mkdir(exist_ok=True)
                shutil.copy(loop, out / "tour/media" / v["id"] / "loops" / loop.name)
                loop_rel = f'{MEDIA_URL}/{v["id"]}/loops/{loop.name}'
            caps = [
                {"start": round(c["start"] - ch["start"], 2), "end": round(c["end"] - ch["start"], 2), "text": c["text"]}
                for c in captions if c["chapter"] == ch["id"]
            ]
            i = len(steps)
            slug = f'{v["id"]}/{ch["id"]}'
            steps.append({"slug": slug, "vtitle": v["title"], "title": ch["title"], "docs": "/" + v["docs"],
                          "clip": f'{MEDIA_URL}/{v["id"]}/{clip.name}', "loop": loop_rel, "poster": f'{MEDIA_URL}/{v["id"]}/{ch["id"]}.jpg', "dur": round(dur, 2), "captions": caps})
            nav.append(f'        <a href="#{slug}" data-step="{i}"><span class="n">{i + 1:02d}</span>{html.escape(ch["title"])}</a>')
            rows = "\n".join(
                f'          <li data-step="{i}" data-line="{k}">'
                f'<time>{fmt_time(c["start"])}</time><span>{html.escape(c["text"])}</span></li>'
                for k, c in enumerate(caps)
            )
            transcript.append(f'        <h4 id="t-{slug.replace("/", "-")}">{i + 1:02d} · {html.escape(ch["title"])}</h4>\n        <ol>\n{rows}\n        </ol>')
    if not steps:
        return []
    full = ""
    if hero:
        full = ('<details class="tour-full"><summary>Watch the full overview</summary>'
                + facade(hero, "/", "Play the full overview") + "</details>")
    data = json.dumps(steps).replace("</", "<\\/")
    subs = sitekit.chrome(SITE) | {"{{NAV}}": "\n".join(nav), "{{TRANSCRIPT}}": "\n".join(transcript), "{{DATA}}": data,
                                   "{{COUNT}}": f"{len(steps):02d}", "{{FULL}}": full, "{{GITHUB_URL}}": GITHUB_URL}
    sitekit.write_page(ROOT / "website/templates/tour.html", out / "tour/index.html", subs)
    return steps


def default_tours_dir() -> Path:
    final = ROOT / "tours/out"
    return final if (final / "overview/chapters.json").exists() else ROOT / "tours/draft"


def main() -> int:
    global MEDIA_URL
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=str(ROOT / "greenjon"))
    ap.add_argument("--tours", default=None, help="rendered tour root (default: tours/out, else tours/draft)")
    ap.add_argument("--media-url", default=MEDIA_URL, help="where <out>/tour/media/ is served (a file:// URL previews locally)")
    args = ap.parse_args()
    MEDIA_URL = args.media_url.rstrip("/")
    out = Path(args.out).resolve()
    if out.exists():
        shutil.rmtree(out)
    out.mkdir(parents=True)
    tours = Path(args.tours).resolve() if args.tours else default_tours_dir()
    build_docs(out, tours)
    hero_video = json.loads((ROOT / "website/data/landing.json").read_text())["hero"]
    hero = copy_hero(out, tours, hero_video)
    steps = build_tour(out, tours, hero)
    n = len(steps)
    build_landing(out, landing_section(steps, hero), bool(n))
    print(f"Tour page: {n} chapters.")
    print(f"Site built in {out}; media in {out / 'tour/media'} for {MEDIA_URL}. Publish with scripts/publish_site.sh.")
    return 0


if __name__ == "__main__":
    sys.exit(main())

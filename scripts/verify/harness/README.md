# Scripted in-app checks

Drives the real app through `--tour` and checks what it reports. It builds from any commit with no patching, because the hooks are part of the app (see `docs/developer/tour_renderer.md` › Verification hooks).

```
scripts/verify/harness/setup.sh [ref]          # build tests/web/.cache/harness/rt at ref (default HEAD), fresh work area
python3 scripts/verify/harness/run.py <cases> [case...] [--again] [--battery]
python3 scripts/verify/harness/condense.py     # .planning/app-checklist-short.md: only what is left for you
```

- **Cases** are modules in `cases/` (or on `CASE_DIR`, e.g. `scripts/verify/round8`). Each defines `CASES` (a `dsl.B` step builder per case), `CHECKS` (assertions on the parsed run), and optionally `SETUP`, `ENVS` and `KEEP_LIB`. See `round8/cases12.py` for examples.
- **Isolation:** each case gets a fresh copy of `w/libbase` (your `library/` plus `tt_*` fixtures from `fixtures.py`) and its own XDG dirs. Your files are only read.
- **Results:** `tests/web/.cache/harness/results/<cases>.jsonl`, one line per case run: build commit, pass/fail lines, warnings, and the labels shortened to fit (`clips`). A case that already passed on the same build is skipped, so an interrupted run picks up where it stopped.
- **Power:** GPU renders (NVIDIA via PRIME offload, NVENC) refuse to start on battery, and a run stops between cases when the charger is pulled.
- **Music:** `tests/web/.cache/harness/music.json` lists the real tracks used for the audio checks (local paths, never committed).
- **Review packs:** `review.html` is a local review page. Copy it next to a `manifest.json` (`{pack, built, items:[{id, checklist, section, title, ask, media:[{src, caption}]}]}`) and its clips/contact sheets, serve that folder (`python3 -m http.server`) and open it. Mark each item OK / Not OK with an optional note; **Export verdicts** saves `verdicts.json`; `apply_verdicts.py verdicts.json` turns it into `.planning/review-verdicts-<pack>.md` (Not OK first, with notes), from which the checklist is ticked. Build packs with `make_pack.py <pack>` (rolls, music, fxrolls, reels, views; `all` = every built pack in one page with a Section filter).

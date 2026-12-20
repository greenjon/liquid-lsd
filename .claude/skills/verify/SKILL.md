---
name: verify
description: Check a Liquid LSD change in the running desktop app or web TV and show evidence. Use after a change to UI, rendering, sources, FX or web/, before calling it done.
---

# Verify a change

1. Run `scripts/check.sh`. Stop and fix if it fails.
2. Exercise the changed part, plus one case that should fail or do nothing (empty list, missing file, wrong drop target).
3. Look at the result yourself, then report it with a screenshot or the exact output.

## Desktop app

- Work in a throwaway worktree with a copy of `library/`, so the user's presets are never touched.
- Prefer a tour render (`--tour`). It drives the real UI, and `--tour-hashes` gives exact picture comparisons.
  Examples are in `scripts/verify/` and `tours/`.
- For the real app use Xvfb. Unsetting `WAYLAND_DISPLAY` is not enough, because GLFW still finds the desktop: also set
  `XDG_SESSION_TYPE=x11` and point `XDG_RUNTIME_DIR` at an empty directory. Confirm the window with `xdotool search` on the
  Xvfb display before sending any input, or clicks land on the user's screen.
- Check the laptop is on mains power before long GPU runs.
- Stop only processes you started, by PID. Other agents run here too.

## Web TV

- Use the light checks that fit the change: `web/checks/ui_check.mjs`, `embed_check.mjs`, `lite_check.mjs`, `tape_check.mjs`.
- Ask before running `render_check.mjs` (overheats the laptop).

## Record it

Update the matching item in `.planning/app-checklist.md`: what was checked and what is left for the user. Merge into the
existing item instead of adding a new one. Never tick a box for something only the user can judge, such as look or feel.

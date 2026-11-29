# Web TV picture modes + control cleanup (plan)

Status: built 2026-11-28, all five phases (TV v72); unseen by the user (see app-checklist 16e). TV-only (spaz.org/tv;
the Spaz Radio app's copy of the TV gets it at its next sync). Differences from the plan as written below: the saved
VIDEO choice stays in `lsd.visuals` (new value `off`) instead of a new `lsd.picture`; MOTION's key is `O` (`A` is
AUDIO INPUT); VIDEO, MOTION, REDUCED MOTION and BIG GPU SCENES went to a new PICTURE menu page so TV fits without
scrolling. Left open: FULL+SLIDES as the slow-device fallback (user to try first).

## Goal

Five picture choices from two cabinet switches, and far fewer settings.

| VIDEO     | MOTION     | Picture                                                       |
|-----------|------------|---------------------------------------------------------------|
| OFF       | (disabled) | Radio card: show, track and next show. No drawing at all      |
| COLLAGE   | ANIMATED   | Today's lite collage                                          |
| COLLAGE   | SLIDES     | One still collage per TIME period                             |
| FULL      | ANIMATED   | Today's Liquid LSD visuals                                    |
| FULL      | SLIDES     | One still of the scene per TIME period                        |

Decisions (user, 2026-11-28):
- TIME keeps 8/16/32/64 bars in SLIDES too (8 bars ≈ 16 s).
- Still change: the new still cuts in on the bar and the old one fades out over it in 2 beats
  (`SLIDE_FADE_BEATS`; try 4 as well). A plain hard cut is acceptable.
- COLLAGE during a live desktop show is allowed: it quietly follows the viewer's choice. OFF works when live too.
- FULL+SLIDES as the automatic slow-device fallback: try it first, decide later. The fallback stays COLLAGE+ANIMATED for now.
- Radio card for OFF is fine for now (may change later).

## Scope: the TV's controls only, not the engine

The Liquid LSD Android VJ app drives roll, auto roll, effects, follow, background mode and next chain through
`window.LSD` (web/embed.js → LsdControl.kt, ControlPanel.kt). Those stay working: we remove the TV's buttons,
keys and menu rows, not the autopilot features. The TV just stops loading saved values for them and always runs
the defaults (random effects, follow on, BG changes with scenes, random background, auto roll off).

## Phase 1: removals (shippable alone)

- Cabinet: remove the FX and ROLL buttons ([web/index.html](../web/index.html) scene panel) and their handlers. Remove keys E and R.
- MENU, SCENES page: remove TIME, AUTO ROLL, FOLLOW MUSIC, EFFECTS, BACKGROUND and BG CHANGES. SPAZ LOGOS moves to TV,
  so the SCENES page goes away.
- MENU, SOUND page: remove REACT (the knob stays).
- Startup: stop reading `lsd.autoRoll`, `lsd.follow`, `lsd.effects` and `lsd.bgMode`. Apply the defaults and
  delete those keys, so a viewer with an old non-default value gets the defaults back.
- RESET: new help text and a shorter list.
- About/keys page: drop E and R, and add the new keys (phase 2).

## Phase 2: VIDEO switch (OFF · COLLAGE · FULL)

- One `pictureState` / `setPicture('off'|'collage'|'full')` takes over lite.js's on/off (`liteState`, `setVisuals`).
  lite.js keeps the collage. The 3-way switch decides which part runs.
- Saved setting: `lsd.visuals` becomes `lsd.picture` = `{ video, motion }`. Migrate the old values:
  'lite' → collage, 'lite-auto' → collage (auto), 'full' → full.
  The address keeps `?lite=1/0` and gains `?video=off|collage|full`. index.html's inline preload reads the same.
- OFF: pause the renderer (the existing `pause()`/`run()`) and the collage. Keep lite.js's 20 Hz `tick()` running so
  beat tracking, the beat LED, the watchdog and sync keep working. Show the radio card: an HTML layer in
  `#tv-screen-area` with the source badge (JUKEBOX/LIVE SHOW), the show or tape name, the track and the next show,
  in the theme's colours. Chat, tapes, SCHED, EQ and volume keep working.
- Locked (greyed) in OFF: HOLD, TIME, REACT, the CH rocker and MOTION.
- Cabinet: a new 3-position slide-switch component in both themes, in the space FX left. Clicking a position or
  dragging both work; it has `role="radiogroup"` and a hover title.
- Menu TV page: VIDEO row (◀ ▶ through the three) in place of VISUALS. Browsers that can't draw the full visuals
  show `FULL (NOT HERE)` and skip it.
- Key V cycles VIDEO.
- OSD message on change: `VIDEO: COLLAGE · SLIDES`, etc.

## Phase 3: MOTION switch (ANIMATED · SLIDES) and collage slides

- A 2-position switch in the space ROLL left. Greyed when VIDEO is OFF. A menu row on the TV page. Key A.
- Collage SLIDES (lite.js): every TIME period, on the bar, build one static arrangement: a sky, 1 to 3 photos,
  maybe a logo (if SPAZ LOGOS is on), at random angles and sizes, with no animations or beat pulses. Cut it in and
  fade the old one out over `SLIDE_FADE_BEATS`. Load the pictures for the next still during the current one.
- TIME, HOLD and CH now work in collage (today they are locked in lite): TIME sets the still length, HOLD keeps
  the still, CH ▲▼ gives a new still now. Collage ANIMATED keeps today's behaviour (TIME locked).

## Phase 4: full-visuals slides (renderer)

- The autopilot runs as normal (scene picks and switch beats), but the renderer draws nothing between stills.
  The canvas keeps showing the last frame when nothing is drawn.
- Before each switch beat (`nextSwitchBeat`), warm the incoming scene up offscreen for about 1.5 to 2 s with
  the live audio, so feedback and frameloop scenes have built up. On the bar, draw it to the screen and fade
  the frozen old still out over `SLIDE_FADE_BEATS` (a blend of the held texture over it). Then stop drawing.
- While no frame is drawn, the audio tick runs as in OFF. Look at how the background line, the logos layer,
  snow/no-signal and the title cards behave in SLIDES.
- HOLD keeps the still. CH gives a new still on the next bar. REACT shapes the still, so it stays enabled.
- Measure it: GPU and CPU time per minute against ANIMATED on the laptop (lightweight, not render_check.mjs).
- Later: try FULL+SLIDES as the slow-device fallback in place of COLLAGE, then decide.

## Phase 5: tests, docs, release

- Update web/checks/ui_check.html, web/checks/lite_check.mjs and web/tools/viewer_controls.test.mjs. Add checks for
  the switch states, the locks, saved-setting migration and the slide timing.
- Docs: user guide (web TV section), docs/developer/web_subsystem.md (plus its generated HTML), tooltips, the
  about/keys page, and both release-notes files.
- Bump TV_VERSION in web/ui.js. Publish only after the user OKs it (this is a big change, not a small one).
- Spaz Radio app: sync its copy of the TV (`spazradio/lsd-visuals/src/main/assets/visuals/`) in its next release.
  Check that the embed's narrow layout fits the new switches.
- Add the unseen items to .planning/app-checklist.md.

## Open details (small, can be settled while building)

- Switch labels and keys: VIDEO (V), MOTION with ANIMATED/SLIDES (A). M, S and P are taken.
- Whether VIDEO belongs next to PWR/volume (a TV-level control) rather than in the scene panel.

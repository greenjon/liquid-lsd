# v1.0 automated verification plan (2026-12-08)

Goal: shrink `.planning/app-checklist.md` (245 open boxes, ~45 pages) to what only you can judge or only hardware can show, and make that remainder fast to do.

Every item goes in one of five buckets:

| Bucket | Meaning | Who closes it |
|---|---|---|
| **A** auto-mechanics | Scripted tour case asserts state, files, tooltip text, layout | Automation ticks it (with an `auto` note) |
| **M** auto-measure | Numeric check on frames/timings/audio: blank, flicker, seams, jumps, frame time, memory, contrast, beat offset | Automation ticks it if within threshold; flags otherwise |
| **R** review pack | Taste ("looks good?", "too busy?") | You, from a gallery of clips/contact sheets with a yes/no/note button: minutes, not an app session |
| **D** device | Twister hardware, phone, iPhone, Mac, Windows, OBS, projector, real relay/chat | You, in short scripted sessions |
| **X** drop / decide / chore | Obsolete, a decision with no test, or a release chore | You decide; I do the chore |

## Decisions (2026-12-08)
1. Test hooks move into `main` for good (tour-only, `LSD_*` switches): done on branch `harness/tour-hooks`, see `docs/developer/tour_renderer.md` › Verification hooks. Harness: `scripts/verify/harness/` (`setup.sh` builds `tests/web/.cache/harness/rt` from any commit; `run.py <cases>` resumable, refuses battery).
2. Automation may tick items it fully verifies (with an `auto` note).
3. Music: picked from `~/Music/techno` (Mixxx beatgrids as reference).
4. Windows + macOS: GitHub runners for both (Spout/Syphon loopback, Java Sound, FFmpeg); you check Windows yourself later by dual boot. No Mac hardware: "macOS untested on hardware" in the release notes.
5. MIDI phase 5 slice 1 moves to v1.1.

## Progress (update after each wave)
- Done: H1-H3, H5 partly, H7, H8 (harness, `run.py`, `condense.py`, review page); wave w1 views x sizes x themes, w2 die rolls per source, w3 real-music section timing (`cases/`); web TV headless checks + Playwright specs on v85.
- MIDI (wave 3 priority), 2026-12-09: the FX-queue CC question was three bugs, all fixed with tests: d8184c0 (presses cleared before read), 0c863b6 (MIDI Learn timeout clock under simulated time), afec62d (A/B + BG queue presses dropped with Auto off). `tw_fxq_midi`, `tw_fxq_learn`, `c_midi_plus3` pass at afec62d.
- Harness gotcha: tour mode opens MIDI only with `LSD_FAKE_TWISTER=1` (automatic for `tw_*`/`xt_*` cases; others need `ENVS`), and the fake Twister's profile takes events while browsing, so generic-controller tests pass `param='nanoKONTROL2'` on `midi` steps.
- The other 10 failing `round8/cases12` cases also failed in round 8 and are interpreted in `round8/notes.md` (discovery cases, known limits); not regressions.
- H4, 2026-12-09: no virtual ALSA port without root (Java Sound sees rawmidi devices only; `snd-virmidi` needs modprobe). Instead the tour `midi` step sends real `ShortMessage`s through the device receiver (45ed344): parsing and the CV tables run as for a device. All MIDI/Twister cases rerun: pass except the two known discovery cases, now rewritten (`tw_learn_three` passes; `tw_quick_master` is Shift+tap by design).
- Overnight 2026-12-09, review packs (GPU, on mains), all checks pass unless noted:
  - w4 `w4_fxrolls`: 29 effects x 8 deck-die rolls, 8 transitions x 8 die rolls mid-fade (140/140). Pack `fxrolls`. Dim rolls flagged on kaleidoscope (2 of 8 nearly empty) and luma_key (1).
  - w5 `w5_reels`: 21 source reels, 40 s with sound across a real drop (63/63). Pack `reels`.
  - w6 `w6_fxsheets`: Wallpaper 17 groups, Gasket 6x6 Sides x Per Vertex (720p and 1080p) + clips. Pack `fxsheets`.
  - w8 `w8_responses`: 29 effect + 8 transition response clips around a real drop, Metaknob 0/50/100 % sheet (112/112; every Metaknob changes the picture). Pack `responses`.
  - w1 rerun with widget rectangles; `contrast_views.py` (about 110 widgets under 3:1 per size/theme, an estimate). Pack `views` (dark | light side by side, rings).
  - w7 `w7_tips`: tooltip sweep, 619 widgets in 21 views; table in `results/tooltips_*.tsv`.
  - Web: `tests/web/audit_items.spec.ts` (made-up ?tape=, MENU pages, ? page V/O, chat joins only on C, AUDIO ONLY) all pass.
  - Pack `all` = every pack in one page with a Section filter: `cd tests/web/.cache/harness/review/all && python3 -m http.server 8765`, open http://localhost:8765/review.html, Export verdicts, then `scripts/verify/harness/apply_verdicts.py verdicts.json`.
- w9 `w9_items` (2026-12-09): default chain linking (AUTO reads Linked, UNLINKED unlinked), middle-click (Super Knob unchanged, focused knob back to default), focus on/off keeps values: all pass, ticked. New tour actions `mclick`, `mark`.
- w10 `w10_items`: undo after Library actions (matches the docs; the checklist item's text predated undo for loads/queues), Super Knob tap / Shift + tap, replacing a focused effect, session restore across a restart (17/17). Six items ticked, one partly.
- w11 `w11_flash`: feedback / trail effects back from bypass, Dry/Wet 0 and FX ON off show no stale frame (27/27; correlation against the old picture, since pixel distance can't tell black from Mandala). iMouse fixed by code.
- §5 off-air half rate: new unit test `DeckRenderBudgetTest` (7) covers level 0, master 0, BG 0, preference off, streamed PV full size; two items ticked.
- w12 `w12_items` fx_shortlist_tip (4/4): tooltip position and Ctrl+wheel into favorites work; finding: multi-category effects switch the walk's category (question in the checklist).
- w12 save_rename_list (3/3): saved and renamed presets show in Sources at once and stay. Unit tests added: ClockKnobFeedTest beats per bar 2..8.
- w13 `w13_lfo` lfo_one (2/2): one LFO per parameter on the stock sources, no Modulator 1/2 headers. Aside: Mutant Automaton shows as "Cyclic mutant" in the app.
- w12 restore_factory (3/3): Restore adds deleted factory items, overwrites nothing. Bug found and fixed (e729918): its result message was never shown; now a toast (RestoreSummaryTest). Code-checked: Video Export close while waiting.
- Web: `audit_items.spec.ts` + SLIDES HOLD across a live start (16f, ticked) and VIDEO/MOTION during live (16e, partly).
- Pack `all` rebuilt with reels, fxsheets and responses: 210 items.
- Later the same night: unit tests added for the off-air budget, the clock knob's bar flash, multi-target Metaknob placement and the Restore message; full suite 1515/1515 at the end. Findings waiting for a decision are marked "Left for you" in the checklist: FX shortlist walk across categories (§6), section-modulator exceptions on five newer sources (§9b), "Cyclic mutant" display name (§9).
- Next: the A waves by section (§1-§9c items with no auto notes), CI loopback for Spout/Syphon.

## Phase 0: harness (prerequisite, ~half a day)

H1. **Test build at HEAD.** The rt worktree is at 8a9a458, 114 commits behind, and needs six probe scripts (2-6, 8) re-applied by string patching, which will have drifted. Recommendation: move the probe features into `main` once, all behind tour mode / `LSD_TOUR_*` env vars (arrow/home/end keys, `chars`, `TOUR_TIP`, `LSD_TOUR_PERSIST`, `LSD_TOUR_STARTUP`, `audit_chain`, `midi_map_range`, async scans). Then any checkout is a test build and the harness stops rotting. Unit-tested, no effect outside `--tour`.

H2. **One runner.** Merge `round6/ops6.py`, `round8/ops8.py` and `dsl.py` into `scripts/verify/harness/` with resumable results in `tests/web/.cache/verify/` (survives reboot), case files per checklist section, power check (GPU cases refuse on battery), NVIDIA env, Xvfb + Wayland-trap guards, `DISPLAY` guard for xdotool.

H3. **Clip/elision log** (`LSD_TOUR_CLIP`): log every label drawn with "..." or wider than its cell. Closes the many "fits at 1280x720 / nothing clipped / whole names" items by a run at 1280x720 and 1920x1080 in both themes.

H4. **Real MIDI path.** A virtual ALSA sequencer port (python-rtmidi, no root, no hardware) so MIDI goes through the app's real input code, not tour injection. Settles the open "MIDI CC doesn't step the FX queue" question (harness limit or bug) and covers Learn-capture items. Extend the existing simulated Twister onto it (SysEx native mode, LED/ring readback).

H5. **Pixel metrics lib.** Collect `sweep.py` (round2), `contrast.py` (round5) and the roll dud flags into one module: blank/flat/dark/white %, flicker (frame-diff spikes), tile-seam detector, outline colour sampler, alpha-over-time (breathing), first-frame pop at fade/enable.

H6. **Music-driven renders.** Offline render (Render Video Offline path) with a chosen track gives deterministic frames synced to sound. Track set: the synthetic dance128/dnb174 plus 6-10 of your tracks with a clear breakdown + drop, picked from your Mixxx library (its beatgrids serve as ground truth for beat/downbeat measurements).

H7. **Review console.** A local page (`tests/web/.cache/review/index.html`): one card per R item with the checklist question, a 10-20 s clip with sound or a contact sheet, and OK / Not OK / note. It exports JSON that I merge into the checklist (ticks, notes, follow-up fixes).

H8. **Condensed checklist.** Each item rewritten to just its leftover ("Left for you: X"), history moved to the done file. Regenerated after every wave.

## Phase 1: triage per section

Short names; "close" = automation already did everything, only an old "seen by you" remains: I tick it with its auto note unless you say otherwise.

### 1. Library and browser (16)
- A: Save As folder dropdown (FX slot, chain, transition); playlist folders (drag onto folder, rename, delete, nest); Queues ⋮ controller stepping (sim Twister); divider double-click reset; mixed-drag label text (new); drag-to-edge autoscroll (scroll offset changes); Q/Shift+Q border flash (pixel sample, both themes); controller cursor reaching BG/FX queues with items; shuffle order after undo; Macros tab Load; `.lsdfx` rule tooltips + guide text; Edit slot drop; external video drop (generated test .mp4); unsaved prompt Preferences tooltip; Video Export closed during the prompt (no export starts).
- A with a probe: Missing items Find / Locate... (stub the native file dialog with an env path).
- A: rename + garden thumbnail present.
- R: Add to Playlist (close), queues-off look (screenshot).

### 2. Slots, pair view, Edit (14)
- A: bound-slot outline / tab line / border colour (pixel sample vs row colour); Master pair browses Master FX until the transition is touched; Transitions pair Params; applied row tint; Learn in pair view; monitor toggle + tooltip (new, unseen); Edit pair rows + gears; rail labels (H3) + gears; FX tab one-open / Dry/Wet / chevron; readable names, Properties never empty, sentence case, selector fits, Max not cut (H3 + audit_state); loads not undoable; Edit exits + restart (`LSD_TOUR_PERSIST`).
- M + R: breathing (alpha never 0, period, paused grey; plus one 10 s clip for "annoying?").
- D: real Twister send opening the pair (sim covers logic).

### 3. Perform / Transitions / Clock rows (9)
- A: knob captions (H3); beats-per-bar dots + clock flash; SNAP / first-TAP maths (injected taps); bar-length LFO jumps once; Clock QUEUE lit state on BG/TRN; FX slot rows die + focus + Twister shades (sim LED out); Chain view on the sim Twister.
- A, priority: MIDI CC → FX queue step through H4. If it fails on the real input path, it's a bug.
- M: Downbeat Auto on real tracks vs Mixxx downbeats, per genre.
- R: button bevels (gallery of every button type, both themes); Chain view's source row "reads OK".
- X: RAND block missing at 1280x720: your decision. Narrow window: close.
- D: Chain view on the real Twister.

### 4. Sources (11)
- A: badge narrow (use a non-Flame preset); Browse info column + "Plays:" hover; missing source (rename a real user shader + Rescan, row tooltip, session restore); External video Save greyed + stream released (receiver count in the private PipeWire lab); Shader Locations Add Folder + Rescan (folder dialog stub); `iMouse` (cursor moves, frame diff 0); upgrade over the last release zip with an edited shader (`round5/upgrade.py`, on a zip built from HEAD).
- M: Deck Zoom vs source Zoom differ (frame diff); Cymatics thin lines vs blobs (bright-pixel fraction), Pitch Follow on a melodic track (figure changes vs note changes).
- R: Cymatics clip reel (plates, Mode M sweep, Mode Mix, water, bass-climb default, every-8-beats busyness).
- Close: Deck Zoom reset.
- D (passive): an hour on your real NVIDIA desktop. Just leave the app running during the review session and read the memory at the end.

### 5. Off-air decks (8)
- A: level 0 / master 0 / BG 0 half rate (monitor change counts); PV half size, full size when shared (PipeWire lab readback size); half-rate preference off.
- M: no hitch fading back (frame-time trace).
- CI: Spout and Syphon loopback tests on the GitHub Windows/macOS runners (share Master, read it back with the same JNI, check orientation and content), plus a 30-min Syphon memory run on the macOS runner.
- D: OBS reading PipeWire (gst already verified); Resolume/OBS on Windows/Mac if you have the machines.
- X: simulations at half speed off-air: your call (R clip to help).

### 6. FX chains (12)
- A: dirty • on Metaknob target change; slot-name shortlist tooltip; middle-click; Clear with FX refreshes knobs; replace with fewer params; FX queue tooltips (new text).
- M: feedback/trail stale frame after bypass / 0% / FX off (first frame vs stale frames); Wallpaper and Gasket seams (tile-seam detector), flicker, Gasket rim shimmer at 1080p (temporal variance at the rim).
- R: Wallpaper 17 groups sheet + hex window; Gasket Sides × Per-Vertex sheet, Bend/Twist clips.
- Close: FX ON across restart.

### 6b. Factory content (4)
- A: Restore adds, nothing overwritten.
- M: fresh install frame rate.
- R: presets on desktop vs web TV side by side, same track (Playwright renders the web TV, offline render the desktop); fresh-install mix + four toasts.
- X: re-rendering tours moves to §17.

### 7. Super Knob and Metaknobs (15)
- A: Focus Mode knob 1; amber pickup button + tooltip; not yanked back from Edit/MIDI/target edit; old Auto setting → Linked; every zone × curve (sampled against the formulas); `(0)` wording + tooltip; Dry/Wet owner blocks macro/MIDI/OSC (oscsend + H4); Focus from Edit block; Super Knob tap vs Shift+tap (sim); exponential rate params, ⟲ default; multi-target start position; knob order after reload; Save/Remove Default tooltips.
- R: ISF auto-bind "sensible" (each filter at Metaknob 0/50/100% sheet); Perform/pair knob layout screenshot.
- Close: missing target.

### 8. Macros, learn, locks (19)
- A: three Learns + Esc, capture from a real (virtual) port (H4); suspension caption in the MIDI and OSC tables; Initial Range on knob-driven value moves other targets; Metaknob-driven row look (pixel + screenshot); one selection on knob click; Beat Division label popup; MASTER chip click; reorder modulators keeps bindings.
- R: name-validation message in the light theme.
- Close (all done in round 5): broken profile, big library, 2-hour render, range locks, FX-bank read-only, typed value with curve, macro-bank import.
- D: OSC from a real phone (UDP already covered: suggest close); Java Sound on Windows/Mac; FFmpeg on Windows/Mac.
- X: bundle LGPL FFmpeg or not.

### 9. Modulators and sequencer (13)
- A: one LFO per parameter (headers, mute/unmute trace equality, Mode Off/AM/PM/Add, mapping label); old settings turn sequencer on; bar editor scroll/double-click/Shift; Fill, Snap, Euclid Rotate, keyboard; Length/Phase/Offset/Step Hold/Glide grey/ghost steps/bypass dim; Auto re-roll + morph; Ctrl+Z on Audio and MIDI CC; Modulation Range on all four kinds; Base/Amount Learn + sim Twister; range dice modes; older preset loads in Ends, clean.
- M: 15-minute speed/period sweeps never jump (parameter phase trace, not pixels).
- Close: Clock Unit.

### 9b. Audio response (13)
- A: AGC readout, Input Trim, amber "too quiet" line (offline feed at levels); Audio slots same band + reload; Audio Invert in Section, save/reload, copy/paste; FX Save as Default round trip, Vortex transition shows its own response; fresh stock transition clean, Save as Default without restart.
- M: breakdowns stay calm and drops hit on your real tracks; Drop timing vs the bass return; Audio Response leaves BPM alone (PipeWire lab live feed at 0/100/200%); FX at Metaknob zero don't move (frame diff); no pop on the first frame of each transition's fade.
- R (one reel each, every clip through a breakdown and drop): stock section responses per source; effect drop pile-up; Mandala and the source recipe batches; FX responses batches 1+2 plus bypassed alternates; transition responses mid-fade.
- X: Fractal Flame recipe (Flame is out of release builds since 2026-12-03); Modulation tour re-render → §17.

### 9c. Random by default (8)
- A: range slider on a knob-driven param; Metaknob never moves on a roll; Ctrl+Z restores FX values; Rand All rolls Master FX and the transition; transition die leaves range-less inputs alone, knobs 2-4 move.
- M: stepped values switch once in a Rand sweep (value-used log); dud detector on 40 rolls per source and per effect. **Known open issue: Cyclic CA noise-only rolls**, fix before review.
- R: contact sheets per source batch, per effect batch, transition rolls mid-fade. Replaces pressing the die yourself 300+ times.
- Close: on by default (only "suits you?").

### 10-12. Mixer/output, discrete, Flame (5)
- A: knobs + MIDI during export (H4); Shadertoy `audioFFT` / `iChannel0` reacts (diff with and without audio); DISCRETE ring ticks (pixel), ISF `STEP` (a test shader).
- D: output on a projector / named monitor under Wayland.
- X: §12 Flame: out of release, move to v1.1.

### 13. Generators (13)
- M: per new/heavy source, blank/flicker/frame time on the A2000 and the Intel GPU (one table); Voronoi Dive handover jump; Superformula crossfade length; Kuramoto drop lock (phase coherence value); speeds with LFO/audio never jump; spectrogram burn/quiet levels (-20 dBFS track).
- A: third-party Vidvox ISF set registers from a user folder (an old tour-build failure, investigate) and reacts to audio; multipass sources unchanged (frame hash vs baseline).
- R: one reel per source (mandelbox, kifs, kifs_storm, icosahedral, reaction_diffusion, lenia, mutant automaton, kuramoto, superformula 2D/3D + glass, voronoi shape/weight, voronoi dive, escape time turbulence + hybrid rules, spectrogram/scope), each with the specific questions from the checklist on the card.
- X: iGPU frame-time acceptance (the table makes it a quick call); Gyroid's hard cut through walls.

### 14. Twister hardware (11)
- The sim already covers the logic of all 11. D: one ~20-minute scripted hardware session (a printed list, in order, one line per item: what to do, what you should see).

### 15. Light theme (4)
- M: contrast table of every view (rerun `contrast.py` at HEAD).
- R: a gallery of every view, dark and light side by side, low-contrast spots circled. You decide the fixes.

### 16. Web client (33) and 16d-16f web items (~15)
- A: `ui_check`, `tape_check`, `shader_check`, `embed_check`, `lite_check`, `sidefeed_check`, the Playwright specs one at a time with a timeout (never the full `render_check`; only per-source subsets); WebKit podman image for Safari-ish behaviour; v71/v72/v80 audit items (fake mic prompt + power off, `?tape=` bad id, radio unreachable retries, chat reload not joining, 300-line trim, RESET text, `?motion=slides` reload, fullscreen during fade, SLIDES HOLD when live starts, MENU pages, `?` lists V/O).
- M: 25-min soak (repeat at v85); beat lock on the live radio for 10 min; slow-show look mix (already measured; decision).
- Android emulator (AVD lsd_test): phone layout, touch, slide switches, Add to Home Screen, WebView embed.
- R: looks (presets, mandala rolls, logos, gallery, collage, slides, random FX muddiness, theme), side by side with the desktop where relevant.
- D: real phone + iPhone Safari (tapes, side feed, fullscreen, lock screen, wake lock), Mac Safari (dial burst, EQ greying), Bluetooth TAP SYNC, real chat post (needs your OK each time), real broadcast via the spaz.org relay, VPS redeploy (§16d), link previews.

### 16b, 16c, 16f desktop audit items (~20)
- A almost entirely: Copy/Move/Swap on Twister knobs (sim) + chain dip (frame trace); K1 mirror; file drops into queues; Flame Pool/Breed → X (out); Twister Ctrl-C/unplug (sim); tooltips sweep via TOUR_TIP (all of 16b/16c's tooltip items in one run); recording + quit (mux failure via a stub ffmpeg without the audio codec); PipeWire resize with a reader (lab); playlist edits; last_session and restart; FX list selection; ENDS roll Learn per bound; copy LFO with Min above Max; "AM (Amount)".
- D: Mac "Not supported" and Caps Lock; a camera that renegotiates (needs a real camera: ask first).

### 17. Before release (3)
- X/chore: re-render stale tours overnight on mains (`tour_staleness.py`); website deploy (you, last); MIDI phase 5 slice 1 → v1.1 (decided).

## Phase 2: execution waves

1. **H1-H3, H8** (Phase 0 core) + condensed checklist. CPU only.
2. **A waves**, section by section, desktop on Xvfb. Fixes found go in small commits with tests (audit-fixer / Sonnet agents for scoped fixes). After each wave: checklist + done file updated, condensed view regenerated.
3. **H4 + MIDI items** (FX queue CC first: possible bug).
4. **M runs** needing the GPU: on mains only, batched, preferably overnight; results in the cache folder, resumable.
5. **H6/H7 review pack** renders (overnight), then your review session.
6. **Web wave** (light checks + emulator), then the device sessions.
7. §17 chores.

Rules carried over: no full web `render_check` without asking; no camera/mic (only simulated sources) without permission per use; no real chat posts without your OK; nothing touches your `library/` (throwaway copies); `pkill -f` never matches its own shell; GPU runs stop on battery.

## What should be left for you at the end

- Review session in the console: ~70 cards, roughly 1.5-2 hours, in chunks.
- Twister hardware: ~20 minutes.
- Phone + iPhone + Mac Safari web TV: ~30-45 minutes.
- Windows/Mac desktop (Spout/Syphon/Java Sound/FFmpeg): only if you have the machines; otherwise CI loopback + "untested on hardware" in the release notes.
- A decisions list (~10): RAND at 1280, half-speed simulations off-air, `.lsdfx` rules, FFmpeg bundling, iGPU frame times, slow-tempo octave, Flame items out, Gyroid cut, web slides as slow-device fallback.

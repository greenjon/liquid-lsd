# In-app checklist, short form

Generated from `app-checklist.md` by `scripts/verify/harness/condense.py`. Details and history are in the full file.

244 open items.

## 1. Library and browser (16)

- [ ] (2026-11-14) Add to Playlist submenu on Sources, FX and Transitions: _(no auto notes)_
- [ ] Rename a saved FX single, an FX chain and a transition that are in a playlist and a queue: **Left for you:** the garden thumbnail.
- [ ] Save As (deck, FX slot, chain, transition): **Left for you:** FX slot, the dropdown on chain and transition.
- [ ] Missing items: move a preset in the file manager, open a playlist that has it: **Left for you:** Find, Locate.
- [ ] Playlist folders on all three tabs:
- [ ] Queues tab: an empty queue says how to fill it, five matching button strips (FX queues' Auto greyed), Export / Clear under each column's ⋮, no dead play button on the FX queues. **Left for you:** the controller.
- [ ] Queues under the browser (Library maximized, Sources/FX/Transitions tabs): **Left for you:** double-click reset, the look with the queues off.
- [ ] Drag a source between two A/B queue items: **Left for you:** playing marker, the mixed-selection toast.
- [ ] Drag to the bottom edge of a long queue (and of the browser list/tree): _(no auto notes)_
- [ ] Controller cursor on the split: **Left for you:** with items in the BG and FX queues, the step reaches them too (empty queues are skipped by design).
- [ ] Queue edits undo: drag-reorder, row-menu Remove and Delete in each of the five queues, then Ctrl+Z: **Left for you:** shuffle order.
- [ ] Macros tab: macro banks and Perform pages are listed; loading one works.
- [ ] Load a single `.lsdfx` into a full chain:
- [ ] Drop targets: deck badge takes presets, stock sources, external video, `.lsdfxchain` and `.lsdfx`. **Left for you:** external video, Edit's slot drop.
- [ ] Unsaved-changes prompt: **Left for you:** the Preferences tooltip.
- [ ] Closing Video Export while it waits on the unsaved-changes prompt does NOT start the export. _(no auto notes)_

## 2. Slots bound in place, pair view and Edit (14)

- [ ] With the rows on the current page, click a source name, a chain name, an FX slot and the transition name: **Left for you:** outline, tab line and border colour.
- [ ] Breathing (2026-10-28): _(no auto notes)_
- [ ] The pair view opens only for rows off the page (e.g. **Left for you:** a real Twister send.
- [ ] Pairs: each deck's SRC + FX; the Master pair is Transitions + Master FX and browses the Master FX chain until you touch the transition. **Left for you:** the Master pair browsing Master FX until you touch the transition.
- [ ] Pair view and Edit share one header line: **Left for you:** the Transitions pair's Params.
- [ ] Saved presets, effects and transitions show as applied (row tint) in a bound list. _(no auto notes)_
- [ ] Learn inside a pair view drops to the 4-row layout (accepted for now). _(no auto notes)_
- [ ] Badge, slot and monitor tooltips say the list below applies and a second click stops.
- [ ] Edit shows the open unit's pair of rows (deck SRC + FX; OUT: _(no auto notes)_
- [ ] Edit side rail reads `MST OUT A B BG PV`, nothing clipped. **Left for you:** labels and gears.
- [ ] Edit FX tab: one slot open at a time (the first filled slot opens first), collapsed slots show Dry/Wet, the SUPER KNOB & METAKNOBS block folds on its own chevron. _(no auto notes)_
- [ ] Edit shows readable names ("Cell scale", the shader's LABEL); Properties is never empty when you open a deck or switch tabs; CTRL/TRANS labels in sentence case; the transition selector fits its name; Max isn't cut off in the binding editors. _(no auto notes)_
- [ ] Library loads, queues and macro changes are not undoable (as designed); nothing odd happens. _(no auto notes)_
- [ ] Edit gear exits (Esc, gear, menu Close Edit, Ctrl+F) keep each row's sub-tab and selected cell. **Left for you:** the other exits, a restart.

## 3. Perform rows, Transitions row and Clock row (9)

- [ ] Button chrome / bevel looks fine on every button type. **Left for you:** judge the bevels there.
- [ ] Knob captions carry whole readable names ("TRACKING JITTER"), "..." only when too narrow.
- [ ] Bar & Downbeat (2026-10-23, Preferences > Tempo & Sync): _(no auto notes)_
- [ ] Clock QUEUE block: `A/B | A/B FX | BG | BG FX | TRN` captions over ◀ ▶ pairs; play/pause on A/B, BG and TRN toggles auto-advance (lit while running); faint group tints show which go together. **Left for you:** the lit state, BG and TRN.
- [ ] Clock RAND block at the right edge (randomization on): **Left for you:** Ctrl+Z after a Clock RAND press.
- [ ] Every Clock button is also on MST > CTRL; right-click Learn MIDI/OSC works from both. **Left for you:** MIDI Learn from MST > CTRL's MIDI column.
- [ ] Narrow the window: a block that doesn't fit is left out, nothing overlaps.
- [ ] FX slot rows (2026-10-27, Chain view part 1): **Left for you:** the die, focusing a slot on the FX row, Twister shades.
- [ ] Chain view on the Twister (2026-10-27): _(no auto notes)_

## 4. Sources (2026-10-22 review) (11)

- [ ] Badge with a preset reads `curated-0001 · Fractal Flame` (source dimmed); a bare source shows just its name; narrow the window and the source part goes first. **Left for you:** the narrow window.
- [ ] Browse, saved presets: _(no auto notes)_
- [ ] Missing source: rename a user shader that a saved preset uses, Rescan. **Left for you:** the row tooltip, renaming a real user shader + Rescan, the session restore.
- [ ] SRC tab rows: Gain, **Deck Zoom**, **Deck Rotate**, then the source's own. **Left for you:** the two Zooms side by side.
- [ ] Set Deck Zoom, pick another source:
- [ ] Linux, NVIDIA: run the app for an hour on your normal desktop; memory in a system monitor should stop climbing, and the frame rate should be the same as before.
- [ ] External video deck: Save greyed with a tooltip. _(no auto notes)_
- [ ] Chladni Cymatics rebuilt (2026-11-15): **Left for you:** the clip in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Preferences > Shader Locations: _(no auto notes)_
- [ ] A shader that reads `iMouse` doesn't follow the cursor. _(no auto notes)_
- [ ] On a packaged install over an older version:

## 5. Off-air decks (2026-10-22) (8)

- [ ] Crossfade fully to A: **Left for you:** no hitch on the way back.
- [ ] A deck at level 0, and the master at 0: _(no auto notes)_
- [ ] PV renders at half size and still looks fine in its monitor; send PV out over Spout/Syphon/PipeWire and it goes to full size and full rate. _(no auto notes)_
- [ ] Linux, PipeWire video (rewritten 2026-11-07):
- [ ] Windows, Spout (rewritten 2026-11-08, never run): _(no auto notes)_
- [ ] macOS (Intel and Apple Silicon), Syphon (rewritten 2026-11-08, never run):
- [ ] Preferences > General **Off-air decks at half frame rate** off: _(no auto notes)_
- [ ] A simulation (Reaction Diffusion, Lenia) cued off-air runs at half speed, then normal speed on air. _(no auto notes)_

## 6. FX chains (2026-10-22 review) (10)

- [ ] `FX ON` (lit = on) instead of BYPASS; its state survives a restart.
- [ ] No chain shows the unsaved `•` at launch. **Left for you:** a Metaknob target change.
- [ ] Slot name tooltip shows the shortlist position (`★ 3/8`, `Blur 4/12`); stepping off a category's end lands in favorites. _(no auto notes)_
- [ ] Middle-click: Super Knob does nothing; a focused parameter's knob goes to its default. _(no auto notes)_
- [ ] Feedback / trail effects don't flash an old frame when a slot comes back from bypass, 0% wet or FX off. _(no auto notes)_
- [ ] Eject leaves the deck's FX chain untouched; Clear with FX refreshes the FX row's knobs. **Left for you:** Clear with FX refreshing the knobs.
- [ ] Replace the focused effect with one that has fewer parameters: _(no auto notes)_
- [ ] FX queue arrow tooltips name the deck, say A and B share one position, and that a single effect replaces the whole chain.
- [ ] Wallpaper FX (2026-12-01, new `wallpaper`, chain *wallpaper*): **Left for you:** seams and looks in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Effect sheets.
- [ ] Gasket FX (2026-12-03, new `gasket`, chain *gasket*): **Left for you:** looks and the rim shimmer in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Effect sheets.

## 6b. Factory presets and chains from the web TV (2026-11-12) (4)

- [ ] Restore adds the presets (`bass-mandala`, `ambient-crystal`...) and chains (`warmth`, `mercury`...); nothing of yours is overwritten. _(no auto notes)_
- [ ] A handful of presets look right at desktop resolution, and move with the music the way they do on the TV (try `kick`, `bar`, `ambient` in the search). _(no auto notes)_
- [ ] A fresh install (empty `library/`) opens playing: **Left for you:** the mix, frame rate, the toasts.
- [ ] Re-render the Library and FX chains tours (their steps now point at `bass-mandala`, `groove-mandala`, `mandala-lace`, `hyperspace`, `cyberpunk`). _(no auto notes)_

## 7. Super Knob and Metaknobs (15)

- [ ] A linked slot's knob 2-4 moves its Metaknob (not dead); in Focus Mode a linked slot's knob 1 works.
- [ ] Preferences: **Super Knob response** Relative (default): **Left for you:** amber link button and its tooltip.
- [ ] Moving a linked Metaknob by hand (Edit row, MIDI, editing a target) isn't yanked back by the Super Knob. **Left for you:** Edit row, MIDI, editing a target.
- [ ] Default FX chain linking is Linked / Unlinked (an old Auto setting reads Linked). _(no auto notes)_
- [ ] Metaknob editor: add targets, try each zone (Full, First Half, Second Half, Triangle, Bipolar), Invert Direction and each curve; Remove Target. **Left for you:** each zone and curve.
- [ ] Remove every Metaknob target: **Left for you:** the `(0)` wording and the slot tooltip.
- [ ] A target naming a missing parameter shows `(missing)` and drives nothing.
- [ ] A Metaknob on Dry/Wet owns it: **Left for you:** macro/MIDI/OSC writes suspended.
- [ ] Focus from Edit's SUPER KNOB & METAKNOBS block focuses the chain everywhere; the block shows knobs 2-4, page arrows and Group Mode. _(no auto notes)_
- [ ] Tap on the Super Knob's switch does nothing; Shift + tap is Chain Link. _(no auto notes)_
- [ ] Rate / speed / decay parameters respond exponentially on focus knobs 2-4; turning focus on doesn't change a value. _(no auto notes)_
- [ ] A Metaknob with several targets starts where they're closest to their defaults when a slot loads or resets. _(no auto notes)_
- [ ] Save an FX slot and a chain, reload:
- [ ] ISF auto-bind: load a few filters; Super Knob and Metaknob do something sensible. **Left for you:** 'sensible?' in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Metaknob sweep.
- [ ] *Remove Saved Default for (effect)* and *Save as Default* explain what they do. _(no auto notes)_

## 8. Macros, learn and locks (19)

- [ ] Arm macro Learn, OSC Learn and MIDI Learn at once; Esc cancels all three. **Left for you:** with macro Learn armed too; whether the menu-Esc cancel bothers you.
- [ ] A MIDI/OSC mapping made before a knob binding is suspended while the knob drives the target, flagged in both tables. **Left for you:** the caption in the MIDI table (it is further down Preferences than the script scrolled), and OSC.
- [ ] OSC from your own surface (TouchOSC or similar) moves the mapped control; a sender that uses doubles now works too (fixed 2026-11-08). **Left for you:** a real phone or tablet over Wi-Fi.
- [ ] Save As / Rename / New Playlist with a name like `AC/DC` or `CON`: **Left for you:** a look at the message in the light theme.
- [ ] Windows or macOS (Java Sound):
- [ ] Break your MIDI profile by hand (delete a closing brace in `library/midi/default.json`) and start the app:
- [ ] With a big library (import a few thousand flames), the Library scrolls smoothly and the output stays at full rate (fixed 2026-11-08).
- [ ] Render Video (Offline) with a long mix (1-2 hours):
- [ ] Windows and macOS: is FFmpeg there? _(no auto notes)_
- [ ] Range sliders lock when `lfoMin/lfoMax` is bound; Randomize min/max inputs too.
- [ ] Knob- or Metaknob-driven Value:
- [ ] Metaknob-driven rows show the cyan bar, tint, `[K1]` badge and "Linked to its Metaknob" caption; Randomize off. _(no auto notes)_
- [ ] FX-bank bindings are read-only in Properties and slider popups.
- [ ] Select a knob by clicking a parameter, then click the knob: _(no auto notes)_
- [ ] Bound Min/Max labels and Beat Division labels open the popup.
- [ ] Type a value into a knob with curve, invert and zone set:
- [ ] Macro-bank import onto another deck:
- [ ] Click a chip on a MASTER knob bound to a deck parameter: _(no auto notes)_
- [ ] Reorder or delete a modulator:

## 9. Modulators and step sequencer (13)

- [ ] One LFO per parameter (2026-11-29): _(no auto notes)_
- [ ] Sequencer is on by default (an old settings file turns it on once).
- [ ] Bar editor: paint (5% snap, Shift free), scroll to nudge, double-click to type, right/middle-click resets; playing step outlined; 16 per row. **Left for you:** scroll, double-click, Shift.
- [ ] Toolbar: Randomize, Invert, Shift < >, Copy/Paste between sequencers, Fill..., Euclid... **Left for you:** what they do, Euclid's Rotate, keyboard.
- [ ] Length 1-32 (odd lengths), Phase, Offset, Step Hold (randomize); Glide Curve greys when nothing glides; output trace and live dot; ghost steps past the length; bars dim when bypassed.
- [ ] Auto toggle: randomization re-rolls the pattern, morph slides between patterns. _(no auto notes)_
- [ ] Changing Clock Unit converts the step duration.
- [ ] After the app has run 15+ minutes: _(no auto notes)_
- [ ] Ctrl+Z undoes sequencer, LFO, Audio and MIDI CC edits (one step per drag). **Left for you:** Audio, MIDI CC.
- [ ] (2026-11-18) Modulation Range on an LFO, an audio modulator, a sequencer and a MIDI modulator: _(no auto notes)_
- [ ] (2026-11-18) Base and Amount captions above the track: _(no auto notes)_
- [ ] (2026-11-18) Range dice: _(no auto notes)_
- [ ] (2026-11-18) An older preset with a rolled LFO or audio range loads in Ends with the same Min/Max roll rows it had, and does not load as unsaved. _(no auto notes)_

## 9b. Audio response (2026-10-25) (13)

- [ ] Preferences > Audio Hardware (reworked 2026-10-28): **Left for you:** the readout, Input Trim, the amber line.
- [ ] Breakdowns and drops (2026-10-28, auto gain against a long-term level frozen in breakdowns):
- [ ] Section modulators (2026-10-28): **Left for you:** the BREAK_MAX decision, judge the clips.
- [ ] Modulation tour (2026-11-04): _(no auto notes)_
- [ ] Audio slots (2026-10-28): **Left for you:** same band + range, reload.
- [ ] Audio Invert (2026-10-28): **Left for you:** Section mode, the look, save/reload, copy/paste.
- [ ] Stock section responses (2026-10-28): _(no auto notes)_
- [ ] Effect drop hits (2026-10-28): **Left for you:** the clips in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Effect responses.
- [ ] Audio Response slider (2026-10-27, replaces Reactivity; 0-200%, saved): **Left for you:** BPM unaffected, which the offline feed can't measure.
- [ ] Fractal Flame recipe (2026-10-27): _(no auto notes)_
- [ ] FX responses, batch 1 (2026-10-27: **Left for you:** judge them in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Effect responses.
- [ ] FX responses, batch 2 (2026-10-27: **Left for you:** judge them in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Effect responses.
- [ ] Transition responses (2026-10-27: **Left for you:** the clips in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Transition responses.

## 9c. Random by default (2026-10-27) (8)

- [ ] Randomization is on by default since 2026-11-06 (an old settings file turns it on once; turning it off afterwards sticks).
- [ ] Mechanics, on any source (KIFS is a good one): **Left for you:** stepped values in a Rand sweep, the range slider.
- [ ] Second pass (2026-10-27, from your first look): **Left for you:** judge the sheets.
- [ ] Batch 1: apollonian, aurora_ribbons, celestial_engine, chladni_cymatics, cyclic_ca, domain_warp_fluid, dynamic_spiral, escape_time, fluid_ink, girih_stars.
- [ ] Batch 2: glitch_blocks, gyroid_hyperspace, halftone_matrix, hyperbolic_tiling, hyper_slice, icosa_h3, isometric_voxels, kali_set, kifs, lenia.
- [ ] Batch 3: mandelbox, mandelbulb, metaballs, nebula_volume, pseudo_kleinian, quasicrystal, reaction_diffusion, thin_film, tunnel_scenes, video_feedback, voronoi_cells, wave_ripples.
- [ ] Effects (2026-10-27): **Left for you:** the sheets in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Effect rolls.
- [ ] Transitions (2026-10-27): **Left for you:** the sheets in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Transition rolls.

## 10. Mixer, output and app (3)

- [ ] Output > Output Monitor:
- [ ] During Video Export (offline render), controller knobs and MIDI queue steps still work.
- [ ] A Shadertoy-style shader reading `audioFFT` / `iChannel0` row 0 reacts to audio. _(no auto notes)_

## 11. Discrete parameters and units (1)

- [ ] Discrete params snap while dragging; ring ticks show on DISCRETE knobs; ISF `STEP` honoured; a controller knob steps cleanly. **Left for you:** ring ticks, ISF STEP.

## 12. Flame source (1)

- [ ] Unit/Smooth change: several flames, no popping or wrong scale. _(no auto notes)_

## 13. Generators (13)

- [ ] Speeds never jump (2026-10-23): **Left for you:** LFO/audio on a speed, the FX rates.
- [ ] Mutant Automaton (2026-11-29, new source `cyclic_mutant`), load it with music: **Left for you:** the clip in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Kuramoto Field (2026-12-03, new source `kuramoto`), load it with music: **Left for you:** the clip in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Superformula (2026-12-01, new source `superformula`), load it with music: **Left for you:** the clip in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Superformula 3D (2026-12-01, new source `superformula_3d`, heavy), load it with music on the RTX A2000: **Left for you:** fin edges, looks in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels (frame time on the A2000 not measured: tour renders are offline).
- [ ] Voronoi Cells Shape + Weight (2026-12-03, TV v81; the stepped Metric switch is gone), load it with music: **Left for you:** the clips in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Voronoi Dive (2026-12-03, new source `voronoi_dive`, TV v82), load it with music: **Left for you:** the clip in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Escape Time Turbulence + Power to z⁶ (2026-12-03, TV v83): **Left for you:** the clip in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Escape Time Tricorn + Hybrid + Set (2026-12-03, Fractal Type is now Classic / Burning Ship / Newton / Tricorn / Hybrid, and the old Mandelbrot type is Classic with Set = Mandelbrot): **Left for you:** the clips in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Frame time on the integrated GPU is acceptable (notes in `.planning/light-sources-notes`).
- [ ] Spectrogram and Scope (2026-11-01), with music playing: **Left for you:** the clips in the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Source reels.
- [ ] Spectrogram full axis (2026-11-01, desktop + web TV v9 CH 128): _(no auto notes)_
- [ ] Third-party audio visualizers (2026-11-01): _(no auto notes)_

## 14. Twister hardware (11)

- [ ] Clock knob (13): beat-pulse LED, tempo ring, push to tap. **Left for you:** on hardware.
- [ ] Perform pages: banks cycle ab / bgpv / mixer, wrap works, LEDs follow. **Left for you:** on hardware.
- [ ] Native mode (`midi-fighter-twister-xt`) on a FRESH profile (delete the old saved one first). **Left for you:** the XT firmware, looks.
- [ ] Pickup blink: Super Knob response Pickup, a waiting slot's LED strobes amber/dark until picked up (stock firmware also dims the ring). **Left for you:** on hardware.
- [ ] Bound slot or pair view: **Left for you:** right-bottom stepping the panes.
- [ ] Library send-to-deck knobs: **Left for you:** intermittence on hardware.
- [ ] Library view (queues under the browser), Sources tab: **Left for you:** knob 15 on Sources, rings.
- [ ] Shift + tap knob 16 after turning knob 14 to the playing item: **Left for you:** a whole playlist.
- [ ] Auto-preview: Shift + tap knob 12, knob 12 blinks; scroll Sources and stop: **Left for you:** the blink, stutter on the iGPU, the paused message.
- [ ] Link All on the Twister; Chain Link: **Left for you:** hardware.
- [ ] MIDI input now applies before the frame renders (2026-10-23): **Left for you:** feel, minimising.

## 15. Light theme (take notes, do not guess; you decide the fixes) (4)

- [ ] Switch to Light. Walk every view (Perform, Edit, Library, pair views, bound lists). **Left for you:** the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Views.
- [ ] New since the last pass: _(no auto notes)_
- [ ] The breathing bound-slot pill behind the Library / Edit header name: _(no auto notes)_
- [ ] Note unreadable text, invisible borders, hover/press overlays. **Left for you:** the review pack `all` (tests/web/.cache/harness/review/all; plan › Progress), Views.

## 16. Web client (if you test it) (33)

- [ ] Preset pack (125 presets, 35 FX chains; the raymarched fractals should stay fluid on a laptop and a phone) loads and looks like the app; every web source now has a groove, hard and ambient look (2026-10-23). **Left for you:** looks.
- [ ] Spectrogram and Scope on the web TV (2026-11-01, local server, not yet published): **Left for you:** how they look against the desktop.
- [ ] Leave the web TV running 20+ minutes:
- [ ] Mandala recipe roll (2026-11-01, TV v12): _(no auto notes)_
- [ ] Viewer controls v13 (2026-11-01, local server, unpublished): _(no auto notes)_
- [ ] Cyclic CA hard look reseeds on the biggest bass hits and recovers within a few seconds. _(no auto notes)_
- [ ] Drop strobe chain flashes negative once per loud bass hit (no random strobe). _(no auto notes)_
- [ ] With the radio playing, beat pulses land on the kicks within a few seconds of power-on and stay there through track changes.
- [ ] Leave the TV on for 15 min on a laptop and a phone: **Left for you:** real phone and laptop.
- [ ] Phone lock screen: shows the show and the look; play/pause powers the TV (on a tape it pauses the tape); next/previous change the look. **Left for you:** a real lock screen, tapes.
- [ ] Install the TV from Chrome/Edge (desktop) and Add to Home Screen on a phone: **Left for you:** real install, phone.
- [ ] MENU on a laptop and a phone: **Left for you:** readability.
- [ ] With Bluetooth headphones/speaker: _(no auto notes)_
- [ ] A slow show (hip-hop, dub) mostly brings calm/groove looks; a fast one (techno, drum and bass) mostly hard/kick looks, but not only those.
- [ ] Set Preferences › Web Broadcast › Broadcaster name, go live: **Left for you:** a real broadcast.
- [ ] Branding: the `?` page (TV v38, also MENU › ABOUT) shows Liquid LSD, the site link opens a new tab (and doesn't close the page or power the TV off), the SPAZ RADIO FOR ANDROID link goes to spaz.org/go/ on a phone; ident at first power-on; the QR code scans to _(no auto notes)_
- [ ] Web TV theme and listener count (2026-11-04, v22): **Left for you:** real count, phone.
- [ ] Viewer controls on a real browser and a phone: **Left for you:** a real phone.
- [ ] Web TV beat tracking (2026-11-05, TV v26, after publishing): **Left for you:** how it looks, a phone.
- [ ] Audio clock beat lock (2026-11-05, clock source Audio, Link off): _(no auto notes)_
- [ ] Web TV with the power off (2026-11-04, TV v24, after publishing): _(no auto notes)_
- [ ] Web TV keys (2026-11-03, TV v21, after publishing; `R` and `E` removed in v72): _(no auto notes)_
- [ ] TAPES (2026-11-03, TV v20, after publishing), on desktop and a phone, **and iPhone Safari** (Ogg playback and seeking there are unproven): _(no auto notes)_
- [ ] CHAT blackboard (2026-10-31, after publishing; TV v6), at 1280x720 and on a phone in portrait: _(no auto notes)_
- [ ] While broadcasting from the desktop, the web TV shows LIVE and its controls are locked. **Left for you:** the real relay at spaz.org and the rotated relay token.
- [ ] Auto gain on the web TV (2026-10-28): _(no auto notes)_
- [ ] Web breakdowns (2026-10-28):
- [ ] Web section modulators (2026-10-28): _(no auto notes)_
- [ ] Photo gallery background (2026-11-03, TV v14): _(no auto notes)_
- [ ] Spaz logos layer + lite collage (2026-11-23 TV v54; reworked 2026-11-26 TV v65): _(no auto notes)_
- [ ] Web TV random effects, the only behaviour since TV v72 (2026-11-28; the EFFECTS row and FX button are gone): _(no auto notes)_
- [ ] Quieter Spaz logos (TV v66): _(no auto notes)_
- [ ] Web TV EQ (2026-11-12, after publishing), with the radio playing, on headphones and on laptop or phone speakers: _(no auto notes)_

## 16b. Audit fixes (2026-10-29) (6)

- [ ] Copy / Move / Swap a deck "Source + FX" onto another deck: **Left for you:** Twister knobs, the dip.
- [ ] Macros tab: Apply to / Save from offer only Decks A/B/BG/PV and Master; the Transitions row's K1 still mirrors the crossfader. **Left for you:** K1.
- [ ] Clear each queue (A/B, BG, both FX queues, Transition), drop files onto one, add a playlist from its right-click menu: **Left for you:** file drops.
- [ ] Fractal Flame with Pool or Breed: _(no auto notes)_
- [ ] Twister: Ctrl-C the app in native mode, the Twister leaves native mode and goes dark; unplug it while playing, the picture doesn't freeze; plug it back in, it comes back. **Left for you:** Ctrl-C, hardware.
- [ ] Tooltips: hover the new ones (System Volume, Master BPM and presets, Library tabs, MIDI mapping columns, Broadcast buttons) and a few converted knob/slider tooltips (what / gestures / MIDI layout). **Left for you:** Broadcast buttons and the MIDI mapping columns (not in the swept views), wording.

## 16c. Audit fixes (2026-11-15) (11)

- [ ] Recording: start one, then quit. _(no auto notes)_
- [ ] PipeWire output on, change the output size with a reader (OBS) connected, then turn it off: _(no auto notes)_
- [ ] Playlists: Add to Playlist from the row menu on all three tabs (toast, list updates at once); New Playlist... _(no auto notes)_
- [ ] Save a preset, rename one: _(no auto notes)_
- [ ] Run past 60 s: `last_session.json` updated, no hitch; quit and restart restores it. _(no auto notes)_
- [ ] FX list with 3 selected: _(no auto notes)_
- [ ] Hover Audio Response, Input Trim, System Volume, Master BPM, Rate Limit and Seq Length/Phase/Step Hold/Offset: **Left for you:** Master BPM, Rate Limit and the Seq tooltips' wording.
- [ ] MST > CTRL and LEVELS: _(no auto notes)_
- [ ] Light theme: FX slot cell backgrounds (filled and empty) and the Queues pane column shading look as before; macro/Metaknob-driven row labels still cyan (dark) / teal (light). _(no auto notes)_
- [ ] Spot-check the new OSC/MIDI preferences, Video Export and Go Live tooltips (Go Live in both states). _(no auto notes)_
- [ ] Mac: Preferences says "Not supported on macOS yet"; Caps Lock does nothing. _(no auto notes)_

## 16d. Web TV audit fixes (2026-11-26, TV v71) (8)

- [ ] Mic: press A and, before answering the browser's prompt, turn the TV off (once more: _(no auto notes)_
- [ ] Mac Safari, live radio, dial low: _(no auto notes)_
- [ ] iPhone (side feed running): _(no auto notes)_
- [ ] A `?tape=` link with a made-up id: **Left for you:** the retry timing with radio.spaz.org unreachable.
- [ ] Chat: close the board, reload: **Left for you:** names/lines filling in, the 300-line trim in a busy room.
- [ ] Spaz Radio app (once it embeds TV v71): _(no auto notes)_
- [ ] MENU › TV › RESET help reads right. **Left for you:** the wording.
- [ ] VPS: after redeploying `server/server.js` + `state.js` (`pm2 restart lsd-relay`), a live broadcast reaches viewers and `/health` shows the viewer count. _(no auto notes)_

## 16e. Web TV picture modes (2026-11-28, TV v72) (5)

- [ ] The cabinet: VIDEO (three-way) and MOTION (two-way) slide switches where FX and ROLL were. _(no auto notes)_
- [ ] AUDIO ONLY (`V`): black screen with the station, show (or tape) and next show; chat, tapes, SCHED, EQ and volume all work; CH, HOLD, TIME, REACT and MOTION grey out and say why. _(no auto notes)_
- [ ] COLLAGE + SLIDES (`O`): _(no auto notes)_
- [ ] FULL VIDEO + SLIDES: stills of the scenes, cut on the bar when the scene changes, 2-beat fade. _(no auto notes)_
- [ ] During a live desktop broadcast: _(no auto notes)_

## 16f. Audit fixes (2026-12-02, TV v80) (5)

- [ ] Modulation editor, ENDS roll space with both rows rolling: _(no auto notes)_
- [ ] Copy a row whose LFO has Min above Max, paste it on another parameter: _(no auto notes)_
- [ ] LFO 2 Modulation Mode reads "AM (Amount)". _(no auto notes)_
- [ ] Web TV: open `?motion=slides`, press O, reload: **Left for you:** fullscreen during a SLIDES fade.
- [ ] Web TV collage with SLIDES HOLD on when a live show starts: _(no auto notes)_

## 17. Before release (3)

- [ ] Walkthrough videos re-rendered where `scripts/tour_staleness.py` says (much of the UI they show changed). _(no auto notes)_
- [ ] Website deployed (last item). _(no auto notes)_
- [ ] **Moved to v1.1 (2026-12-08).** MIDI phase 5 slice 1 (separate agent): _(no auto notes)_


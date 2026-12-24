## [Unreleased]

### Fix: Sets, Styles and Library Files (`presets/ShowStyles.kt`, `presets/ShowFiles.kt`, `presets/SessionSerializer.kt`, `ui/FileSystemManager.kt`)
- **Loading a Style, or undoing the load, keeps what you have learned on the triggers' modulators** (MIDI, OSC, macro). Undo also puts back the modulation on the crossfader that Auto had muted.
- **Previous and Next go past a damaged Set or Style** instead of stopping at it.
- **A rename that only changes capitals works** (Sets and Styles everywhere, other library files on macOS and Windows).
- **Queue items from a folder beside the library whose name starts the same way** (`library-backup`, say) are no longer lost on restart or in a Set.

### Fix: Slewed MIDI and OSC Mappings Never Let Go (`midi/MidiMappingManager.kt`, `osc/OscMappingManager.kt`)
- A mapping with slew kept writing its value after it had arrived, so a later load, on-screen change or Rand was undone at once. It now stops once it gets there.

### Fix: Rand Starting and Running for Hours (`rendering/MorphState.kt`)
- **Rand starts from the picture on screen.** A second run could first jump back towards where the last one ended.
- **Memory no longer grows over a long session with Rand on** and many presets loaded.

### Fix: Settings Files and Fast FX Queue Stepping (`osc/OscPreferences.kt`, `broadcast/BroadcastPreferences.kt`, `ui/UIManager.kt`)
- OSC and broadcast settings are saved safely, so a crash or a full disk during a save no longer leaves a cut-off file.
- A burst of presses on an FX queue's Previous / Next now steps at most 8 times a frame, like the other queues; every step loads a chain.

### Web TV v88: Resizing and Multipole Flow (`web/isf.js`, `library/sources/multipole/`, `web/shaders/multipole.frag`)
- **Fixed on the web TV: a change of picture size no longer restarts Kuramoto Field, Multipole Flow's ink or Voronoi Dive.** It happened when the window changed size, or when the TV lowered or raised its resolution in the middle of a scene.
- **Fixed: Multipole Flow follows the deck's Zoom and Rotate,** and a field line no longer shows two styles where it wraps round a pole.

### Breakdowns Reach Two More Sources (`stock_defaults/sources/multipole.json`, `stock_defaults/sources/voronoi_dive.json`, `web/playlists/default_bg.lsdplay`)
- **Multipole Flow's ink dries up in a breakdown,** leaving the bare lines, and flows again when the energy returns. **Voronoi Dive's colour drains** and comes back the same way. Both on the desktop and the web TV.
- **The web TV's background can now be Voronoi Dive,** in its slow ambient look.

### New: Midi Fighter Twister Guide (`docs/user_guide/twister.md`, `scripts/gen_twister_diagrams.py`)
- **The Twister has its own page in the user guide,** with a diagram for every view showing what each knob and side button does, and a cheat sheet to print.
- Corrections: the Library's Shift + left-top (add to the BG queue) was missing from the button table, and knobs 1-8, not 1-4, are live in Edit. The built-in profile's description had Chain view's rows in the old order.

### New: Factory Presets Update Themselves (`presets/FactoryContent.kt`, `scripts/shipped_content_hashes.py`)
- **Factory presets, FX chains, transitions, playlists and Styles you haven't edited now follow the app.** They used to be copied into your library once and never touched again, so later fixes didn't arrive and some old ones loaded with settings stuck at maximum. A message at launch says how many changed.
- **Your own work is safe.** Edited files are kept, deleted ones stay deleted, and names and tags you gave a factory file survive its update.
- **New factory files are added** to an existing library.
- **Ones the app no longer ships** move to `library/.retired/`, unless you edited, renamed or tagged them or something uses them.
- **Startup messages can be read.** One that Auto-VJ's first loads covered up is shown again (`ui/ToastOverlay.kt`).
- The unit tests no longer write factory files into the developer's own library: one ran Restore Factory Presets there, another put back 16 retired FX chains on every run.

### New: Your Hand Wins Over Rand (`rendering/MorphState.kt`, `parameters/ModulatableParameter.kt`, `macro/MacroEngine.kt`, `ui/PerformSurface.kt`)
- **Turning a knob while Rand is running now sticks.** Rand used to write the knob back on the next frame, so with a Style like 4-Bar Morphs or Slow Drift most source knobs felt dead. Now Rand lets go of a parameter you move, and its audio and beat modulators keep playing around your setting.
- **A held knob shows a pin and a white ring,** and a white LED on the Twister. The deck's source row shows how many are held, beside the die.
- **Tap the knob to hand it back** (middle-click on screen). It blinks, then glides on from where you left it when the Rand wave next turns, without a jump. Clicking the count hands back the whole deck. The die and changing Style also release. Loading a preset or source releases the source's knobs; effects you hold stay held.
- It works the same from the Twister, the mouse, MIDI and OSC, including the crossfader (slider, A / B buttons, TRANS knob 1, touch console), the master level fader and pasting a row.
- The crossfader keeps its random range when you move it. TRANS knob 1 shows no pin: hand the crossfader back from its own row in Edit.

### New: Sets and Styles (`presets/ShowFiles.kt`, `presets/ShowSets.kt`, `presets/ShowStyles.kt`, `ui/ShowMenus.kt`, `defaults/styles/`)
- **A Set saves what plays:** the contents of all five queues, with Repeat and Shuffle. Loading one leaves the picture alone; the new queues start at the next advance.
- **A Style saves how the show moves:** the modulation on the Randomize and queue triggers, Auto on or off, and the crossfade time. It changes at once, without a jump in the picture.
- They are separate files, so any Set runs under any Style. Two new menus on the Library's tab line load, save, rename and delete them. A `*` marks unsaved changes, and Ctrl+Z undoes a load.
- **Next and Previous** Set and Style can be put on a MIDI control, an OSC address or a key.
- **Four factory Styles:** Hard Cuts, 4-Bar Morphs, Slow Drift and Hands On (no automation).
- Renaming, moving or deleting a preset updates the Sets that use it. The loaded Set and Style names survive a restart.

### New: Auto for the FX Queues (`presets/FxQueueEngine.kt`, `ui/PerformanceClockTriggers.kt`, `rendering/Mixer.kt`)
- **The A/B FX and BG FX queues have a play / pause button,** on the Queues tab and the Clock row. With Auto on, effects change by themselves: every 30 seconds, or at the pace of the modulation you put on the queue's Next trigger (MST > CTRL in Edit).
- **Styles include it,** so a Style can change effects too. Hard Cuts, 4-Bar Morphs and Slow Drift do.

### Fix: Auto BG Changed Every 30 Seconds Even With Its Own Modulation (`presets/BgQueueManager.kt`)
- Modulation on the BG Queue's Next or Previous trigger now sets the pace by itself. The 30-second timer used to keep running beside it, so a slower setting had no effect. The timer is still used when there is no modulation, and it now also starts a queue that hasn't played yet.

### Fix: Queues and Randomize Triggers Lost on Restart (`presets/SessionSerializer.kt`, `presets/QueueEngine.kt`, `models/PresetModels.kt`)
- **The two FX queues** (A/B FX and BG FX) now come back on restart with their playing position, Repeat and Shuffle, as the other three queues do. They used to start empty.
- **The Randomize triggers** (A, B, BG, PV and All) keep their modulation, so a morph every 4 bars is still running after a restart. A trigger left part-way up with no modulation goes back to 0, so the restored picture doesn't change by itself.
- **Built-in transitions** in the Transition Queue come back too. They were dropped and listed under Missing Session Files.
- **A queue you filled but hadn't started** still starts at its first item. After a restart, Next used to skip it.
- An FX file picked with **Locate...** in Missing Session Files goes to the A/B FX Queue, not the preset queue.

### New Source: Multipole Flow, TV v87 (`library/sources/multipole/`, `stock_defaults/sources/multipole.json`, `web/shaders/multipole.frag`)
- **New: Multipole Flow,** the field lines of a ring of 2 to 12 poles, sources and sinks with a swirl. Dashes and dots march along the lines with the flow, dotted rings sit across it, and coloured ink sprays from the poles into rainbow streaks that spiral into the sinks.
- **Order** tears the perfect N-fold symmetry into chaos: the poles wander off the ring, their swirls wobble and the ink churns. **Pattern** (Alternating, Same, Pairs) and **Layout** (Ring, Two Rings, Ring + Centre) change the family of shapes; **Swirl** twists the lines into spirals.
- **In step with the music:** the whole flow reverses every 2 bars (**Flip**), hard kicks spray bursts of ink, the drop tears the symmetry and the ring turns faster on the bass.
- Light: about 7 ms a frame at 1080p on an Intel UHD at the defaults (up to about 19 ms with two rings of 12 poles), no gauge mark. On the web TV rotation (v87; v86 was never published).

### New Source: Bit Weave, TV v87 (`library/sources/bit_weave/`, `stock_defaults/sources/bit_weave.json`, `web/shaders/bit_weave.frag`, `scripts/bit_weave_recipes.py`)
- **New: Bit Weave,** pixel-art squares coloured by a tiny integer rule on each square's x and y: x XOR y (or OR, AND, or a diamond variant), times a small number, modulo another. It builds blocks inside blocks. Light enough for integrated graphics; on the web TV rotation (v87).
- **Recipe** picks one of 64 curated rules. A script scored every combination and kept the good-looking, unalike ones, sorted so neighbouring numbers are related. A new Recipe dissolves in square by square over **Morph Time**, in an XOR-ordered sweep, so changes never jump.
- **Coarse, Middle and Fine** light the big blocks, the middle blocks and the fine detail. The stock default puts the bass, mids and highs on them, so each part of the music shows at its own scale. **Scroll X / Y** slide the grid through the pattern, **Density** lights more levels (the kick adds), **Warp** drifts the rule into moiré bands, **Gap** spaces the squares.
- The stock default walks to a nearby rule every 4 bars and jumps further on the drop.

### Fix: Restore Factory Presets Said Nothing (`ui/PopupManager.kt`, `ui/browser/BrowserPane.kt`)
- Restore Factory Presets (File menu, or the Sources list's ⋮) worked silently: its result message was never shown. A message now says what it put back, counting FX chains, transition presets, playlists and Styles as well as presets, or that nothing was missing. If a file couldn't be written it says so, and the next start tries again. The dialog and the menu tooltip now name all of those kinds.

### Fix: MIDI and OSC on the A/B and BG Queue Arrows Needed Auto On (`rendering/Mixer.kt`)
- A MIDI control learned on the Clock row's A/B or BG Queue ◀ ▶, or an OSC address learned on those arrows (Clock or deck row), only stepped the queue while Auto-VJ / Auto BG was running. A press now steps it either way; with Auto off, only modulation on those arrows is ignored, as before.

### Fix: MIDI Learn Cancelled Itself During an Offline Render (`midi/MidiMappingManager.kt`)
- While Render Video Offline was running, a MIDI Learn was cancelled on the next frame, before any control could be moved: its 15-second timeout compared the render's simulated clock with the wall clock. Both sides now use the same clock.

### Fix: MIDI and OSC Presses on Queue and Tap Buttons Were Lost (`rendering/Mixer.kt`)
- A MIDI or OSC control learned onto a queue button (A/B, BG, Transition, A/B FX, BG FX queue Next/Prev) or Tap did nothing: the press arrived at the start of the frame and was cleared before it was read. Each press now steps once. Clicking the buttons and controller profiles (Twister) always worked.

### Cyclic CA: No More Frozen-Noise Rolls (`stock_defaults/sources/cyclic_ca.json`, `web/presets/stock-cyclic_ca.lsd`)
- The die now rolls Cyclic CA's States between 3 and 8 instead of 3 to 11. With the default neighbourhood and a Threshold above about 0.31, 10 or more states never organise and stay as coloured static; a model of the rule showed the cut-off, and roll 8 of a scripted run was exactly that. States can still be turned higher by hand.

### Developer: Verification Hooks Built In (`tour/TourProbes.kt`, `tour/TestHooks.kt`, `tour/Ui.kt`, `docs/developer/tour_renderer.md`)
- The scripted in-app checks no longer patch a throwaway copy of the code: their tour actions (state dumps, macro and MIDI setup, a fake Twister) and log switches are part of the app, off unless a tour or an `LSD_*` environment variable turns them on. New: `LSD_TOUR_CLIP` logs every label shortened with an ellipsis, for "nothing cut off" checks. No change for users.

### New FX: Gasket, TV v85 (`default_filters/gasket.fs`, `stock_defaults/filters/gasket.json`, `web/shaders/fx/gasket.fs`, `web/fxchains/web-gasket.lsdfxchain`)
- **New: Gasket,** an effect that folds the picture through mirrors and a mirroring circle again and again, packing it into a disk of tiles that shrink without end toward the rim (a Poincaré-disk tiling). Any source becomes circles within circles.
- **Tile Sides** and **Tiles Per Vertex** pick the tiling, 3 to 8 each; a pair that can't tile the disk raises Tiles Per Vertex. **Bend** pushes the circle off its exact place, so the tiling pinches or crowds into overlapping shards; **Twist** turns the plane at every fold for a shattered, spiralling look.
- **Drift** glides through the tiling, **Spin Speed** turns it, **Zoom** frames the disk. The stock setting sways Drift over 64 beats, breathes Bend in and out of the exact tiling over four bars, puts Zoom on the Metaknob and punches it in on the kick.
- **Source X / Y / Size** choose which part of the picture fills a tile. Tiles too small to see fade to the picture's average colour, so the rim doesn't shimmer; **Depth Shade** darkens deeper rings.
- Light: a short fold loop and six texture reads per pixel. On the web TV rotation as the **gasket** chain (v85).

### Escape Time: Tricorn, Hybrid and a Julia/Mandelbrot Switch (`library/sources/escape_time/`, `stock_defaults/sources/escape_time.json`, `web/shaders/escape_time.frag`, `rendering/SourceDocRegistry.kt`)
- **New: two fractal families.** **Tricorn** mirrors the point before each step and gives three-fold, spiky sets. **Hybrid** changes the fold from step to step (or with the quadrant the point is in), which gives hard-edged, architectural, "glitched" shapes unlike the round Julia bulbs.
- **New: Hybrid Rule** picks how Hybrid mixes the folds: Ship + Tricorn, Ship + Plain, Tricorn + Plain, Ship + Swap (each alternates the two every step), Three-Way, Split (Ship on the left half, Tricorn on the right) and Glitch (cuts the picture along the axes on purpose). The dice roll the rule along with the family.
- **New: Set** switches any family but Newton between its **Julia** set (morphs as the constant moves, the default) and its **Mandelbrot** set (holds still; pan and zoom it). Each Mandelbrot set is framed whole at Zoom 50%.
- **Changed: Fractal Type now reads Classic, Burning Ship, Newton, Tricorn, Hybrid.** The old Mandelbrot type is Classic with Set on Mandelbrot. A saved preset that used it now shows the Tricorn; set Fractal Type to Classic and Set to Mandelbrot to get it back. No bundled preset used it. The dice stay on Julia sets, so they no longer land on the still Mandelbrot.
- Hybrid sets shimmer more than Classic in their speckled bands while they morph; Color Mode 1 or 3, or a lower Color Cycle, calms them. Cost: Julia sets as before (under 1 ms at 1080p on the RTX A2000), Mandelbrot sets 1.5 to 4 ms.
- Web TV: the shader is synced and the stock Escape Time look rolls the new families from TV v85; no channel features Hybrid yet.

### New Source: Kuramoto Field, TV v85 (`library/sources/kuramoto/`, `stock_defaults/sources/kuramoto.json`, `web/shaders/kuramoto.frag`)
- **New: Kuramoto Field,** a grid of coupled oscillators. Every cell has a phase that turns at its own speed and pulls towards its neighbours' phases (the Kuramoto model). **Coupling** sweeps the picture from shimmering static through travelling waves to big rotating spirals; **Spread** makes faster patches that send out rings; **Noise** keeps new spirals forming.
- **Range** couples cells up to 8 apart for broad blobs and rings; with **Twist** (a lag in the pull) the waves travel, and high Twist breaks them into turbulence, or with Range into patches of order beside patches of chaos.
- **In step with the music:** the colours turn once a bar with the beat clock (**Drive**). **Entrain** pulls the whole field into step with it, and the stock default turns it up on the drop, so the frame snaps into one pulsing colour. Breakdowns loosen the field towards static; kicks punch in spiral cores, pairs of cores or scrambled patches (**Kick**, **Kick Size**).
- Four **Views**: Phase (colour), Pulse (cells flash like fireflies), Defects (dark where neighbours disagree: spiral cores and packed waves), Contours (lines along the wave fronts). Grid 128, 256 or 512 cells; Bands repeats the palette.
- Light: about 3 ms a frame at 1080p on an Intel UHD (up to about 8 ms at Grid 512 and full Range), no gauge mark. On the web TV rotation (v85; v84 was never published).

### New Source: Voronoi Dive, TV v82 (`library/sources/voronoi_dive/`, `stock_defaults/sources/voronoi_dive.json`, `web/shaders/voronoi_dive.frag`, `web/presets/web-dive-*.lsd`)
- **New: Voronoi Dive,** an endless zoom into Voronoi cells: inside every cell are more cells, forever. Each generation brings its own shape (round, taxicab diamonds, chessboard squares, stars, bare cracks, weighted cells), in turn (**Rule** Cycle), at random, or fixed to **Shape** and **Weight**.
- **Synced to the bar:** with **Sync** on, the stock default moves on one generation every 4 bars (a beat-locked ramp on **Dive Clock**; set the LFO to 8 or 32 beats for 2 or 8 bars, or a falling ramp to zoom out). **Ease** makes the zoom surge on the downbeat and glide into the next. Sync off dives freely at **Dive Speed**.
- **Depth** (2 to 8 child cells across a parent), **Spin** (a twist per generation), three Styles (Cells, Cracks, Facets), **Hue Step** per generation. The kick flashes the cracks and bulges the cells; the drop adds a twist.
- Medium GPU cost: about 15 to 21 ms a frame at 1080p on an Intel UHD (more for star shapes), no gauge mark.
- On the web TV (v82) with its stock look and two more channels: groove (every 4 bars, shapes in turn) and ambient (glowing cracks, every 8 bars).

### Voronoi Cells: Shape and Weight, TV v81 (`library/sources/voronoi_cells/`, `stock_defaults/sources/voronoi_cells.json`, `web/shaders/voronoi_cells.frag`, `web/presets/web-voronoi-*.lsd`)
- **Changed: Voronoi Cells' stepped Metric switch (Euclidean / Manhattan / Chebyshev) is replaced by a Shape knob** that sweeps smoothly from four-point stars (0) through diamonds (taxicab, about 30%) and round cells (55%, the default) to squares (chessboard, 100%), so an LFO or audio on it morphs the whole pattern. Saved presets that set Metric fall back to round cells.
- **New: Weight** gives each cell its own pull: heavier cells push into their neighbours and the walls bend (the power-diagram look). 0 keeps every cell equal.
- The stock default lets Shape drift over 8 bars and adds Weight on the kick. On the web TV, the groove channel drifts between diamonds and round cells with kick weight, and the hard channel flips between round and square every four beats.
- Round cells draw a little faster than before; star shapes search further (about 11 ms at 1080p on an Intel UHD).

### Escape Time: Turbulence, Power up to 6, TV v83 (`library/sources/escape_time/`, `stock_defaults/sources/escape_time.json`, `web/shaders/escape_time.frag`, `web/presets/web-julia-hard.lsd`)
- **New: Turbulence** ripples the edges of the Julia, Burning Ship and Mandelbrot sets without moving them: low values wobble the edges, high values tear and smear them. The ripple drifts with Morph Speed. The stock default ripples on the hi-hats (a snare shake is included, off) and the dice roll a little of it. On the web TV (v83), the julia-hard channel ripples on the hi-hats. Newton ignores it; 0 (the default) draws exactly as before.
- **Changed: Escape Time's Power knob now reaches z⁶** (it stopped at z⁵): 0% is still z², 25% z³, 50% z⁴, 75% z⁵, 100% z⁶. An LFO or audio on Power morphs the set smoothly from 2 to 6 lobes; between whole numbers a seam shows along one axis. No bundled preset sets Power, so none changed; a saved preset that turned Power up now gets a higher power than before.

### Fractal Flame Left Out of Release Builds (`build.gradle.kts`, `src/flame/`, `SourceExtension.kt`)
- **Changed: the Fractal Flame source is not in the release downloads for now.** Where some of its variations came from is not settled yet (see `docs/developer/clean_room_provenance.md`), so it stays out until it is. The code remains in the public source repository, and you can build it yourself (see below).
- **If you had flame presets:** the Garden presets and imported `.flame` presets show ⚠ in the browser and won't load, as for any preset whose source is gone, and a saved session that had a flame deck opens with that deck empty. The files are not deleted; they work again in a build that has the flame. Fractal Flame is gone from the source list, Preferences has no Flame Quality or Flame GPU Budget rows, and the browser's **⋮** menu has only Restore Factory Presets (no Import Flame). Your saved Flame Quality setting is kept.
- **Internal:** `./gradlew run -Pflames=true` (also `test`, `packageZips`) builds the flame in; the default leaves it out, so the release does not have it. The code moved to `src/flame/`, its tests to `src/flameTest/`, and core reaches it only through the `SourceExtension` service (`rendering/SourceExtension.kt`). The curated Garden presets (`defaults/presets/garden/`) and the tasks `flameStats`, `compareVariation` and `curateFlames` also need the flag. A new task `checkNoFlames` runs before every platform zip and fails a build without the flag whose jar carries any flame code, source or presets. See `docs/developer/flame_source.md`.

### Fix: Windows Download Missing From Releases (`.github/workflows/release.yml`)
- Some releases were published without the Windows download, because the build machine lost a tool the packaging check used. It is included again.

### Linux Launcher: NVIDIA GPU on Hybrid Laptops (`build.gradle.kts`, `run-linux.sh`, `run-linux-arm.sh`)
- **Fixed: on a laptop with NVIDIA graphics next to an Intel or AMD chip, the downloaded Linux build ran on the integrated GPU,** so heavy sources stuttered or had to run at lower quality. `run-linux.sh` now renders on the NVIDIA GPU (PRIME render offload), as running from Gradle already did. Machines with only an NVIDIA GPU, or none, are unchanged. To keep the integrated GPU, start it with `LSD_GPU=integrated ./run-linux.sh`; a `__GLX_VENDOR_LIBRARY_NAME` you set yourself is left alone.

### Audit 2026-12-02: Web TV Fixes, TV v80 (`web/lite.js`, `web/renderer.js`, `web/ui.js`, `web/index.html`)
- **Fixed: a `?motion=` in the address no longer undoes your MOTION pick on a reload.** Switching MOTION (the switch, `O` or the menu) now takes it out of the address, as VIDEO already did with `?video=`.
- **Fixed: SLIDES on the full visuals no longer stretches the still for a whole TIME** when the window changes size during the fade (toggling fullscreen, say); it takes a fresh still at the new size.
- **Fixed: a held collage stays held when a live show starts** (SLIDES HOLD works over live shows; the TV used to let go of it).
- **Fixed: an unknown `?video=` value** (`?video=FULL`, say) no longer skips the startup preloads while still starting the full visuals.
- **Changed: tooltips name the menus that exist now:** MENU is "sound, picture and TV settings", the scene buttons say *scene*, and RESET says it leaves the MOTION choice alone too.

### Audit 2026-12-02: Modulation Fixes (`ui/CustomRangeSlider.kt`, `models/ClipboardManager.kt`, `ui/Lfo2Section.kt`, `ui/OscilloscopeDrawer.kt`, `rendering/SourceDocRegistry.kt`)
- **Fixed: right-clicking the second roll row's "to" learned the first row's bound.** Both rows' "to" captions shared one ID, so their MIDI/OSC Learn menus ran together. Each caption now learns its own bound, and the Learn label names it (e.g. "Max roll high").
- **Fixed: pasting a row with Min above Max** (an ENDS roll can do that) no longer flattens the pasted range to nothing.
- **Changed: LFO 2's AM mode reads "AM (Amount)"**, the word the range rows use.
- The Superformula 3D description in the source docs mentions the Glass style.

### Web TV Relay: Restart Without Root (`server/server.js`, `server/lsd_relay`)
- **Changed (relay, for whoever runs it):** a control socket (`LSD_CONTROL_SOCKET`, default `/var/run/lsd_relay/control.sock`) takes one command, `exit`, which closes every viewer (they reconnect) and stops the relay with status 0, so the rc script starts a fresh copy. The rc script now makes the socket's folder and reads rc.conf before it builds the command line.

### Spaz Radio and Liquid LSD Apps: Content Updates and Paused Pictures (`android/lsd-visuals/`, `web/embed.js`)
- **Fixed: downloaded content could be half-staged or replayed** (a race between staging and the live folder, a deleted live folder, a repeated manifest); the engine level is now 4.
- **Fixed: the live relay connection now closes while the picture is paused** (app in the background, visuals off) and reopens on resume.

### Web TV: Hard KIFS Channel (`web/presets/web-kifs-hard.lsd`)
- **Fixed: the web TV's hard KIFS channel (web-kifs-hard) now also rolls the icosahedral Fractal Type.**

### New Source: Superformula 3D (`library/sources/superformula_3d/`, `src/main/resources/stock_defaults/sources/superformula_3d.json`, `web/shaders/superformula_3d.frag`)
- **New: Superformula 3D,** the Gielis supershape: one lit solid made from two superformulas, one around the equator and one from pole to pole. Spheres, cushions, crowns, urchins, gems, star fruit and twisted columns, coloured per lobe (**Facets**), drawn as a glowing **Wire** globe, or as **Glass**: up to 4 nested see-through shells (**Rings**) that grow out of the centre (**Flow Speed**), each a little behind in time (**Ring Lag**), as in the 2D Superformula. GPU-heavy (gauge mark), meant for a discrete GPU: at 1080p on an RTX A2000 about 10 ms a frame at the defaults, 16 ms for very spiky shapes, about 18 ms for 3 or 4 glass shells (2 is the default), and an Intel UHD needs about 60 ms at the defaults. Thin fins and spikes keep clean edges (an earlier build left jagged combs on them).
- **Symmetry** (lobes around) and **Tiers** (lobes pole to pole) sit on whole numbers and crossfade quickly between them; **Broken** lets both run free with their seams showing. **Spike, Pinch, Bulge, Link, Stretch** work as in the 2D Superformula, so mappings carry over. **Round Poles** keeps the equator spiky while rounding the poles, and **Twist** turns the lobes with height.
- Out of the box the shape bristles on the kick, swells with the bass, takes a new lobe count every 4 bars and a new tier count every 8, flashes on the drop, and the camera circles faster as the track builds; in Glass the drop adds a shell and the shells stream faster as the track builds. The die keeps Broken off and Spike out of the needle range. On the web TV rotation (TV v79) only where the GPU probe allows heavy sources.

### New Source: Superformula (`library/sources/superformula/`, `src/main/resources/stock_defaults/sources/superformula.json`, `web/shaders/superformula.frag`)
- **New: Superformula,** one organic shape from the Gielis superformula: circles, polygons, stars, flowers, starfish and pinched blobs. It is drawn as 1 to 12 nested copies that stream out of the centre (Flow Speed), each a little behind in time (Ring Lag), so a change grows outward. Fill, outline or glow.
- **Symmetry** sets the lobe count. It sits on whole numbers and crossfades quickly from one count to the next; switch on **Broken** and it runs free, with the seam of a half-finished lobe showing.
- **Spike, Pinch and Bulge** are the formula's three exponents, scaled so the whole knob is useful (Pinch and Bulge both at 50% draw a circle); **Link** ties Bulge to Pinch, **Stretch** skews the lobes, **Morph** wobbles the shape on its own.
- Out of the box the shape bristles on the kick, swells with the bass, takes a new lobe count every 4 bars, adds copies on the drop and streams faster as the track builds. The die keeps Broken off. About 5 ms a frame at 1080p on an Intel UHD at the defaults, 25 ms with 12 copies and antialiasing. Also on the web TV rotation (TV v76).

### Modulation: Rand Glides Keep Moving On (`rendering/MorphState.kt`)
- **Fixed: a fast LFO on a Rand knob could bounce between the same two states.** The glide picks the next state when the knob reaches the top or bottom, but a triangle of a beat or two jumps a few percent per frame, so the frame nearest its peak often landed just short of the end and the glide went back the way it came: A>B>A>B instead of A>B>C>D. A turnaround within half a frame step of the end now counts as reaching it. Slow LFOs and hand-turned knobs behave as before; an LFO whose Min/Max stays well inside 0 to 1 still never moves on, by design.

### Modulation: One LFO per Parameter (`models/PresetModels.kt`, `ui/Lfo2Section.kt`, `ui/OscilloscopeDrawer.kt`, `ui/ParametersRenderer.kt`, `ui/PropertiesPanel.kt`, `parameters/ModulatorPropertyAccessor.kt`, `stock_defaults/sources/mandala.json`, `stock_defaults/sources/cyclic_mutant.json`)
- **Fixed: a muted second LFO could look, or become, live.** Presets from the days of two LFO columns could still carry a second, muted LFO modulator on a parameter. The scope and the cell readout drew it mixed in with the real LFO, so it looked as if LFO 2 was on, and unmuting the cell (or VAL's mute all / unmute all) switched it on for real. A parameter now keeps one LFO when a preset or session loads (the live one, else the first), and Mandala (L3, Hue Offset, Recipe Select) and Mutant Automaton (Mutate) no longer ship the extra one.
- **Fixed: the scope and the cell readouts show only modulators that are on.** When every modulator in a cell is muted they still preview what it would do, as before.
- **Changed: LFO 2's Modulation Mode list has Off,** and shows it when LFO 2 is off (it used to read "AM (Depth)").
- **Changed: MIDI, OSC and macro labels no longer number modulators.** A modulator's properties read `Speed`, `Amount`, `Phase` and so on, and only the LFO 2 section's read `LFO 2 Speed` etc., so "LFO 2" always means the LFO 2 section. The Learn menu on a slider uses the slider's own name (e.g. `LFO 1 Beat Div`). The LFO tab no longer has "Modulator 1 / Modulator 2" headers.

### New Source: Mutant Automaton (`library/sources/cyclic_mutant/`, `src/main/resources/stock_defaults/sources/cyclic_mutant.json`, `web/shaders/cyclic_mutant.frag`)
- **New: Mutant Automaton,** a cyclic cellular automaton whose rule mutates once a bar. The pattern is never reseeded: each new rule takes over the old picture, so spirals turn into mazes, stripes and lava-lamp blobs and the screen never settles. Each mutation also brings a new palette.
- **Kicks stamp shapes into the grid:** pinwheels that seed new spirals, ring waves and static discs. Mutations add a few more (Stamps per Mutation).
- **The grid breathes** from 128 to 256 to 512 cells and back every four mutations, or holds one size (Grid).
- Knobs: Wildness (spiral rules only, up to all twelve rules with jitter), Speed, Stamp Size and Stamps per Mutation. About 4 to 10 ms a frame at 1080p on an Intel UHD at full speed. Also on the web TV rotation (TV v74).

### New Effect: Wallpaper (`src/main/resources/default_filters/wallpaper.fs`, `rendering/isf/ISFFilterRegistry.kt`, `src/main/resources/stock_defaults/filters/wallpaper.json`, `web/shaders/fx/wallpaper.fs`, `web/fxchains/web-wallpaper.lsdfxchain`)
- **New: Wallpaper,** an FX that tiles a window of the picture across the screen in any of the 17 wallpaper groups, from plain repeats (*p1*) through mirrors and glides to quarter turns (*p4m*) and full hexagonal kaleidoscopes (*p6m*). The Group list gives each its standard name and a hint ("p4g · square, turns + offset mirrors").
- Knobs: Group, Scale (the Metaknob, punched in by the kick), Rotation, Offset X/Y (drifting sideways over 32 beats), Source X/Y and Source Size (which part of the picture fills a cell), and Cell Shape (leans or stretches the slanted and rectangular cells). A roll picks any of the 17 groups and a new window of the picture. One texture read a pixel, so it is as cheap as Kaleidoscope.
- **New factory chain: wallpaper.** Also in the web TV's FX rotation (TV v75).

### Web TV: VIDEO and MOTION Switches, Fewer Settings (`web/ui.js`, `web/lite.js`, `web/renderer.js`, `web/autopilot.js`, `web/index.html`, `web/tv.css`, `web/checks/ui_check.html`, `web/checks/lite_check.mjs`)
- **New: the VIDEO switch,** a three-way slide switch on the cabinet (also `V`, and MENU › PICTURE › **Video**): *Audio only*, *Collage* or *Full video*. Your choice is remembered on the device. **Audio only** shows no picture, just what is playing (the station, the show or tape, the next show), for listening and the chat with the least battery. Chat, tapes, the schedule, the EQ and the volume all still work (TV v72).
- **New: the MOTION switch,** a two-way slide switch (also `O`, and MENU › PICTURE › **Motion**): *Animated* or *Slides*. With *Slides* the picture holds still and a new one comes in on the bar every TIME (8 to 64 bars), the old one fading out over it in 2 beats. **Full video** slides are stills of the visuals, taken when the scene changes; between them nothing is drawn, so they use about as little of the graphics card as the collage. **Collage** slides are still collages: a sky, one to three photos and sometimes a logo. HOLD keeps a slide, CH ▲▼ brings the next one, and TIME sets how long each lasts, in the collage too.
- **New: `?video=off|collage|full` and `?motion=slides|animated`** in the address pick the same (`?lite=1` / `?lite=0` still work).
- **Removed: the FX and ROLL buttons** and their keys (`E`, `R`).
- **Removed: the SCENES page of the menu:** *Time* (the TIME knob does it), *Auto roll*, *Follow music*, *Effects*, *Background* and *BG changes*. The TV now always uses random effects, follows the music, changes the background every two scenes at random and never auto-rolls. Settings you had stored for these are forgotten. **SPAZ LOGOS** moves to the TV page.
- **Removed: REACT from MENU › SOUND** (the REACT knob does it).
- **Changed: MENU › TV › VISUALS is now MENU › PICTURE › VIDEO,** on a new PICTURE page with **Motion**, **Reduced motion** and **Big GPU scenes**. The lite picture is now called the **Collage**.
- **Changed: controls that do nothing in the current mode are greyed out** (CH, HOLD, TIME and REACT with *Audio only*; HOLD, TIME and REACT in the animated collage; the scene controls during a live show).
- **Fixed: with *Full video* and *Slides*, the Spaz logos (and the photo gallery background) hardly changed from one still to the next.** They only moved on while a picture was being drawn. They now keep moving unseen between stills, so each still finds a different logo in a different place (TV v73).
- Internal: the Android VJ app still drives roll, auto roll, effects, follow music and the background through `window.LSD`, so the engine keeps them. `renderer.js` reports `window.LSD.slides()` for the checks.

### Web TV: Audit Fixes, Audio (`web/dsp.js`, `web/sidefeed.js`)
- **Fixed: the microphone could stay open** if you turned the TV off, put a tape in, or pressed `A` again while the browser's permission prompt was up (TV v71).
- **Fixed: on Mac Safari the radio no longer plays at full volume for the first seconds.** The volume dial applies from the start.
- **Fixed: the second copy of the stream used for the picture (the side feed) only starts in Safari,** and is silenced the moment it stops.
- **Changed: when the stream stays down, reconnects slow down:** every 10 s for the first minute, as before, then growing to once a minute (the side feed: 5 s up to 1 minute).

### Web TV: Audit Fixes, Network and Tapes (`web/ui.js`, `web/tapes.js`, `web/tapedeck.js`, `web/schedule.js`, `web/gallery.js`, `web/lite.js`)
- **Fixed: one stalled request could freeze part of the TV for the rest of your visit.** Now-playing, the schedule, the archive list and the photo lists time out after 10-20 s, so a stall no longer stops the listener count, the track line, the schedule or TAPES. A quick TV off and on no longer starts a second now-playing poll (TV v71).
- **Fixed: a tape link to a show that isn't on the server** says SHOW NOT FOUND and goes back to the radio, instead of loading forever.
- **Changed: on iPhone and Safari the listener count no longer counts your own second connection** (the side feed).
- **Fixed: fullscreen works in browsers that only have the webkit-prefixed version** (older Safari, iPad).
- **Changed: RESET's help lists what it resets and what it leaves alone.**

### Web TV: Audit Fixes, Chat (`web/chat.js`, `web/chatboard.js`, `web/mqtt.js`, `web/ui.js`)
- **Fixed: a malformed or hostile chat message could freeze the board for everyone.** Received times, names and text are now checked and capped, and once the board holds 300 lines it no longer redraws them all for each new one (TV v71).
- **Fixed: a chat connection whose handshake never completes** times out after 15 s and tries again.
- **Changed: the chat connects the first time the board is open** (it is open by default on a first visit), not at page load for viewers who closed it.

### Web TV: Audit Fixes, Picture and Relay (`web/frameloop.js`, `web/renderer.js`, `web/gallery.js`, `web/ui.js`, `server/server.js`)
- **Fixed: in the Spaz Radio app, the picture's render loop could double** after the app was paused and resumed or VISUALS was switched. Fewer per-frame allocations as well, so less garbage collection (TV v71).
- **Fixed: SPAZ LOGOS stops asking again for the photo list when none are listed,** and with the TV off the beat light no longer redraws every frame.
- **Changed (relay, for whoever runs it):** `server/server.js` now limits message size, total and per-address viewers, pings connections to drop dead ones, drops viewers that stop reading, and ignores patch keys that could damage the merged state. It takes effect when the relay on the VPS is redeployed. See `docs/developer/web_subsystem.md` for the new `LSD_*` settings.

### Web TV: INFO Is About the Radio (`web/ui.js`, `web/index.html`, `web/tv.css`, `web/checks/ui_check.html`)
- **Changed: INFO and the info panel no longer name the scene, background or FX.** The panel now shows what Spaz Radio is playing and the next show, and those two lines use the full width of the picture. They only stop short of the top-right corner while TUNING…, LIVE or LITE is showing there. Changing the scene or FX no longer brings up the panel (TV v69).
- **Removed: MENU › TV › ANNOUNCE SCENES**, and its stored setting.
- **Removed: the `B` key (next background).** MENU › SCENES › **Background** still changes it. The phone lock screen and media keys show the show and *Liquid LSD*, not the scene.
- **Changed: the INFO key's tooltip** now says what it shows: the current and next scheduled show (TV v70).
- Internal: the scene lines are hidden behind `SHOW_SCENE_INFO` in `ui.js`, as the channel numbers are behind `SHOW_CHANNELS`.

### Web TV: No More Channel Numbers or Channel Skip (`web/ui.js`, `web/index.html`, `web/tv.css`, `web/checks/ui_check.html`)
- **Changed: the web TV no longer shows channel numbers.** A number only named the scene, not the background, FX and logos on with it, so it couldn't bring back a look you liked. The display window now says just `SPAZ RADIO`, INFO and the scene-change lines leave out the `CH ###` line, and typing digits no longer tunes. CH ▲▼ and `J` still change the scene (TV v68).
- **Removed: channel skip.** `X`, MENU › SCENES › **Skip this channel** and **Skipped** are gone, and any skips stored in the browser are forgotten, so every scene comes up again.
- Internal: the numbers are hidden behind `SHOW_CHANNELS` in `ui.js`, not deleted. The skip functions stay in `autopilot.js` and `embed.js` because the Android apps' embedded TV calls `setSkipped`.

### Web TV: Turning the TV Off Saves Power (`web/renderer.js`, `web/checks/render_check.mjs`)
- **Fixed: the web TV kept the graphics card busy while it was off.** It kept drawing a black screen as fast as the display refreshed. Now, once the switch-off animation ends, it stops drawing until you turn it back on. In the meantime it only keeps the clock and the scene rotation going, ten times a second (TV v67).
- Internal: `render_check.mjs` takes group names in `RC_ONLY` (`source`, `fx`, `trans`, `master`, `live`, `preset`, `desktop`, `chain`, `transpreset`), so a change can be checked on just the cases it touches. `RC_HEADED=1` runs Firefox in a visible window, which uses less CPU than headless.

### Web TV: Random Effects by Default, Quieter Logos (`web/autopilot.js`, `web/ui.js`, `web/embed.js`, `web/gallery.js`)
- **Changed: MENU › EFFECTS now starts on *Random*:** any FX chain can land on any scene or background. *Auto* (only chains that suit the scene) and *Off* are one step away, and RESET goes back to *Random*. If you already picked a setting, it is kept. In the app, turning effects on means *Random* too (TV v66).
- **Changed: the Spaz logos stay in the background more.** One logo at a time instead of two, sometimes with a pause of none. Each is see-through (55%) and dimmed (75%), and fades in over 8-16 beats and out over 16-32. The next logo comes in while the last one fades out.

### Web TV: Spaz Logos Get Their Own Layer, and Random Effects (`web/renderer.js`, `web/graph.js`, `web/shaders/mixer.frag`, `web/gallery.js`, `web/lite.js`, `web/autopilot.js`, `web/preset.js`, `web/ui.js`, `web/tv.css`, `web/playlists/default_bg.lsdplay`)
- **Changed: the Spaz logos are now a layer of their own, between the background and the scene,** instead of one of the backgrounds. They turn slowly over whichever background is on, and show wherever the scene is dark or see-through. MENU › SCENES › **SPAZ LOGOS** turns them on or off (on by default, remembered on the device; they fade in and out). It works in the lite picture too, where it hides the logos at the front. The logos stay off during a live show from the desktop, where the picture is the VJ's own (TV v65).
- **Changed: MENU › BG CHANGES now starts on *With scenes*:** a new background every two scenes, starting with the listener photos and moving on to the slow ambient scenes. *Hold* still keeps one background, and RESET goes back to *With scenes*. Your choice is still remembered if you set one.
- **New: MENU › EFFECTS › *Random*.** Any FX chain in the rotation can now land on any scene or background, not just the ones that suit it. You get more variety, and sometimes a muddier picture. It takes effect from the next chain (FX or `E` picks one now). *Auto* is still the default, and reduced motion still keeps the flashing chains out.
- Internal: the `spaz-logos` background preset and the `gallerySet` preset field are gone. `renderer.js` draws the logos into their own target, and `mixer.frag` puts them over the background before the scene goes on top.

### Web TV: Volume and EQ in Safari (`web/dsp.js`, `web/ui.js`, `web/menu.js`, `web/tv.css`)
- **Fixed: in Safari, the volume dial did nothing on the live radio.** Safari plays the live stream straight to the speakers, past the page's own volume and EQ (the same Safari quirk that once gave the picture NO SIGNAL). Once the TV notices this, a couple of seconds after the sound starts, the dial sets the stream's own volume instead. On iPhone and iPad, Safari lets only the device's buttons set that volume, so the dial is greyed out on the live radio and says to use the device buttons. Tapes are not affected: the dial works on them everywhere.
- **Changed: in Safari, the EQ is unavailable on the live radio.** For the same reason, it can't reach the live stream: MENU › EQ shows *NOT ON SAFARI LIVE* and its rows are greyed out. It still works on tapes, and your settings are kept (TV v64).

### Web TV: No Gaps After a Reload (`web/dsp.js`)
- **Fixed: after reloading the page, the sound could play for a few seconds, go silent, then come back.** Firefox replayed the bit of the stream it had kept from before the reload, then had nothing until the live stream caught up. The TV now asks for a fresh copy of the stream every time it turns on (TV v63).

### Web TV: Show Names on Two Lines (`web/tv.css`)
- **Changed: the show playing and the next show now get two lines each on the info panel** (top left), so most names fit whole. A name still too long for two lines ends in …. ⤓ SAVE sits at the end of the show's last line (TV v62).

### Web TV: Autoplay (`web/ui.js`, `web/index.html`, `web/tv.css`)
- **New: the TV can turn itself on when you open the page.** A click anywhere still turns it on. A little after you do, the TV asks once: *Turn on by itself next time?* YES or NO. Your answer is remembered on that device; no answer, and it asks again next visit (after three visits without an answer it stops asking). MENU › TV › **AUTOPLAY** (*Ask*, *On*, *Off*) changes it any time, and RESET puts it back to *Ask*. PWR still turns the TV off. The sound starts with it where the browser allows sound on spaz.org (as on the old radio page); where it doesn't, the picture starts and the screen says CLICK OR PRESS A KEY FOR SOUND until you do. Before, a browser that refused sound to `?kiosk` could leave the TV silent with no message (TV v61).

### Web TV: Saving the Jukebox Show Works Again (`web/ui.js`, `web/tapes.js`)
- **Fixed: ⤓ SAVE (and `D`) often gave a 404 for the jukebox show on the radio.** The radio reports where its copy of the show came from (`archives/olde/`), and spaz.org serves only some of those files. The TV now checks that address first; when it isn't there, it finds the show in the TAPES archive list by its file name and saves the archive's copy (`archives/imports/`), loading the list if TAPES hasn't been opened yet. When neither has the show, SAVE is hidden instead of leading to a 404, and `D` says the show is not in the archive (TV v59, v60).

### Web TV: Pictures During Live Shows on iPhone (`web/sidefeed.js`, `web/dsp.js`)
- **Fixed: on iPhone and iPad (Safari), the picture showed NO SIGNAL during the live radio while the music played**, and the sound hiccuped every 10 s or so. Safari plays the live stream out loud but gives the page's sound analysis only silence (a tape's file does come through, which is why TAPES worked). When the TV sees the stream playing while the analysis hears exact silence, it now opens a second copy of the same stream, decodes it itself in one-second pieces and feeds that to the picture only; nothing extra is heard. It stays on for the rest of the visit. On such a browser the live radio downloads twice (about 128 kbit/s more).
- **Fixed: the TV no longer reloads a stream that is still playing.** It reconnects only when the stream has stopped moving for 4 s, not when it is merely quiet, so a quiet stream no longer hiccups (TV v58).

### Web TV: Download Any Show From TAPES (`web/tapedeck.js`, `web/tv.css`)
- **New: every show in the TAPES list has a ⤓ download button** before its name. It saves the show's OGG file without playing it, like the download button on each show in the Spaz Radio app's archive (TV v57).

### Web TV: The Held Background Changes Its Effects (`web/autopilot.js`)
- **Fixed: with BG CHANGES on *Hold* (the default), the background's effects never changed.** The background (the Spaz logos to start with) picked one FX chain when it came on and kept it until you changed the background. It now stays the same background but takes the next chain from the rotation every two scenes (twice TIME), coming in through the usual short dip to black. A background line with its own chain keeps it (TV v56).

### Web TV: The Lite Picture Moves With the Music (`web/lite.js`, `web/gallery.js`, `web/dsp.js`, `web/tv.css`)
- **New: the lite picture follows the music.** While the beat is locked, each layer gives a small pulse on every beat (stronger on the bar, as the music gets louder, and for a few bars after a drop), new photos come in on the beat, and new skies and logos on the bar. A drop brings in a logo straight away. The skies brighten when the music is loud and dim in quiet parts. With reduced motion on, the pulses rest (TV v55).
- **Changed: in lite, the skies never show their edges.** They are zoomed in far enough to fill the screen however far they turn, and use the full-size sky pictures so the zoom stays sharp (about 100 KB per sky, one a minute or so).
- **Changed: in lite, the photos fade out towards their edges** instead of showing a hard border over the sky.
- **Changed: the Spaz logos are two to four times bigger**, in the lite picture and in the Spaz logos background, often reaching past the screen's edges. The one logo on its own solid square keeps its old size in lite, so it doesn't cover everything.
- Internal: lite mode no longer computes the shaders' spectrum, which it never drew.

### Web TV: Save the Show (`web/ui.js`, `web/schedule.js`, `web/index.html`, `web/tv.css`)
- **New: ⤓ SAVE at the end of the track line** (top left of the picture, with the info) downloads the show that is playing: the jukebox's archive show, or the tape in. It is not there during a live show, which has no file yet. Its tooltip gives the format and size. `D` does the same from the keyboard (TV v53).

### Web TV: Spaz Logos Background and a Three-Layer Lite Collage (`web/gallery.js`, `web/lite.js`, `web/renderer.js`, `web/autopilot.js`, `web/preset.js`, `web/presets/spaz-logos.lsd`, `scripts/gallery_curate.py`)
- **Changed: the background now starts with the Spaz Radio logos** from the old radio page: one or two see-through emblems at a time, slowly turning and drifting, so the scene in front stays clear. The listener photos come next in the background rotation (`B` or MENU › BACKGROUND). Logos that came on a plain black or white square have that square cut away (TV v54).
- **Changed: the lite picture is now a collage in the old radio page's three layers:** skies at the back, listener photos drifting over them (smaller than the screen, so the sky shows round them) and a Spaz logo turning in front.
- **New: `gallery_curate.py --set logo` and `--set sky`** download, preview (a click-to-reject grid on a checkerboard) and build the old page's logo and sky folders.

### Web TV: Lite Picture for Older and Slower Devices (`web/lite.js`, `web/renderer.js`, `web/ui.js`, `web/autopilot.js`, `web/sync.js`, `web/schedule.js`, `scripts/gallery_curate.py`)
- **New: a lite picture.** When the browser can't draw the visuals (no WebGL 2, or they fail to start), the TV shows the Spaz Radio photo gallery instead: listener photos fading in over each other while they slowly turn and grow, like the old radio page. Before, the screen stayed black behind a "WebGL 2 is not supported" alert. The radio, menu, schedule, chat and tapes work as usual; CH ▲▼ brings the next photo.
- **New: MENU › TV › VISUALS** switches between *Full* and *Lite* on any device, at once: the sound plays on and the TV stays on (TV v51). Lite uses less battery and data: small copies of the photos (about 4 MB for all of them), fetched one at a time and only while the TV is on. `?lite=1` in the address does the same for one visit.
- **New: on a device too slow for the visuals, the TV switches to the lite picture by itself** (under 12 fps at its lowest resolution for 16 s in a row) and starts in lite on the next visit, without loading the visuals at all. MENU › TV › VISUALS › *Full* tries again; `?lite=0` keeps the full picture for one visit. Embedded in the Spaz Radio app, the app shows its own visuals instead (TV v50).
- **Fixed: on iPhone 6s and 7, iPad Air 2, iPad mini 4 and other devices on iOS 15, the TV stayed black.** Their browser can draw the visuals, but the page used newer calls it lacks; it no longer does (TV v49).

### Modulation Range: Slide, Base/Amount, and How the Dice Rolls (`parameters/CvModulator.kt`, `ui/CustomRangeSlider.kt`, `ui/SeqSection.kt`, `ui/MidiModulatorSection.kt`, `models/PresetModels.kt`)
- **New: drag the bar between a range's handles (or Shift-drag) to slide the whole range** without changing its size. It stops at the ends of the track.
- **New: Base and Amount captions above an LFO, audio or sequencer range.** Right-click either for MIDI or OSC Learn, or click it while a macro knob is learning: a knob on Base moves the range, a knob on Amount opens or closes it. A controller on Base or Amount can push the range past the end of the track; the parameter's limit clamps the result.
- **New: pick what the range dice rolls.** The button under the range's name switches between **Ends** (Min and Max each roll in their own row) and **Base·Amt** (Base and Amount roll separately). A lock on each row pins it, so you can keep a range centred and roll only its size.
- **Changed: the step sequencer and MIDI modulators use the same Min/Max range row** as LFOs and audio, instead of separate Depth and Offset sliders. On a MIDI modulator the knob at 0 gives Min and at 127 gives Max. Their existing settings and rolls are unchanged.
- **Changed: "Depth" and "DC Offset" are now called Amount and Base** in mapping lists and badges. Existing MIDI, OSC and macro mappings keep working.
- **Fixed: a reloaded preset rolled an LFO or audio range differently** from how it was set up: the Min and Max roll ranges were read back as Base and Amount ranges. Presets saved before this fix now roll as they were set up.

### Web TV: Tape Share Links (`web/tapes.js`, `web/tapedeck.js`, `web/ui.js`)
- **New: LINK on a tape's transport strip** copies a link to that moment of the show (`spaz.org/tv/?tape=<show>&t=1h2m`). Opening it cues the show there; turning the TV on plays it. (TV v48)

### Queue Undo
- **Fixed: adding to a queue couldn't be undone.** Q, Shift+Q, the toolbar's enqueue buttons, the right-click Add to … Queue items and the Twister's add-to-queue now each make one Ctrl+Z step, like dropping onto a queue already did.

### Web TV: Audit Fixes, November 2026 (`web/autopilot.js`, `web/beatclock.js`, `web/sync.js`, `web/renderer.js`, `web/ui.js`, `web/embed.js`, `server/server.js`)
- **Fixed: after a live broadcast ended, the TV kept the broadcaster's mix**, effects and background. It now goes back to its own scenes.
- **Fixed: a broadcaster that reconnected knocked viewers off the live show.**
- **Fixed: a scene that couldn't be loaded went on air as a plain mandala under its name.** It is now skipped for a minute.
- **Fixed: after the graphics card reset, the picture stayed black until a reload.** The page now reloads by itself.
- **Fixed: turning the TV off right after turning it on could keep the screen awake.**
- **Fixed: SYNC settings under about 120 ms did nothing during live broadcasts.**
- **Fixed: the picture's hover hint said S for fullscreen**; it is F.
- **Fixed (apps): an app could start with an empty background list.** The catalog now says when it is complete (TV v47).

### Audit Fixes, November 2026 (`export/RealtimeRecorder.kt`, `rendering/pipewire/`, `rendering/TextureReceiver.kt`, `audio/BeatTrackerEngine.kt`, `utils/AtomicFile.kt`, `presets/LibraryIo.kt`, `ui/browser/`, `ui/CustomRangeSlider.kt`, `rendering/SourceDocRegistry.kt`)
- **Fixed: quitting while a recording was still being saved froze the app.** The recording and your session are now saved as normal.
- **Fixed: Linux PipeWire video output could show a torn frame**, and could crash when the output size changed or the output was turned off.
- **Fixed: a PipeWire video input that switched from black-and-white to colour stayed grey.** Two same-named PipeWire sources now keep their numbering between scans and replugs, and a stuck `pw-dump` no longer stops source discovery.
- **Fixed: tempo detection could pick the wrong beat grouping** left over from an earlier estimate.
- **Fixed: adding to, dropping onto, editing or creating a playlist made the output stutter.** Those files, the 60-second session autosave, favorites, recent items and key bindings are now written in the background.
- **Fixed: a preset you had just saved or renamed could briefly drop out of the Sources list.**
- **Fixed: adding to an FX or transition playlist dropped any extra fields in the file.**
- **Fixed: after a failed preset save, unsaved macro-knob changes stopped counting as unsaved.**
- **Fixed: a multi-selection in the FX or Transitions list could be narrowed by a stray click later.**
- **Fixed: creating a playlist that can't be written said nothing.** It now tells you, as does a damaged file that can't be backed up before it is replaced.
- **Fixed: if the sound couldn't be added to a recording**, it was left in a hidden file. It is now saved next to the video as a `.wav` with the same name, and you're told.
- **Fixed: a crash during a file's first save could leave an empty file behind.**
- **Fixed: the tooltips on Audio Response, Input Trim, System Volume, Master BPM, Rate Limit and the step sequencer's Length, Phase, Step Hold and Offset never appeared.**
- **Fixed: rows on the Master CTRL and LEVELS tabs had no description.** They now have one, and their names match the queue names used elsewhere (A/B Queue Prev, Transition Queue Next, Randomize Deck A, …).
- **Changed: a modulator's power button says Mute / Unmute**, the Audio Response tooltip names the Hits signals and the Hi-Mid band, and the Q and Shift+Q descriptions in Shortcuts match what the keys do.
- **Changed: on macOS the trackpad console shows "Not supported on macOS yet"** instead of Ready; it is Linux only for now.
- **New: tooltips** across the OSC and MIDI preferences, Video Export, Preferences and several Edit controls. Go Live explains itself whether it is enabled or not.

### Web TV: The Light Theme Is a Hi-Fi Receiver, and the Default (`web/tv.css`, `web/ui.js`, `web/index.html`, `web/manifest.webmanifest`)
- **Changed: MENU › THEME › LIGHT now dresses the TV as a 1970s hi-fi receiver** instead of an almond cabinet. A brushed-aluminium faceplate sits in a walnut case, the picture behind black glass in a chrome bezel. The knobs are knurled with spun-aluminium caps and a black pointer, the buttons are round metal caps, the channel rocker and the piano keys are brushed aluminium, and the lettering is engraved black. The scene controls sit inside a printed rule, as on a faceplate. The display window is black glass with blue-lit text and a tuning scale along its bottom. The lights on HOLD, CHAT and TAPES, and the legend of the key that is down, glow blue. The chat's blackboard gets a walnut frame to match the case. All the controls are where they were, the dark theme is unchanged, and the picture looks the same in both.
- **Changed: light is now the default theme.** A viewer who picked DARK keeps it; RESET now goes back to light (TV v46).

### Web TV: No LIVE Button, Info on Hover (`web/index.html`, `web/tv.css`, `web/ui.js`, `web/tapedeck.js`)
- **Changed: pointing at the picture shows the info lines**, and on a tape the strip with EJECT, as clicking it did. They go a few seconds after the mouse stops. On a phone, tap as before.
- **Removed: the LIVE button.** It only took a tape out, which EJECT on the strip (and `L`) already does, and "LIVE" lit up over the jukebox was misleading. When a live show starts during a tape, the `TAPE` box now pulses red and the strip comes up with `LIVE NOW: <name> · EJECT OR L`.
- **Removed: the little red light in the display window.** It was a power light and said nothing the picture doesn't (TV v42).
- **Fixed: the beat light in the display window barely lit.** Its flash is a fraction of a beat, shorter than the light's fade-in, so it only reached about a third of its brightness and the green of a locked beat was hard to see. It now lights fully at once and fades out (TV v45).

### Chladni Cymatics Rebuilt (`library/sources/chladni_cymatics/`, `stock_defaults/sources/chladni_cymatics.json`, `rendering/SourceDocRegistry.kt`, `scripts/gen_web_presets.py`, `web/shaders/chladni_cymatics.frag`)
- **Changed: Chladni Cymatics looks like real cymatics.** It used to draw fuzzy, spongy blobs that looked much the same at every setting: the mode numbers were fractions, and the sand was drawn wherever the plate moved little instead of on the lines. Now the plate rings only at whole-number modes. The sand forms thin, even lines on a bare plate, and changing mode throws the sand up and lets it settle into the new figure.
- **New: Plate** picks a square plate, a round plate, or a water dish. The dish gives Faraday wave mandalas, with a **Symmetry** fold count from 3 to 12.
- **New: Pitch Follow** lets the music pick the mode, as the driving tone does on a real plate. The loudest held note between 180 Hz and 3.5 kHz scales the mode numbers, so higher notes give finer figures. Drum hits and the bass don't count, and a new note has to be clearly louder to take over, so with typical music the figure changes every 2 seconds or so. **Pitch Range** sets how far a note moves the modes, from a real plate (only big leaps show) to reacting to small melodic steps; the default doubles the modes per octave. On in the stock default (the PITCH macro knob) and on all five web TV cymatics channels, which also step their modes every few beats instead of every few bars (TV v44).
- **New: Mode Mix** blends each mode with its partner, giving crosses, loops and lattices from the same mode numbers. **Mode Snap** sets how a mode change looks, from a slow blend to an instant jump.
- **Changed controls:** Frequency M/N are now **Mode M/N**, Frequency L is **Symmetry**, Node Sharpness is **Line Width**, Sand Accumulation is **Settled** and Vibration Speed is **Vibration**. Saved presets keep their bindings but look different; the stock default and the five web TV cymatics channels have been redone (TV v40).
- **Stock default:** Mode M climbs two modes and back every 8 beats, kicks throw the sand, a breakdown settles Mode N, and Mode Mix bends the lines over 32 beats. Bass climbing a mode and kicks jumping one are there, switched off. The macro knobs are MODE M, MODE N, MIX and PITCH.

### Web TV Shows Live Shows (`web/schedule.js`, `web/ui.js`)
- **Fixed: the TV never showed `[LIVE!]` or LIVE SHOW for a live stream** unless the show was on the schedule. The Spaz Radio app reads that from radio.spaz.org/playing, which a web page isn't allowed to read. The TV now reads the copy spaz.org/radio uses, so a live show puts `[LIVE!]` on the track line and LIVE SHOW on the source badge, as in the app (TV v39).
- **Changed: the source badge says JUKEBOX instead of STREAM** when Spaz Radio is playing archive shows at random, so the box reads LIVE SHOW, JUKEBOX, TAPE (a show you picked from TAPES) or MIC. LIVE SHOW now means a show is really live: a show on the schedule no longer turns it on when the station says nothing is live. The schedule stands in only when the TV can't read the station's live flag (TV v41).

### Web TV: About Moves Onto the ? Page (`web/index.html`, `web/tv.css`, `web/ui.js`)
- **Changed: no nameplate under the screen.** The Liquid LSD badge between the picture and the controls is gone; the TV already names Liquid LSD at power-on, on the INFO line and in the half-hourly bumper.
- **Changed: `?` is now the about page as well as the keys.** It opens with the Liquid LSD name and logo, and under the keys has the link to liquid-lsd.greenjon.com with its QR code and a link to the Spaz Radio app for Android. MENU › TV › ABOUT opens the same page, and the separate ANDROID APP menu row is gone (the app link is also still at the bottom of TAPES). Clicking a link leaves the page open (TV v38).

### Web TV Keeps the Archive List (`web/tapes.js`, `web/tapedeck.js`, `web/sw.js`, `web/ui.js`, `web/tv.css`)
- **Changed: TAPES opens at once after the first visit.** The list of 3,800-odd archive shows was downloaded again (a 6 MB feed) and re-read every time TAPES was opened in a new visit. The TV now keeps the list in the browser, opens with it straight away, offline too, and checks the feed only when the kept list is more than an hour old. When the feed hasn't changed, it isn't read again.
- **New: a link to the Spaz Radio Android app**, which downloads shows to play offline (the TV doesn't). It's at the bottom of TAPES and on the `?` page. On Android it opens spaz.org/go/; elsewhere, the Google Play page (TV v36).

### Web TV Starts Faster (`web/autopilot.js`, `web/renderer.js`, `web/graph.js`, `web/ui.js`)
- **Fixed: the web TV could stay black for 20 seconds or more on a first visit.** Before showing anything it downloaded all 166 scenes in its playlists; on a phone, or with one slow request, the screen stayed black with an empty SCENE line, and the first scene often seemed to arrive only when CH was pressed. It now fetches just the first scene it picks (and the effects and shaders it needs), so the picture starts in a few seconds; the rest loads in the background, a few files at a time so a channel change isn't stuck behind them.
- **Fixed: a stalled download no longer holds up the TV.** A request that gets no answer for 8 seconds is asked again (three tries); a shader gives up after 15 seconds and is tried again later.
- **Fixed: a channel change made while the TV was starting could be undone** by the first scene arriving after it. The viewer's pick stays.
- **New: TUNING… on screen** while the first scene loads, instead of an empty channel and SCENE line (TV v35).
- **Fixed: the page asked for its files in waves.** The browser found each layer of the TV's code only when the layer before it arrived, then the startup files only once all the code had run, a round trip each (a second or more on spaz.org). `index.html` now asks for all of them at once, catalog.json and the Mandala table are fetched once instead of twice, and the first scene's FX chain candidates are fetched side by side. About a second sooner again on a slow connection (TV v37).

### Fixes From the Checklist Run of 2026-11-15 (`ui/ParametersState.kt`, `ui/DeckControlPanel.kt`, `ui/MixerPanel.kt`, `ui/browser/BrowserPane.kt`, `ui/FxChainHeader.kt`, `ui/browser/PresetListPanel.kt`, `ui/browser/FXBrowserPanel.kt`, `ui/browser/FXQueueActionsPanel.kt`, `ui/browser/FXBgQueueActionsPanel.kt`, `ui/PerformanceClockTriggers.kt`, `export/FFmpegProcessPipe.kt`, `Main.kt`, `web/ui.js`)
- **Fixed: Esc after Ctrl+F still did nothing.** The one-press Esc from an empty Library search box (above) never fired: the search box lets go of the keyboard on that same Esc, so the check for "is the box in use" always said no. Ctrl+F then Esc now leaves the Library in one press; with text in the box the first Esc clears it and the second goes back.
- **Fixed: the first recording froze the picture for about 2 seconds.** Pressing Record (Ctrl+R) the first time checked which video encoders FFmpeg has, including a short test encode on the graphics card, on the drawing thread. The check now runs in the background when the app starts.
- **Fixed: the FX chain menu was titled "Deck A FX FX Chain"** (and "Master FX FX Chain"). It now reads "Deck A FX Chain".
- **Changed (web TV checks only): SCHEDULE doesn't fetch the real schedule under `?nolive`.** A real show on air turned the source badge to LIVE SHOW in the headless check. Viewers see no change.
- **FX queue tooltips say what a step does:** the A/B FX and BG FX ◀ ▶ tooltips (Library and Clock row) say a single effect replaces the whole chain, and the A/B ones that Decks A and B share one queue position.
- **A multi-row drag says what stays behind:** dragging a mixed selection of saved and stock sources (or stock filters) shows `Moving 2 presets (1 stock source stays put)` instead of quietly leaving them out.
- **A second click on a monitor stops browsing,** like the row badges: the deck monitors, their M/letter badges, the main output monitor and the Master badge now let the list go when it is already bound to them in place. Their tooltips say "click again to stop".
- **The user guide** explains the FX queue's whole-look rule, and says the arrow keys stay in the browser while the controller's pane step reaches the queues.

### Fixes From the Checklist Run of 2026-11-14 (`rendering/FxChain.kt`, `ui/browser/BrowserPane.kt`)
- **Fixed: every FX chain showed unsaved changes at launch.** The factory chains from the web TV store no Super Knob, and a missing one counted as a change, so all five starting chains showed `•` and an amber Save. A chain with no saved Super Knob is now clean until something is added to it.
- **Fixed: dropping rows on a playlist in the tree did nothing.** Drag one row or a multi-selection onto a playlist under **Playlists** (Sources, FX or Transitions tab) and it goes in at the end, with a toast, as the user guide already said.

### Library Fixes From the In-App Checklist (`ui/browser/PlaylistMenu.kt`, `ui/browser/PlaylistTargets.kt`, `ui/browser/BrowserPopupHandler.kt`, `ui/browser/LoadedMarks.kt`, `ui/browser/PresetListPanel.kt`, `ui/browser/FXBrowserPanel.kt`, `ui/browser/TransitionBrowserPanel.kt`, `ui/browser/BrowserPane.kt`, `ui/UIManager.kt`, `ui/shortcuts/ShortcutManager.kt`)
- **Fixed: a row loaded in many places showed blank coloured bars.** The same source on all four decks (or an effect in three slots) now shows one `×4` chip instead of unlabelled bars. The chip takes the deck's colour when every slot is on one deck, otherwise grey.
- **Fixed: hovering the deck chips showed no tooltip.** The chips' tooltip and the row's own cancelled each other out. The row's tooltip now starts with `Loaded on Deck A, Deck B...` wherever you hover.
- **Fixed: Esc took two presses after Ctrl+F.** Esc in an empty search box now leaves the Library in one press. With text in the box, the first Esc still clears it and the second goes back.
- **Changed: transitions say Transition Queue.** The Transitions tab's menus read **Add to Transition Queue** and **Add Playlist to Transition Queue**, not A/B Queue. The `Q` shortcut is now called **Add to Queue** in Preferences › Shortcuts, since it adds to the current tab's queue.
- **Changed: Add to Playlist is a submenu of every playlist.** On the Sources, FX and Transitions tabs, the row menu's **Add to Playlist** lists all the tab's playlists, with playlist folders as submenus, so a playlist no longer has to be selected in the tree first. **New Playlist...** (or **New Playlist Here...** in a folder) creates one and adds the rows to it. A toast confirms each add. The one-click **Add to '<playlist>'** for the selected playlist is still there.
- **Fixed: effects added to a playlist from the menu stored their full file path.** Those playlists broke if the library folder moved. They now store the short path a drag stores; playlists made before still work.

### Web TV Key Bank (`web/index.html`, `web/tv.css`, `web/ui.js`, `web/checks/ui_check.html`)
- **Changed: a tidier control panel.** PWR, VOL and CH are bigger; FX, ROLL, HOLD, BARS and REACT sit together on a recessed panel; the channel badge, what the TV is listening to and the listener count share one display window.
- **New: the key bank.** What shows over the picture is now a row of piano keys under the display, like a car radio's: **OFF · INFO · MENU · SCHED · TAPES · ?**. One key is down at a time. **OFF** (new) closes any page and turns INFO off in one press; **?** (new) lists the keyboard shortcuts, as `?` does. INFO goes back down when you close a page opened over it. LIVE and CHAT are round buttons beside the keys (TV v34).

### Web TV Equalizer (`web/dsp.js`, `web/ui.js`, `web/checks/ui_check.html`)
- **New: MENU › EQ.** Bass (120 Hz shelf), mid (1 kHz) and treble (6 kHz shelf), ±12 dB in 1 dB steps, with an on/off switch and FLAT. It shapes only what you hear from the radio or a tape; the picture still reacts to the music as broadcast. Boosting a band turns the overall level down by that much so loud songs don't distort. Off by default, remembered in the browser, and RESET turns it off. Not shown in apps that embed the visuals, since they play the sound themselves (Spaz Radio 2.0.1 has its own).

### Factory Presets and FX Chains From the Web TV (`build.gradle.kts`, `rendering/Mixer.kt`, `defaults/`, `web/sync_manifest.json`)
- **New: 124 factory presets that move with the music.** The scenes the web TV plays now ship with the desktop app too, named without the TV's `web-` prefix (`bass-mandala`, `ambient-crystal`...), with tags that say what each reacts to (`kick`, `bass`, `beat`, `bar`, `ambient`, `groove`, `hard`). The Garden flames are still included.
- **Changed: the 16 stock FX chains are replaced by 35 reactive ones.** Each of the old chains has a reactive version (Hyperspace Trip is now `hyperspace`, Liquid Mercury `mercury` and so on), plus 19 new chains. A fresh install starts Master FX on `warmth`, Deck A on `mercury`, Deck B on `chrome`, Deck BG on `hyperspace` and Deck PV on `prism`. The web TV drops the 16 old chains from its FX list too; it never played them on its own.
- **New: a fresh install opens playing.** Instead of empty decks, the first run puts a factory preset on every deck (`groove-mandala` on A, on air; `tunnel-synthwave` on B; `ambient-tides` on BG; `julia-groove` on PV) with the chains above, so the first thing you see is the app working. Eject a deck to start from blank.
- **Removed: seven leftover development presets** (`3d mandala`, `3d spiral`, `3d spiral 2`, `3d spiral test`, `Deck BG`, `mandala-7`, `mandala-10`).
- An existing library gets the new presets and chains at the next launch (see Factory Presets Update Themselves).

### Liquid LSD for Android Works Out of the Box (`web/renderer.js`, `web/autopilot.js`, `web/embed.js`, `android/lsd-visuals/`)
- **New: an app can raise the picture's render budget** (`maxPixels`) for an external display, and an app built without the photo gallery never shows that background. The web TV and Spaz Radio are unchanged.

### Controls for Apps That Show the Visuals (`web/embed.js`, `web/autopilot.js`, `tests/web/embed.spec.ts`)
- **New: an app showing the web TV's picture can now drive it.** Scenes by channel, next/previous/random, ROLL, HOLD and TIME, auto roll, effects on/off, an FX chain on the scene now or locked for every scene, a locked transition, Follow Music, the background (mode, next/previous, or one by name), and channel skips. The page reports what is on air, the tempo and the settings back to the app. This is for the coming VJ app; the web TV and Spaz Radio look and behave as before.

### The Web TV Works Offline (`web/sw.js`, `web/ui.js`, `web/dsp.js`, `web/gallery.js`, `web/graph.js`, `tests/web/pwa.spec.ts`)
- **New: after one visit the web TV runs with no network.** It now keeps every scene, effect and transition (about 290 files, under 2 MB) and the last 60 gallery photos it showed, and checks them for updates every few hours. Before, it kept only what it had already shown, so offline most scene changes failed. Offline it says `OFFLINE · A FOR MICROPHONE`: turn the microphone on and it plays on the sound in the room (TV v31).
- **Fixed: offline, the microphone couldn't be turned on.** A radio that failed to start was taken for a browser blocking sound, so the TV kept asking for a click and refused the microphone; and the microphone's sound was never analysed if the radio hadn't played first. Both now work.
- **Fixed: a shader that failed to download stayed missing until a reload.** It is now tried again 15 s later.

### Fixes From Scripted Checks, Round 3: Macros, Audio and Video Sharing (`utils/AtomicFile.kt`, `presets/PresetRepository.kt`, `osc/OscCodec.kt`, `ui/NameCheck.kt`, `ui/browser/LibraryFolders.kt`, `audio/SystemAudioVolume.kt`, `ui/VideoExportModal.kt`, `export/RealtimeRecorder.kt`, `rendering/SpoutApi.kt`, `rendering/SyphonBridge.kt`, `ui/PropertiesPanel.kt`, `ui/MacroBindingEditor.kt`, `ui/PerformanceMacroStrip.kt`, `audio/JackClient.kt`, `audio/AudioEngine.kt`, `rendering/pipewire/`, `rendering/TextureReceiver.kt`, `rendering/TextureStreamer.kt`, `rendering/ExternalVideoDiscovery.kt`)
- **Fixed: without FFmpeg installed, Record did nothing and Render Video gave a cryptic error.** Both now say that FFmpeg is needed, and the guide says how to install it on each system.
- **Fixed: effects that move by frame time stuttered more and more over a long night.** TIMEDELTA (the time since the last frame, which feedback and physics effects add up) was the difference of two single-precision times. After 8 hours it swung between 15.6 and 17.6 ms at 60 fps, after a day between 15.6 and 23.4 ms. It is now computed in double precision and stays at 16.7 ms. (TIME itself still loses a little precision after many hours, as in every GLSL app.)
- **Fixed: rendering a long mix offline ran out of memory.** Render Video (Offline) read the whole audio file into memory twice over, so a two-hour mix failed with the standard memory setting (and a failure here closed the app). It now needs half as much: two hours render fine. A file too long even for that shows a message instead of closing the app.
- **Fixed: a big library made the whole app crawl while the Library was open.** With 10,000 saved presets (a flame import does that) every frame took about 150 ms, so the output ran at 6 fps: the app re-read the presets folder from disk, rebuilt the folder tree and drew every row, every frame. It now keeps its listing and checks the folder for changes in the background (a preset added by another program shows within a few seconds; your own saves at once), builds the tree once per change, and draws only the rows in view once a list is longer than 400. Same library, same view: 7 ms a frame, as fast as an empty one.
- **Fixed: recordings longer than a few minutes lost their sound, and stopping froze the output.** Stopping a recording added the sound to the video on the render thread, with a 15-second limit: the picture froze meanwhile, and a set longer than a few minutes takes longer than that (an hour takes minutes), so the app gave up, kept the silent video and deleted the sound, while ffmpeg went on writing in the background. The sound is now added in the background with no such limit (`SAVING...` on the output monitor, Record Output waits), quitting waits for it, and if it ever fails the sound is kept as a `.wav` next to the video.
- **Fixed: a settings file the app couldn't read was replaced without a trace.** If your MIDI or OSC profile, the shader folder list, the last session, favorites, the FX shortlist or your source notes couldn't be read (a typo after editing by hand, or a file cut short before this release), the app started without it and the next save wrote over it; the shader folder list was overwritten at once. The unreadable file is now kept beside the original as `<name>.unreadable`, and a message says so.
- **Fixed: `--no-audio` still started the audio engine a few seconds later.** The background watchdog didn't know about the flag and tried to reconnect JACK or Java Sound three times. With `--no-audio` it now leaves audio alone.
- **Fixed: playlists didn't carry between Windows and Linux or macOS.** A playlist saved on Windows wrote entries in subfolders as `garden\curated\x.lsd`; on Linux and macOS a backslash is an ordinary character, so those entries were missing. Entries are now written with `/` (which Windows reads too), and backslash entries in older playlists resolve, move and delete everywhere. A preset in a folder next to the presets folder whose name starts the same (`presets2`) is no longer treated as inside it when presets move.
- **Fixed (untested on macOS): Syphon would leak memory steadily.** The list of Syphon servers is checked every 2 seconds on a background thread, and frames are published from the render thread; neither had an Objective-C autorelease pool, so every server list and name made there was never freed. Each Syphon call now runs in its own pool.
- **Fixed: opening Preferences > Audio could freeze the whole app, picture included.** Without JACK (always on Windows and macOS, and on Linux when JACK isn't running), the input device list was built on the render thread, and Java Sound's device probe can wait forever on a sound card another program holds. The crash test caught it: two runs froze for good on that screen. The list is now built in the background; the menu shows System Default and "Scanning for devices..." until it's ready, and Refresh waits for the scan to finish.
- **Fixed: a save that failed partway could destroy the file it was replacing.** Presets, chains, transitions, playlists, the session, MIDI and OSC mappings, macro banks, shortcuts and the other library files were written in place: with the disk full (or the app killed mid-write) the old file was already emptied, and what was left was cut off and unreadable. Saving now writes a new file next to it and swaps it in only when it's complete, so the old one survives any failure. Checked with a deliberately full disk: the preset stayed byte-for-byte as it was.
- **Fixed: a failed preset, transition or playlist save said nothing.** Only FX chains showed a message. Every save now shows what went wrong, for example `Could not save preset tt_alpha.lsd: No space left on device` or `... the file is read-only`. A deck whose save failed keeps showing its unsaved changes, so you can save again once there's room.
- **Fixed: a name the computer can't use as a file name was taken without a word.** Save As, Rename, New Playlist and Export as playlist accepted names such as `AC/DC` (saved as `DC` inside a new folder `AC`; Rename just did nothing), `Mix: 1` or `CON` (fine on Linux, unsavable on Windows). Each of these dialogs now says under the field what's wrong (`Names can't contain / \ : * ? " < > |`, `'CON' is reserved on Windows.`) and won't confirm until it's fixed; after Enter on a refused name the field keeps the keyboard so you can correct it. Accented names (`Café Ñandú`) work as before.
- **Fixed: on Linux started with a plain `C` or `POSIX` locale (a service, a minimal system), names with accents were saved as `Caf?`.** Java writes file names in the locale's character set. `run-linux.sh` now switches to a UTF-8 locale for the app when the system's isn't one.
- **Fixed: OSC controls that send doubles or 64-bit integers did nothing** (some Max, SuperCollider and Python setups send these). The app only read 32-bit floats and ints; a double (`d`) or 64-bit int (`h`) was dropped, and any argument after an unknown type was read from the wrong place. Doubles and 64-bit ints now work like floats, other OSC types are read past correctly, and a type the app doesn't know ends the message instead of garbling it.
- **Changed: numbers always use a dot decimal.** On systems with a decimal comma, some readouts showed `128,0 BPM` while others showed `0.5`, and numbers handed to other programs could be misread. The English UI now formats numbers the same way everywhere.
- **Fixed: on Linux systems with a decimal comma (German, French and others), the input volume control did nothing.** The volume was sent to `wpctl` as `0,50`, which it rejects.
- **Fixed (untested on macOS): Syphon could be blocked by Gatekeeper.** The macOS launchers removed the download quarantine only from the bundled Java; the Syphon framework in `library/natives` stayed quarantined. They now clear it for the whole app folder.
- **Fixed: on Linux the app could appear twice in the desktop menu.** Its desktop entry named two main categories (AudioVideo and Graphics); it now uses AudioVideo with Video.
- **Fixed: Esc didn't close the Render Video (Offline) dialog.** It now closes it like the other dialogs (not while you're typing in a field, and not during a render).
- **Fixed: recordings played back too fast when the app ran below the recording frame rate.** Record Output wrote one video frame per rendered frame into a 60 fps file, so 11 seconds recorded at 30 fps became a 5-second video that ran ahead of its audio. Frames are now placed by the clock (repeated or skipped as needed), so the video keeps real time and stays in step with the sound at any frame rate.
- **Fixed (untested on Windows and macOS): Spout and Syphon video sharing could not have worked.** On Windows the release zips didn't even include SpoutLibrary.dll, and the app called Spout functions by names the DLL doesn't export (it only exports `GetSpout`, a C++ object). The release build now downloads the Spout 2.007.017 library (pinned by checksum) and the app calls it through its real interface. On macOS the Syphon server was created with a method Syphon doesn't have, and frames were published through a call that can't pass its arguments correctly on Apple Silicon; received frames were the wrong texture type and leaked. Both are rewritten against the libraries' real interfaces, checked as far as possible without the hardware. Please report whether sharing works.
- **Fixed: light theme text that couldn't be read.** Unselected Value / LFO / SEQ and SRC / FX tabs and the Edit rail were dark buttons with dark text; the Clock row's BPM readout, AUDIO / LINK and the transition fade time were the same; FX slot names were grey on grey; labels of knob-driven rows were bright cyan on white; the scope's time dropdown showed no text. They now use the light theme's surfaces and ink (driven rows in a deep teal). The scopes stay dark screens, like the monitors. The dark theme is unchanged.
- **Fixed: PipeWire video on Linux didn't work in either direction.** Shared feeds offered no video format, so no app could connect; they also read the app window instead of the chosen feed. Live video input couldn't connect to anything and assumed every stream was 1920x1080 RGBA. Both now negotiate properly: the shared feed is a video source node other apps can read (checked with GStreamer), and External video takes RGBA, BGRA, RGBx, BGRx, webcams' YUY2 and IR cameras' GRAY8 at any size, the right way up. A webcam and its IR sensor with the same name now show as two entries, so you can pick the one you mean. Frames go through shared memory; the old claim of GPU (DMA-BUF) sharing was never true and is gone from the guide.
- **Fixed: when PipeWire or JACK restarted while the app ran, its audio stayed dead.** The app never noticed the server going away, so it didn't reconnect. It now notices and reconnects on its own within a few seconds; you may need to reconnect its inputs in your patchbay if your session manager doesn't. The log also no longer claims reconnecting is turned off after an ordinary failed attempt.
- **Fixed: a knob locking an LFO bound showed its internal name.** Properties read `[lfoMin] controlled by THICK [K2]`, and the binding popup and Perform strip did the same. They now say `Min`, `Speed` and so on.

### Fixes From Scripted Checks, Round 2: Undo, Menus, Upgrades, Memory (`ui/PerformanceDeepEditBay.kt`, `ui/ParametersRenderer.kt`, `ui/DropdownStyleHelper.kt`, `build.gradle.kts`)
- **Fixed: one Ctrl+Z undid two steps in the pair view and Chain view.** Two loads in a row went back together, and the second press found nothing.
- **Fixed: Reset Parameter to Default couldn't be undone.** Ctrl+Z brought back the modulators but not the value or its random range.
- **Fixed: right-click menus near the bottom of the window were cut off.** At 1280x720 the Edit row menu lost its last items, Metaknob Target among them, on lower rows. Menus near the top or bottom edge now open away from it.
- **Fixed: unzipping a new version over an old one overwrote shaders you had edited.** The zip carried a copy of the bundled sources. They now come only from the app itself, which keeps edited files. `Getting Started` now says how to upgrade.
- **Fixed: on Linux with an NVIDIA card, memory grew all the time the app ran.** It held on to about 20 MB more each minute under X11, whatever was on screen, and reached 5.8 GB after 8 hours. The cause is the driver's threaded optimizations, so the Linux launchers now turn them off. To turn them back on, set `__GL_THREADED_OPTIMIZATIONS=1` before starting the app.

### Fixes From Scripted Checks: Simulated Twister, Browser Tests, Music (`web/renderer.js`, `web/autopilot.js`, `web/sw.js`, `web/tv.css`, `ui/browser/QueueKnobs.kt`, `ui/SeqSection.kt`, `ui/PerformanceDeepEditBay.kt`, `presets/DeckOps.kt`, `tests/web/`)
- **Fixed: on the web TV, the GPU test passed every machine in Chromium browsers,** so Intel laptops got the heavy scenes meant for fast GPUs. It timed a call that doesn't wait for the GPU. It now does: the RTX A2000 measures 4 ms and an Intel UHD 61 ms against a limit of 12 ms, so slower machines keep the light scenes (TV v29).
- **Fixed: a web TV breakdown could miss its calm look.** If the breakdown began during a scene change, the calm scene waited out a full 16 bars, usually past the drop. It now fades in at the next bar line (TV v29).
- **Fixed: the installed web TV could fail to open offline.** After a single visit, six code files were missing from its cache, and an address with options such as `?kiosk` never opened offline (TV v29).
- **Fixed: `?kiosk` kept showing the pointer over the picture.** It now hides after 3 s (TV v29).
- **Fixed: the sequencer toolbar never wrapped.** At 1280x720, Clear was cut to a sliver you couldn't click, and the Snap menu was off the edge entirely. They now move to a second line.
- **Fixed: Twister, Shift + tap on knob 16 ignored the row chosen with knobs 14 and 15.** Turning knob 16 to pick the item cleared that row, so the item went in after the playing row or at the end, and a second one landed before the first. Items now go in after the chosen row, in order.
- **Fixed: Edit on an empty deck had no side rail,** so Back was the only way out. The rail now stays.
- **A damaged preset file now says so.** Loading one did nothing visible; a toast now says it can't be loaded, and the deck keeps what it had.
- **New `tests/web`: a Playwright suite for the web TV.** It runs on a local server with a fake radio that plays synthesized music with known beats and can drop out, and nothing reaches the real radio or chat. `npx playwright test`; long measurements with `LONG=1`.

### Library Decisions and a New Default (`ui/FileSystemManager.kt`, `ui/browser/PlaylistEdit.kt`, `ui/browser/BrowserPane.kt`, `ui/browser/PresetListPanel.kt`, `presets/SessionSerializer.kt`, `ui/AppPreferences.kt`)
- **Randomization is now on by default.** The dice, range sliders and Clock RAND block show from the first run, since every stock source, effect and transition ships random ranges. It only adds controls: nothing rolls until you ask. A settings file from before this turns it on once; after that, turning it off in Preferences > General sticks. The step sequencer was already on by default.
- **A delete that can't reach the trash now says so.** Where a drive refuses the trash, the file is still deleted, and a toast tells you it was permanent. The delete dialogs now say "where the drive has one".
- **FX and transition playlists keep short paths.** Renaming, moving or dragging in a saved item wrote its full path into the playlist, which broke when the library moved to another machine. Playlists written before this keep any full paths they already hold.
- **The folder button follows a selected playlist.** With a playlist or a playlist folder selected, it now makes the folder among your playlists, not under Saved presets. Clicking the Playlists heading selects nothing, so use its right-click New Folder from there.
- **No more red `[!]` for a preset that merely uses something switched off.** With randomization off, such a preset now looks normal, with a quiet note in its tooltip. Real warnings (audio, MIDI or the sequencer off) keep the mark.
- **Fixed: after a restart, a deck playing a stock source read `Deck A · Aurora ribbons`,** and Save wrote a preset called `Deck A`. It now reads as it did before the restart, and Save asks for a name.
- **Fixed: after a restart, Save on a preset in a subfolder wrote a new copy at the top of `presets/`.** The deck now finds its file again, when exactly one preset has that name.

### Fixes From an Automated Pass Through the App (`library/sources/`, `ui/SavePresetModal.kt`, `ui/browser/BrowserPane.kt`, `ui/UIManager.kt`, `presets/PresetManager.kt`, `ui/DropdownStyleHelper.kt`, `macro/TransitionMacroSync.kt`, `ui/TooltipHelper.kt`)
- **Fewer dud die rolls.** Quasicrystal no longer rolls Style 3, and Wave Ripples no longer rolls Styles 2 and 3, which came out nearly black (Wave Ripples' Style 3 goes only because the range can't skip Style 2). KIFS Storm stays out of the lowest Scale values, which went white, and Domain Warp's Gloss rolls lower. You can still pick all of these by hand. Near-black or white rolls: Quasicrystal 6 of 20 to 3 of 40, Wave Ripples 8 of 40 to 1 of 40, KIFS Storm 5 of 20 to 3 of 40, Domain Warp 6 of 20 to 6 of 40. Desktop and web TV (TV v28).
- **Fixed: every FX chain showed as unsaved at launch.** The amber Save and the `•` were lit on all five chains as soon as the app opened, on a fresh install too. Chains now start clean, and a real change still marks them.
- **Fixed: dragging a selection of FX or transitions carried only one.** Pressing a row in the selection cut it down to that row before the drag began. A plain click still narrows it to that row.
- **Fixed: Luminous Flash's Intensity knob did nothing.** A Metaknob link meant for effects held it in place. Transitions have no Metaknob now, so all their knobs work.
- **Fixed: Gyroid Hyperspace kept flashing black.** The camera flies through the walls, and every time it was inside one the whole frame went black, for up to 0.7 s, with or without music. It now shows what lies beyond the wall. Desktop and web TV (TV v27).
- **Fixed: Mandelbox opened as a diamond.** It now opens square-on to a face. Saved looks that use Mandelbox appear turned by 45 degrees. Desktop and web TV (TV v27).
- **Fixed: a crash in Save As.** Saving a preset loaded from a full file path, outside the Library's own paths, closed the app when the Folder dropdown drew.
- **Fixed: the preset Rename, Clone and Save As dialogs ignored the keyboard.** The name field now has the keyboard when the dialog opens, Enter confirms and Esc cancels, like the other dialogs.
- **Fixed: Ctrl+Z did nothing with the Library maximized,** even where a toast offered it, such as after clearing a queue.
- **Fixed: Save after deleting a loaded preset wrote the file back without asking.** The deck now keeps playing as an unsaved preset, and Save asks for a name.
- **Fixed: a playlist's missing items were out of sight.** The "not found" line with Find, Locate and Remove sat below the list's empty drop area, so it needed scrolling to. It is now above the rows.
- **Fixed: menus opened near the right edge were cut off** by the window, such as the monitor drag menu at 1280x720. They now open to the left of the pointer.
- **Fixed: Transitions row knob captions were cut names** such as `BURNSPREAD` and `GLOWINTENS`. They now read like the other rows, `BURN SPREAD` and `GLOW INTENSITY`, with `...` only when too narrow.
- **Fixed: tooltips could end in `MIDI: CC -1`** on controls with no controller assigned.

### Licenses and a Smaller Download (`build.gradle.kts`, `src/main/notices/`)
- **The app now ships its third-party license notices:** `THIRD_PARTY_NOTICES.txt` and `LICENSE` are in every release zip, and the font licenses sit beside the fonts.
- **Each download is about 23 MB smaller.** The website generator's Markdown and PDF libraries no longer ship in the app, since it never used them. Nothing changes in how the app behaves.

### Audio Clock: The Beat Now Lands on the Music (`audio/BeatPhaseLock.kt`, `audio/AudioEngine.kt`, `cv/CVRegistry.kt`)
- **Fixed: with the Audio clock, the beat was not lined up with the music.** The app measured the tempo but never where the beats fell, so beat-synced motion landed on the music only by chance unless you pressed TAP or SNAP, and then it slowly drifted away again. It now follows the music's beats. Against the beat grids of 150 tracks analysed in Mixxx, beats within 70 ms of the grid are up from 30% (chance) to 53%.
- **TAP and SNAP still have the last word.** If the app settles on the off-beat, tap or SNAP where the beat should be, and it keeps following the music from there until the tempo moves or the track changes.
- On speech and beatless ambient music, the clock is left alone. It takes about 5 seconds at a steady tempo to start following, and a large move to a new beat waits about 2 seconds, then jumps forward.
- **Fixed: with Ableton Link, the beat could stay ahead of your Link peers.** After a small backward move in the Link timeline, the output could stay up to a quarter of a beat ahead until something reset it. It now eases back.

### Web TV: Follows the Beat Far More of the Time (`web/onset-worklet.js`, `web/beattrack.js`, TV v26)
- **The web TV now finds the tempo the way the desktop does.** Outside a live broadcast, beat-synced motion stays on the music's tempo far more of the time, and the beat light stays on: time locked across 43 DJ mixes is up from 49% to 79%.
- **Fast and syncopated music reads properly.** Drum and bass now reads about 174, or sometimes 87, instead of wandering around 115. On a 100-minute mix with many tempo changes, checked by hand in Mixxx, agreement including octaves is up from 45% to 89%.
- **Fixed: the beat could sit noticeably ahead of the music** (up to about 130 ms on a test kick) after a small correction, until the next one. It now eases back. This also applies during live broadcasts.
- **Fewer visible jumps.** The beat now jumps less than half as often, because a jump has to hold for about 2 seconds first. On speech and ambient shows the clock stays calm rather than chasing a beat that isn't there.
- A new tempo takes about 5 seconds longer to reach the picture. Beat placement itself is only slightly better, so dense breakbeats can still land off the beat.

### Tempo Tracking: Right at Any Buffer Size, and Far Steadier (`audio/BeatHopper.kt`, `audio/BeatTrackerEngine.kt`, `audio/AudioEngine.kt`)
- **Fixed: the tempo was wrong at low-latency buffer sizes.** At a 64-frame JACK buffer a 128 BPM kick read as 200 BPM, and 193 at 128 frames. Tempo now reads the same at any buffer size.
- **The tracker now looks at where the accents fall**, not only at what repeats, so it stops locking onto syncopation. Drum and bass that used to read 115 or 87 now mostly reads 174.
- **It holds on much better.** Checked against BPM tags on 313 tracks across jazz, blues, reggae, rock, techno and more: time locked is up from 64% to 91%, and agreement including octaves is up from 72% to 83%.
- A new track takes about 2 seconds to lock, since two beats are not enough to judge a tempo.
- Everything that follows the beat changes with it: beat-synced LFOs and sequencers, the bar count and the downbeat. Tap tempo, Ableton Link and manual BPM work as before.

### Audio: Cleaner Hits, a Hi-Mid Band, Energy per Band (`audio/TransientDetector.kt`, `audio/AudioAgc.kt`, `audio/AudioEngine.kt`, `cv/AudioSignals.kt`, `web/dsp.js`)
- **Transient modulators now follow drum hits.** The old signal was close to full most of the time on real music, so kicks barely stood out. It now scores each rise against what the band has just been doing, then sizes it against the band's own recent strong hits, so rock's snares and hats and a kick under a long sub use the range as fully as electronic music does. A breakdown still reads quiet. Checked on electronic mixes, drum and bass, dub, rock and jazz: bass-driven transients spend about half as long above 50%, and more separate hits get through.
- **Every preset and stock response using Transient changes feel**, with no edits needed: more contrast between hits, and less motion on average. If a look feels too calm, raise its range or Audio Response.
- **Fixed: sustained bass no longer reads as hits.** At a 64-frame JACK buffer, a held 50 Hz note read as full scale all the time. It now reads as nothing at every buffer size.
- **Fixed: the audio buffer size no longer changes how hard a kick hits.** A kick now reads the same at 64 to 1024 frames.
- **Fixed: short hits could be missed.** Modulators read once per frame, and a spike could come and go between reads. A hit now lasts long enough for any frame rate from 30 fps up to see it.
- **New band, Hi-Mid** (about 2-5 kHz): snare crack, vocal edge and guitars, which fell between Mid and High. It's in the Frequency Band list for Continuous and Transient.
- **New Section signals: Bass, Mid, Hi-Mid and High Energy.** Like Energy, but for one band, so a look can follow the hats coming in or the bass leaving.
- The Transient button now reads **Transient (Hits)**, and Preferences > Audio Hardware has scopes for the new signals.
- **Fixed**: the Frequency Band tooltip gave the wrong ranges for Mid and High.
- The web TV gets the same signals: the new hits since v23, sized against the band's recent hits since v25. Beat and downbeat detection are unchanged.

### Web TV: Menus With the TV Off, Pages in the Menu, a Source Badge (`web/menu.js`, `web/ui.js`, `web/index.html`, `web/tapedeck.js`, `web/dsp.js`, `web/tv.css`)
- **MENU, SCHEDULE, TAPES and the `?` shortcuts now open with the TV off**, and using them leaves it off. Settings can be changed before turning it on. TAP SYNC, BACKGROUND, SKIP THIS CHANNEL and AUDIO INPUT need the picture or the sound, so they stay dimmed until then and say why.
- **Picking a tape with the TV off turns it on and plays the tape.** Picking a channel in MENU › SKIPPED does the same for that channel.
- **The light theme's badge is now dark text on a light window**, which is easier to read and fits the cabinet.
- **The mouse wheel only changes a menu value with the cursor directly on it.** Anywhere else it scrolls the list, and a scroll that carries a value under the cursor stays a scroll until it pauses.
- **Menu rows are easier to follow across**: faint stripes, a brighter stripe under the cursor, and a narrower list.
- **The badge keeps the channel during a live show too**, with no more `LIVE` in its place. Above it, a new **source badge** says what the TV is listening to: `STREAM`, `LIVE SHOW`, `TAPE` or `MIC`. Hover it for the show's name.
- **Shows streamed in real time get `[LIVE!]` before their title**, as in the Spaz Radio app, and count as `LIVE SHOW` on the source badge. The title comes from the same `radio.spaz.org/playing` feed the app reads. That feed needs a CORS header before browsers can read it; until then the title appears without `[LIVE!]`.
- **The menu is now three short pages**: SCENES, SOUND and TV. It opens on the page tabs, on the page you used last: `←` `→` or `Tab` change page, `↓` goes into the rows, and clicking a tab works too.
- **The help line now always shows**, under the rows. It explains the selected row or the one under the cursor, and replaces the hover tooltips on the rows.
- **CHAT, TAPES and SCHEDULE left the menu**, since each has its own button and key. **EXIT** gave way to a **✕** at the top right.
- **Fixed**: the menu jumped back to the selected row whenever a new scene or background came on while it was scrolled.
- **Fixed**: turning the TV off with the menu open left the menu on the dark screen.
- The TV's version is now v24.

### Web TV: A Light Theme, and How Many Mutants Are Watching (`web/tv.css`, `web/ui.js`, `web/index.html`)
- **New MENU › THEME: dark or light.** Dark is the default. Light is an almond cabinet in a sunlit room, with ivory knobs and buttons, an aluminium nameplate and an oak frame on the chat's blackboard. The choice is remembered in the browser, and RESET puts it back to dark. The picture, its on-screen display and the chat's slate look the same in both.
- **The dark theme shares the new materials**: a fine grain on the cabinet and a soft pool of light on the wall behind it. Its colours are otherwise unchanged.
- **New line under the station badge**: `12 mutants watching TV.`, everyone on the Spaz Radio stream right now, in any player (the same number the Spaz Radio app shows). It refreshes every 30 seconds while the TV is on, and is blank when the count is zero or can't be read.
- The badge now stays on the right when the controls wrap to a second row.
- The TV's version is now v22.

### Web TV: Keys That Match Their Names (`web/ui.js`, `web/index.html`, `web/tv.css`)
- **Some keys moved, so a button's key is its first letter**: `R` is ROLL (was `D`), `S` is SCHEDULE (was `G`), `F` is fullscreen, as on other video players (was `S`), `E` is the next FX, for effects (was `F`), and `J` jumps to a random channel (was `R`).
- **New**: `U` mutes and brings the volume back. `Space` pauses a tape while one is in; with no tape in it still holds the scene, and `H` always does.
- **The `?` page is grouped** into Channel, Scene, Sound, Screen and Tapes, with each key's letter lit in its name.
- MENU › INPUT is now **AUDIO INPUT**, to go with its key, `A`.
- **Fixed**: the REACT dial's tooltip said double-click goes to 200%; it goes to 100%.
- The TV's version is now v21.

### Web TV: TAPES, the Spaz Radio Archive on the TV (`web/tapes.js`, `web/tapedeck.js`, `web/dsp.js`, `web/autopilot.js`, `web/ui.js`, `web/index.html`, `web/tv.css`, `web/chatboard.js`, `web/renderer.js`, `web/sw.js`)
- **New TAPES button on the web TV** (also `T`, or MENU › TAPES): the whole Spaz Radio archive, about 3,800 shows back to 2013, over the picture. Type to search by name or date. RANDOM TAPE lands on any show, ON THIS DAY finds today's date in every year, and RESUME goes back to the show you last stopped.
- **The picture follows the tape**: a tape is an audio input like the radio, so the beat, the levels and the audio-reactive scenes all follow the old show. The badge reads `SPAZ RADIO • TAPE`.
- **Transport strip** along the bottom of the picture, with the rest of the info (click the picture, or INFO keeps it up): eject, back and forward 30 seconds, pause, and the show's waveform to click or drag. Keys: `K` pause, `,` `.` 30 seconds, `<` `>` 5 minutes. The phone's lock screen can seek too.
- **New LIVE button** (`L`) goes back to the radio. LIVE is lit while the radio is playing and TAPES while a tape is in or its list is open. If a live show starts during a tape, the tape keeps playing, the LIVE button pulses red, and `LIVE NOW: <name>` comes up once. Viewer controls stay yours on a tape.
- **Your place is remembered** per show, in this browser, for the last 50 shows. Turning the TV off and on keeps the tape in; a reload starts on the radio, with RESUME in the list. At the end of a show, the TV goes back to the radio.
- **Chat stays on the live room**, with a small note on the board that you're on a tape.
- Not in the Spaz Radio app's embedded picture (the app has its own archive tab) or under `?kiosk`.
- **Fixed**: `CLICK OR PRESS A KEY FOR SOUND` could stay on screen after sound had started, if the stream failed at power-on and then came back.
- The TV's version is now v19.

### KIFS Storm: The Original KIFS Is Back (`library/sources/kifs_storm/kifs_storm.fs`, `stock_defaults/sources/kifs_storm.json`, `rendering/SourceDocRegistry.kt`)
- **New source, KIFS Storm**: the first KIFS, removed when it was too heavy for integrated graphics. It sits next to the current KIFS and does the opposite: every fold level turns freely, so nested cubes tumble against each other and fill the frame, coloured in flat neon with glow in the creases.
- **Tumble Speed** (new) keeps it moving on its own, each axis at a different rate. The original only moved when you put a modulator on its Fold Angles.
- Randomizing it rolls the full circle on every Fold Angle, as before, plus the shape, the offsets, the scale and the colouring. Out of the box it tumbles faster with loudness and spins harder on the drop, the kick pushes the copies apart and flashes the glow, and the crease neon dims in a breakdown. Macro knobs: TMBL, SCALE, SHAPE, NEON.
- **Fixed** from the original: Repeat Spacing drew stripes with Repeat 3D off and a blank frame with it on. Now it tiles the fractal into a lattice with the camera in a corridor between the copies, and Fly Speed flies down it. Repeat 3D is now an on/off switch.
- Its knobs use the same 0 to 1 ranges as the other sources (Scale, Fold X/Y/Z, Zoom, Repeat Spacing, Fly Speed, Trap Glow and Normal Frequency were in raw units before).
- GPU-heavy (the browser triangle).
- **On the web TV too** (and the Spaz Radio app, through its content updates): three new channels at the end of the list, so no channel is renumbered: CH 130 is the desktop's stock look, CH 131 a tumbling storm under the kaleidoscope chain, CH 132 a flight through the endless lattice. They count as big GPU scenes, so they only play where the TV's GPU check passes. The TV's version is now v18.

### 3D Elevation: Plane Separation Leaves Tri-Axial Alone (`default_filters/3d_elevation.fs`)
- **Changed**: in Tri-Axial mode (three planes crossing at one shared centre) Plane Separation now does nothing. It used to push each plane out along its own axis, so the three slid apart in different directions and the shape lost its symmetry. The other modes are unchanged.

### KIFS Gets an Icosahedral Type (`library/sources/kifs/kifs.fs`, `rendering/SourceDocRegistry.kt`, `stock_defaults/sources/kifs.json`, `web/presets/stock-kifs.lsd`)
- **New Fractal Type 4, Icosahedral**: the Icosahedron source's symmetry, nested many levels deep, so every face holds smaller frames that hold smaller frames again.
- **New Vertex knob** (icosahedral type only) picks the outline: icosahedron at 0, truncated icosahedron (a football) near 0.3, icosidodecahedron at 0.5, truncated dodecahedron near 0.7, dodecahedron at 1. Low values (0.1 to 0.25) carve deep recessed panels inside raised frames.
- **Color Mode 1 on this type is a two-tone**: raised frames and recessed panels get opposite hues. Hue Offset picks the frame colour; about 0.08 gives copper frames over blue panels.
- About as heavy as the other types (lighter than Menger on the RTX A2000). Randomizing the source now also rolls this type and its Vertex.
- The web TV gets it too: its KIFS channel (`web/presets/stock-kifs.lsd`, `web/shaders/kifs.frag`) rolls the new type and Vertex the same way. The TV's version is now v17.

### Web TV: The Gallery Recovers From a Bad Start (`web/gallery.js`, `web/ui.js`)
- **Fixed**: if the photo list or the first photos could not be loaded (a slow or dropped connection, or a publish in progress), the gallery stayed blank until the page was reloaded. It now tries again every 20 seconds.
- **Fixed**: MENU › BACKGROUND showed `---` after BG CHANGES came back from *Off*, even once the background was back. The row now names the background whenever it changes.
- The TV's version is now v16.

### Web TV: MENU › BACKGROUND Steps From the Background on Screen (`web/autopilot.js`, `web/ui.js`)
- **Fixed**: MENU › **BACKGROUND** (◀ ▶) and `B` stepped from a background the TV had already lined up at random, not from the one on screen, so ◀ often never got back to the photo gallery. The row also kept showing the old name until the change was done, so it could read *spaz gallery* while another background was on. Steps now go through the list in order from the background on screen, and the row names the new one as soon as you press.
- Turning MENU › BG CHANGES from *Off* back on brings back the background that was on before, not a random one.
- The TV's version is now v15.

### Web TV: The Spaz Radio Photo Gallery Is the Background (`web/gallery.js`, `web/gallery.json`, `web/presets/spaz-gallery.lsd`, `web/playlists/default_bg.lsdplay`, `web/renderer.js`, `web/autopilot.js`, `web/ui.js`, `scripts/gallery_curate.py`)
- **The TV's background is now the listener photo gallery from the old Spaz Radio page** (spaz.org/radio, the photos added with "Add Pic"), drawn the way that page drew them behind the player, only smoother: a new photo comes in on the beat every few beats and fades in over several more, then turns and grows slowly around a point off its middle, so it swings across the screen as the next one comes in on top. Photos keep their shape. The background's effects still apply on top of it.
- For now it plays the 200 earliest uploads (2013 to 2017), until a hand-picked set replaces them. Only a few photos are held at a time, and a new one is fetched about every 20 seconds.
- **Curating the photos** (for whoever runs the TV): `scripts/gallery_curate.py download` copies every upload into `gallery-curate/` (kept out of git), `preview` plays them one by one on the real TV at `localhost:8000/?gallery=curate` with each name on screen (`Delete` rejects the photo on top, `U` puts it back, `.` brings the next one in), and `build` turns what is left into small copies in `web/gallery/` that the usual publish uploads to spaz.org/tv.
- **MENU › BG CHANGES now starts on *Hold***, so the gallery stays. `B` and MENU › **BACKGROUND** still step to the other backgrounds (and back to the gallery), and *With scenes* brings back a new background every two scenes. RESET goes back to *Hold*.
- The Spaz Radio app needs an update to show the gallery: the content it downloads now asks for engine 3, so the app's current release keeps its own backgrounds until then.
- **The Spaz Radio app gets the gallery too**, with the photos built into the app at phone size (768 px, about 11 MB), so it works offline: `scripts/gallery_curate.py export DIR` makes that copy, and the app's `scripts/sync_visuals.sh` runs it. A new curation reaches the app with its next release.
- The TV's version is now v14.

### Web TV: ROLL, Background and Effects Controls, Channel Skip (`web/autopilot.js`, `web/ui.js`, `web/index.html`, `web/tv.css`, `web/menu.js`, `scripts/gen_web_presets.py`, `web/presets/web-*.lsd`, `web/fxchains/*.lsdfxchain`)
- **New ROLL button** (or `D`): a new variation of the scene on air. Its settings, and its effects', roll new values that glide in and land on the next bar line. Settings that come in steps (a colour mode, a number of petals, Mandala's recipe) change on that bar line instead of sweeping through every step on the way.
- **Every scene now varies.** The hand-tuned scenes, backgrounds and FX chains used to come up exactly the same every time; now each setting that moves rolls within a narrow span (15% of its range, 30% for hues) around its tuned value, every time the scene comes on and on each ROLL. Stepped settings and mode switches, zoom (it decides how much of the screen the scene fills), feedback strength and settings that are fully off or fully on stay as tuned; small values move by at most half of themselves, and speeds keep their direction and never stop; fine-dot and thin-line scenes only get bigger, thicker or brighter, never fainter, and every other scene's brightness and glow only roll down, never brighter. A scene still looks like itself.
- **MENU › AUTO ROLL**: off, or a roll every 4, 8 or 16 bars. Best with HOLD on: the scene stays and keeps changing.
- **Pick the background**: `B` puts on the next one, and MENU › **BACKGROUND** steps through them. MENU › **BG CHANGES**: *With scenes* (every two scenes, as before), *Hold* (stays until you change it), or *Off* (no background at all). The background only shows where the scene is dark or see-through.
- **MENU › EFFECTS**: *Auto* (as before) or *Off*, for the scenes and backgrounds without any FX. With effects off, FX (or `F`) says so and the info panel reads `FX: OFF`.
- **MENU › FOLLOW MUSIC**: *Off* stops the breakdown and drop moves (a calm scene for a breakdown, a hard cut on the drop) and the tempo-weighted picks; the scenes just take turns.
- **Channel skip**, like an old TV's: `X` skips the channel on air and moves on (press `X` again within 5 seconds to undo). Skipped channels keep their numbers but never come up by themselves, from the rotation, `R`, CH up or down, or a breakdown. MENU › **SKIPPED** lists them; pick one to watch it, and `X` there restores it. Touch screens get MENU › **SKIP THIS CHANNEL**. At least 8 channels always stay; RESET leaves skips alone.
- **Tune by number**: type a channel's digits (`4`, `42`, `042`), like a remote. Three digits tune at once, fewer after a short pause.
- **Fixed**: a channel you came back to brought back its old transition, even a flashing one after Reduced motion was turned on. It now gets a fresh one (it still keeps its FX chain).
- The menu scrolls to follow the selected row when it is taller than the screen. All the new controls are locked during a live broadcast and remembered in the browser. The TV's version is now v13.

### Web TV: Every Mandala Scene Is a Fresh Recipe (`web/preset.js`, `web/mandala.js`, `web/autopilot.js`, `web/presets/*mandala*.lsd`)
- **Each mandala scene now picks a new shape every time it comes on**, drawn evenly from all 296 Mandala recipes (every recipe as likely as any other, so the many 3-lobe shapes turn up as often as they should), and **keeps it for the whole scene**. Before, five of them cycled through a few fixed shapes on a beat timer, `web-hard-mandala` changed shape several times a beat, and the stock mandala only ever reached about 37 shapes, none of them 3-lobed.
- Arms, line weight, depth and colour still move with the music and the beat, as before.
- `web-mandala-lace` and `web-mandala-heart` keep their own shapes.
- The TV's version is now v12.

### Web TV: New Keys, an INFO Button and Lit Buttons (`web/ui.js`, `web/autopilot.js`, `web/index.html`, `web/tv.css`)
- **New INFO button** (or `I`): keeps the channel, scene, background, FX, track and next show on screen, updating as they change, until you turn it off. A click on the picture still shows them for a few seconds. The TV remembers the setting.
- **MENU, SCHEDULE, INFO and CHAT light up while they're on**, like HOLD, and sit together on the right, beside the station badge. CHAT's light still blinks for new lines while the board is closed.
- **The station badge shows the channel on air**, in three digits so it keeps its width (`SPAZ RADIO • CH.007`, `CH.042`, `CH.128`), to make the channels you like easier to spot and come back to. The channel on the picture is three digits too (`CH 007`).
- **New keys.** `↑` `↓` now turn the volume up and down (they used to change the channel, as `→` `←` still do). `R` tunes a random channel. `?` lists every key on the screen; any key or a click closes the list.
- **With the menu open**, `?`, `I` and `G` close it and do their own thing, and `C` opens or closes the chat beside it.
- **The hover help says so**: the volume knob names its keys, the channel buttons mention `R`, INFO explains itself, and the picture's help is one line per command (click for info, double-click for fullscreen, `?` for the keys). The cabinet's help mentions `?` too.
- The TV's version is now v11.

### Web TV: Info Panel Rearranged (`web/ui.js`, `web/autopilot.js`, `web/index.html`, `web/tv.css`)
- **The info panel is laid out afresh.** Top left: what Spaz Radio is playing, with the next show under it. Bottom left, all the same size: **SCENE:** the scene on air, **BACKGROUND:** the scene playing behind it (new: the background was never named before), and **FX:** the scene's effects (`FX: NONE` when there are none). Control messages (HOLD, BARS, SYNC, NO SIGNAL…) now come up in the middle of the picture.
- The background changes on its own clock (twice the scene length). With MENU › ANNOUNCE SCENES on, its line comes up by itself when it changes.
- During a live broadcast the panel shows the broadcaster, as before, with no BACKGROUND or FX lines.

### Web TV: Missed Clicks No Longer Switch It Off (`web/ui.js`, `web/index.html`, `web/menu.js`)
- **Fixed: a click that just missed a button switched the TV off.** Once the TV is on, the cabinet ignores clicks; only the PWR switch turns it off. A click a little outside a button (on its label, or in the gap beside it) now presses the nearest button instead, so small misses still land. A near-miss on a dial does nothing. Clicking a TV that is off still turns it on.
- **The hover help says so too**: on the cabinet, "Click the power button (PWR) to turn the TV off"; on the picture, how to show the info (click or I) and go fullscreen (double-click or S). Off, both say a click turns the TV on.
- The TV's version is now v10.

### Two New Generators That Draw the Sound: Spectrogram and Scope (`library/sources/spectrogram/`, `library/sources/scope/`, `web/audiotex.js`, `web/dsp.js`, `web/isf.js`)
- **Spectrogram**: the music itself, scrolling: time along one axis, frequency along the other, so the kick, the bassline and every note are readable as they pass. Scroll, Rise, Ring or Tunnel layouts, a mirrored option with the bass in the middle, a log frequency axis like a piano's, and four palettes. A slow scroll still catches every hit.
- **Scope**: an oscilloscope in a feedback loop: the waveform or the spectrum drawn as a glowing line or ring while the picture behind it zooms, turns, warps and fades into tunnels and trails. A steady tone stands still instead of sliding.
- Both have their own knobs and audio responses (Scope's trails punch out on the kick; Spectrogram scrolls a little faster when loud and rushes on the drop) and roll random looks like the other generators.
- **The Spectrogram shows the whole spectrum, not just the bass** (on the web TV's CH 128 it drew only a narrow wedge at the top of its ring): each point now adds up all the sound in its slice of frequencies, a new **Tilt** knob lifts the highs the way studio analysers do, Log Scale spaces the bass properly, and the Floor and Gain defaults are retuned to match. The TV's version is now v9.
- **Both are on the web TV too**: it now reads the music's spectrum and waveform the same way the desktop does (`web/audiotex.js`), so shaders that draw the sound run there as well, and the autopilot can show Spectrogram and Scope. The Spaz Radio app needs a new release to pick them up; until then it keeps its current looks.
- The TV's version is now v8.

### Audio Visualizers From Other ISF Hosts Work (`rendering/AudioTexture.kt`, `rendering/isf/ISFAudioInputs.kt`, `rendering/isf/ISFVisualSource.kt`, `rendering/isf/ISFFilter.kt`, `rendering/Shader.kt`, `rendering/Renderer.kt`)
- **Fixed: ISF shaders with `audio` or `audioFFT` inputs drew black or garbage.** Their inputs were never connected to the audio. Each now gets the waveform or the spectrum under its own name, as other ISF hosts provide them, so the audio visualizers in the official ISF collection (FFT Spectrogram, Radial Spectrogram, FFT Color Lines, FFT Filled Waveform, Audio Waveform Shape) run as they are. Effects with an audio input get it too, and no longer show a useless knob for it.
- **Fixed: a shader whose knob range is written backwards (`MIN` above `MAX`) stopped working.** The range is now read the right way round.
- **Fixed: multi-pass shaders that keep a running value in a small buffer** (Radial Spectrogram's sweep) stood still: in-between passes were blended into their own buffers. Only the last pass blends now; every stock source looks exactly the same.
- **Fixed: a shader that uses a name such as `time` for its own buffer or knob** got a GL error or had the app's clock written over its knob.

### Web TV: Scenes No Longer Washed Out (`web/isf.js`, `web/graph.js`)
- **Fixed: many web TV scenes looked washed out, almost white.** Since the generators learned to treat black as transparent (2026-10-26), the web TV showed their dark areas as bright colour instead of letting them go dark. It now stores each source's picture the way the desktop does, so blacks are black again and colours are rich. About 17 presets were affected, among them Girih Ambient, Ambient Nebula, Build Drop Fluid and stock Domain Warp Fluid.
- The TV's version is now v7.

### Web TV: Spaz Radio Chat on a Blackboard (`web/chat.js`, `web/chatboard.js`, `web/mqtt.js`, `web/ui.js`, `web/index.html`, `web/tv.css`, `web/fonts/`)
- **The Spaz Radio chat now hangs beside the web TV on a blackboard**, written in chalk. It's the same room as the Spaz Radio Android app and spaz.org/radio: the recent conversation, who is here, and a line to write on. Write your name in chalk to join (it's remembered next visit); click your name to change it. Links open in a new tab.
- **The board is open on your first visit, and the big X in its corner closes it** (remembered). The new CHAT button, `C`, or MENU › CHAT brings it back, and the CHAT button's light comes on when new lines arrive while it is closed.
- Each name always gets the same chalk colour; yours is the only yellow one. Lines that arrive while you watch get the time they arrived; lines said while your connection was down are filled in when it comes back.
- On a narrow or portrait screen the board hangs under the TV. Fullscreen is still the picture only. The Spaz Radio app's built-in picture (which has its own chat) and kiosk mode never show or connect the chat.
- The TV's version is now v6.

### Web TV: SCHEDULE Button (`web/schedule.js`, `web/ui.js`, `web/index.html`, `web/tv.css`)
- **New SCHEDULE button on the web TV** (also `G`, or MENU › SCHEDULE): Spaz Radio's upcoming shows over the picture, grouped by day, in the viewer's own time zone, with the show on air marked ON AIR. Any key or a click closes it. It uses the same schedule feed as the Spaz Radio app.
- **The on-screen display names the next show** (`NEXT: <show> · <time>`) under the track line.
- **Fixed: reloading the web TV after a publish could keep the old code** (a new button that did nothing until a new tab was opened). The TV now checks every file with the server on load; installed copies pick this up on their next visit.
- The TV's version is now v5.

### Copy, Move and Swap With FX Keep the FX Row in Step (`presets/DeckOps.kt`, `presets/FxOps.kt`)
- **Fixed: after Copy, Move or Swap with FX, the receiving deck's FX row, Chain view and Twister kept showing the old chain's knobs**, some of them dead or driving the wrong effect. The chain now changes the same way as any other chain load: the knobs follow the new effects, the Super Knob links are worked out again, and the swap dip plays.
- **Fixed: a copied or swapped chain lost its file**, so Save turned into Save As and the chain looked unsaved. It keeps its file and its saved state.
- **A Move leaves an empty "Untitled" chain on the deck it came from**, so saving that deck's chain later can't overwrite the file the chain came from.

### Macros Tab: Saved Banks Can't Be Applied to the Transitions Knobs (`ui/browser/MapsBrowserPanel.kt`, `macro/MacroBankSerializer.kt`)
- **Fixed: Apply to: Transition wiped the Transitions row.** K1 lost the crossfader and K2-K4 their transition parameters until the next transition change. The Transitions knobs always follow the loaded transition, so Transition is no longer offered: Apply to and Save from list Deck A, B, BG, PV and Master.

### Queue Clear, Drops and Playlist Enqueues Can Be Undone (`ui/browser/QueueOps.kt`, the five queue panels, `ui/browser/QueueDrop.kt`, `ui/browser/BrowserPane.kt`, `ui/browser/QueueKnobs.kt`)
- **Fixed: Clear in any of the five queues, dropping items onto a queue, a playlist's Play Now / Insert / Append, and inserting from the controller could not be undone.** Each is now one Ctrl+Z step that puts the queue's items, playing position and shuffle history back.
- The A/B Queue's Clear tooltip says "A/B Queue" instead of "play queue".

### Rename and Edit Preset Tags Keep the Rest of the File (`ui/browser/BrowserPopupHandler.kt`)
- **Fixed: renaming a preset or editing its tags rewrote the whole file**, dropping anything this version doesn't know about, and wrote it in place, so a crash mid-write could damage it. Only the name and tags change now, and the file is replaced in one step.

### A Metaknob Always Wins Over a Leftover Macro Target (`macro/KnobDrive.kt`)
- **Fixed: editing the value of an effect parameter that a Metaknob drives could move a macro knob that also targeted it** (and has no effect there). The Metaknob owns the value, as it already did everywhere else, so the edit now moves the Metaknob.

### Fractal Flame: No Hitches From the Garden or Imports; Variation Picker Respects Macros (`rendering/FlameGenome.kt`, `rendering/FlameUnits.kt`, `presets/Garden.kt`, `presets/GardenThumbnails.kt`, `presets/FlameImportOps.kt`, `ui/StructuredEditorPanel.kt`, `default_sources/fractal_flame/meta.json`)
- **Fixed: stutters with the Pool or Breed strategy.** Each new morph target read the Garden folder from disk in the middle of the frame; the Garden is now read in the background, and files you add or remove outside the app are picked up on the next draw.
- **Fixed: a short freeze on Keep and on Import Flame.** The thumbnail is saved, and `.flame` files are read and converted, in the background; Import Flame shows its "Imported N flame(s)" (or error) message when it is actually done, not before.
- **Less work per frame for every flame deck** (no text matching or throwaway objects while sending the genome to the GPU; the picture is bit-for-bit the same).
- **Fixed: the variation picker in the flame editor could be changed while a macro or Metaknob drives it**, and the change was undone the next frame. It is now locked like the other pickers.
- The editor's inactive tabs follow the theme (they were fixed grey with white text), and the Skip button's tooltip no longer calls it "Veto".
- The flame source's `meta.json` no longer lists parameters with ranges the source ignores (such as Exposure 0.01..100); the flame builds all of its parameters itself.

### Controllers: Clean Exit and No Freeze on Unplug (`Main.kt`, `control/ControllerManager.kt`, `control/MidiSink.kt`, `midi/MidiOutputPorts.kt`)
- **Fixed: quitting with Ctrl+C could leave a native-mode Twister lit or half in native mode**, or log an error. The app now hands the controller back to its own firmware explicitly on quit, before the MIDI ports close, and waits up to a second for that to reach the device; the emergency hook for Ctrl+C/kill only runs if that didn't happen.
- **Fixed: unplugging a Twister (or any controller with LED feedback) froze the picture for about a third of a second.** The MIDI port now closes in the background.

### Tooltips and Wording (`ui/TooltipHelper.kt`, `ui/TangoPalette.kt`, `control/GlobalCommands.kt`, `ui/MidiPreferencesPanel.kt`, `ui/ModulatorHeaderRow.kt`, `ui/PerformanceDeckControls.kt`, `ui/PerformanceTransitionsControls.kt`, `ui/ParametersTabs.kt`, `ui/PreferencesPanel.kt`, `ui/AudioEnginePanel.kt`, `ui/TempoSyncPanel.kt`, `ui/BroadcastPreferencesPanel.kt`, `ui/browser/BrowserDock.kt`, and others)
- **New tooltips** on System Volume, Show / Reset order, the Library tabs, Master BPM and its presets, every control of a MIDI mapping (Takeover, Slew and the rest) and the Broadcast buttons. Knob, slider and button tooltips share one layout (what it is, then the gestures, then OSC/MIDI), and are only built while you hover.
- **Renamed, in case you look for the old name:**
  - Right-click menus: "Learn MIDI", "Learn MIDI Mapping (...)" and "Learn MIDI (...)" are now **MIDI Learn (...)**; "Learn OSC (...)" is **OSC Learn (...)**.
  - Preferences > MIDI: the mapping table's **Target** column is now **Control** ("target" means a macro knob's target).
  - Global actions: "Queue Advance A/B Next" / "Queue Step Back A/B Prev" are **A/B Queue Next / Prev**; "BG Shader Advance Next" / "BG Shader Step Back Prev" are **BG Queue Next / Prev**.
  - Deck A/B queue buttons: "PlayQueue Prev / Next" (also the OSC name) are **A/B Queue Prev / Next**.
  - With no transition loaded the Transitions row shows **Linear Crossfade**, not "Default Blend".
  - A modulator's power button says **Bypass this modulator** / **Turn this modulator on** (was "Mute ... (Bypass)").
  - Leftover "Alpha" (now Level), "Library of Presets" (now Library), "properties" (now Modulation), "play queue" (now A/B Queue) and "background shader queue" (now BG Queue) are gone.
  - Prose says "dry/wet", matching the **Dry/Wet** slider labels.
- **Fixed: the transition checkbox's tooltip said "Bypass Transition Shader" on a box that turns the shader on.**
- Chain view is described the same way on the chain's More menu and the Chain button, and menus use one style of ellipsis.
- More colours come from the theme palette (menu bar, About, Clock row triggers, flame editor), so they follow the light theme.

### Audio Tab: Two Slots, Each With Its Own Power Button (`ui/PropertiesPanel.kt`, `ui/ModulatorHeaderRow.kt`)
- **The Audio tab always shows both slots open**, Audio 1 above Audio 2, each with its own power button and reset. The "Enable Audio Slot 2" button and the collapsing slot headers are gone.
- **Fixed: with Audio 1 off, "Enable Audio Slot 2" switched Audio 1 on instead.** Turning on Audio 2 now leaves Audio 1 as it was.
- **Fixed: turning on Audio 2 collapsed both slots.**
- **Fixed: with both slots on the same band, editing Audio 2 could change Audio 1.**

### Audio Modulators Can Invert (`parameters/CvModulator.kt`, `cv/Evaluators.kt`, `ui/AudioModulatorSection.kt`, `web/evaluator.js`)
- **New: an Invert toggle on every Audio modulator**, just above Modulation Range. Inverted, silence drives the parameter to Max and loud hits pull it toward Min, so on MUL it ducks on every hit like sidechain pumping. The response profile still applies, so Punchy dips on each kick and eases back.
- It works on Section signals too: inverted Energy rises in a breakdown, inverted Drop dips on the drop and recovers over 4 bars.
- With no audio at all, an inverted modulator sits at Max. Presets saved before this load uninverted, and the web TV plays inverted modulators the same way.

### Preferences and Session Autosave Every Minute (`Main.kt`)
- **The app now saves your preferences and the current session once a minute** while it runs, not only on a clean quit. If it is killed (Ctrl+C in the terminal, a crash, a power cut), you lose at most the last minute of changes. Autosave is off while a walkthrough tour is recording.

### Web TV Content Updates for the Spaz Radio App (`scripts/publish_web_tv.sh`, `scripts/make_content_manifest.py`, `scripts/content_signing_pub.pem`)
- **Publishing the web TV now also publishes a signed content manifest** (`spaz.org/tv/update/`), so the Spaz Radio app can pick up new presets, playlists, FX chains and transitions without an app release. Only data files are listed (never JS/HTML/CSS) and the app checks the signature before using them. Details in `docs/developer/web_subsystem.md`.

### Effects Answer Drops Too, Sparingly (`resources/stock_defaults/filters/*.json`, `defaults/fx_chains/*.lsdfxchain`, `web/content/fxchains/*`)
- **New: six stock effects hit on the drop**: Bloom and Anamorphic Streak flare, Radial Blur throws out light shafts, Kaleidoscope punches in, Pinch/Bulge punches, and Vortex Swirl twists hard, each fading over 4 bars. Only a few run because the source underneath already makes its own move.
- **In a breakdown**, Bloom's glow spreads wider and softer and Fluid Smear melts further.
- **Every other effect except Invert and Luma Key has a drop hit ready but bypassed** (for example "drop split" on RGB Split, "drop tape wreck" on VHS Glitch, "drop strobe" on Video Strobe). Switch it on in the effect's modulator list.
- The hit multiplies the effect's main amount, so an effect turned down to zero stays off on the drop too. The stock FX chains (and the web TV's copies) carry the new responses. Transitions are unchanged: they only show during a fade, which rarely meets a drop.

### Every Stock Source Answers Breakdowns and Drops (`resources/stock_defaults/sources/*.json`, `web/presets/stock-*.lsd`)
- **New: every stock source now uses the song-section signals out of the box.** Each one changes its look in a breakdown (Section **Energy**) and makes one big move on the drop (Section **Drop**, fading over 4 bars). In normal playing both rest, so nothing changes until the song does.
- **In a breakdown**, most fractals and tilings lose their colour and get it back as the music builds (Apollonian, KIFS, Mandelbulb, Escape Time, Gyroid and others). The rest change something of their own: Isometric Voxels flattens, Thin Film calms to a few colour bands, Nebula thins to filaments, Tunnel Scenes fogs in, Aurora's sky goes black, Hyper Slice and Icosa H3 turn glassy, Mandelbox's camera pulls back, Chladni settles into a simpler mode, Video Feedback's trails linger, Voronoi's cells grow.
- **On the drop**, the fly-throughs surge forward (Apollonian, Gyroid, Pseudo-Kleinian, Tunnel Scenes; KIFS, still until then, flies for 4 bars), Mandelbox, Kali Set, Chladni and Fractal Flame punch in, Celestial Engine fires one big shockwave, Escape Time lurches into a new shape, Glitch Blocks crushes its colours, and Aurora, Metaballs and Nebula flash.
- **Cyclic CA, Lenia and Reaction-Diffusion restart on the drop.** Lenia used to reseed on every hard kick; that is now a bypassed alternative next to the drop.
- **Fluid Ink responds for the first time**: the ink clears in a breakdown and gets a hard stir on the drop.
- The section modulators run on top of the existing beat and level responses rather than replacing them. To turn one off, bypass it in the parameter's modulator list (they are named, for example "breakdown drains colour" or "drop surge"), and Save as Default to keep the change. The web TV plays the same responses.

### Web TV: No Flash of the TV's Controls in Kiosk or Embedded Mode (`web/index.html`)
- **Fixed: inside the Spaz Radio app (and with `?kiosk`), the TV's buttons and labels (PWR, VOL, CH, FX ...) flashed up for a moment before the picture.** The page now hides them before it first draws. The web TV is now **v3**.

### Web TV: "Looks" Are Now "Scenes" (`web/ui.js`, `web/index.html`, `web/autopilot.js`)
- **The web TV calls what's on air a scene**: the picture plus the effects on it. The menu rows are now **ANNOUNCE SCENES** and **BIG GPU SCENES**, TIME reads "BARS PER SCENE", and the button tooltips, help lines and the web player guide say "scene" too. Your saved settings carry over. The web TV is now **v2**.

### Web TV: Version in the Menu, Esc in Full Screen (`web/ui.js`, `web/menu.js`, `web/tv.css`, `scripts/publish_web_tv.sh`)
- **The MENU title shows the TV's version** (starting at v1), so you can tell at a glance whether your browser has picked up the latest update. `scripts/publish_web_tv.sh` warns when spaz.org already has the version you are about to publish.
- **Fixed: closing the menu with Esc after choosing FULLSCREEN also left full screen.** Choosing FULLSCREEN now closes the menu. In Chrome and Edge, Esc in full screen now closes the menu if it is open and otherwise leaves full screen, and holding Esc always leaves full screen. Other browsers always leave full screen on Esc; the page can't change that.

### Web TV: Menu Clicks No Longer Turn the TV Off (`web/menu.js`, `web/ui.js`)
- **Fixed: clicking a menu row's name could switch the TV off.** The click redrew the menu, and by the time it reached the cabinet it no longer looked like it came from the menu, so it counted as a click on the cabinet. Menu clicks now stay in the menu, and a click on the cabinet while the menu is open just closes the menu.

### The Slot You're Browsing Breathes (`ui/TangoPalette.kt`, `ui/DockOutline.kt`, `ui/BayHeader.kt`)
- **The outline around the slot the Library is applying to now breathes slowly** (a source badge, chain name, FX slot or transition name), and it is a little thicker, so it's easier to spot on a busy screen. It never fades out completely.
- **The name on the Library's tab line and the Edit view's header sits in a pill of the row's colour that breathes in step with that outline**, so you can see at a glance which title goes with which slot. The label itself stays in the normal text colour so it stays readable.
- The breath is much slower than the amber OSC-learn pulse, so the two can't be confused.

### Song Sections as Modulation Sources (`audio/SectionWatch.kt`, `cv/SectionDrop.kt`, `cv/CVRegistry.kt`, `cv/Evaluators.kt`, `audio/AudioEngine.kt`, `ui/AudioModulatorSection.kt`, `ui/AudioEnginePanel.kt`, `web/energy.js`, `web/dsp.js`, `web/renderer.js`)
- **New: breakdowns and drops can drive parameters.** The Audio tab's detection mode has a third choice, **Section**, next to Continuous and Transient. Pick **Energy** or **Drop** under it.
- **Energy** compares how loud the music is now with the last 20 seconds or so. It sits in the middle of the range during normal playing, sinks in a breakdown (and stays down until the drop) and rises when the song gets louder.
- **Drop** jumps to full when a breakdown ends with the bass back, then falls away over 4 bars. The detector calls a drop about half a second after the bass comes back and dates the hit back to that beat, so it lands at most a beat late.
- Both need about 20 seconds of music first. Audio Response doesn't scale them, and there is no response profile to choose (they're already smooth). Preferences > Audio Hardware has a scope for each under the band scopes, and a **Sections** line under the auto gain readout shows what the detector hears: normal or BREAKDOWN, the level against usual, how long it has been under the 45% breakdown line (3 s confirms one) and the drop count. A breakdown that stays around half the usual level is too mild to count.
- **Drops are called sooner everywhere** (about half a second after the bass returns instead of 1-2.5 s), so auto gain's breakdown hold ends sooner and the web TV's autopilot cuts sooner on a drop.
- The web TV computes both the same way, so presets that use them behave alike there (SYNC delays the drop like everything else, and reduced motion softens it).

### Twister: Queue Knobs, Queueing at a Place, Auto-Preview (`ui/browser/QueueKnobs.kt`, `ui/browser/QueueOps.kt`, `ui/NavigationSurface.kt`, `ui/PerformSurface.kt`, `control/KnobCommands.kt`)
- **New: knobs 14 and 15 are queue knobs in the Library view** while the queues are under the browser. Knob 14 is the tab's main queue (A/B, A/B FX or Transitions), knob 15 its BG queue. Turn to move the highlight, hold down and turn to carry the item up or down, tap to use it now, Shift + tap to remove it. Their columns are outlined on screen, and the rings show where the highlight is.
- **New: Shift + tap on knob 16 queues the item at a place**: after the highlight of the queue knob you touched last. Put that highlight on the playing item and the new item plays next. With no queue knob touched, it goes to the end as before.
- **New: knobs 1-8 play a deck in the Library view**: the one you last sent to with knobs 9-13, Deck PV until then. A label on the Library's tab line names it.
- **New: auto-preview.** Shift + tap on knob 12 (the PV send) makes PV load whatever the cursor rests on; knob 12 blinks while it's on. It turns off when you leave the Library and pauses while PV has unsaved changes.
- **Queue edits can be undone.** Moving or removing queue items, by mouse, keyboard or Twister, is undone with Ctrl+Z (items, playing position and shuffle order). Removing shows a message saying what went.
- Fixed: dragging a BG queue item down placed it one row too far.

### Queues Under the Browser in the Library View (`ui/browser/QueueSplit.kt`, `ui/browser/QueueDrop.kt`, `ui/browser/BrowserDock.kt`, `ui/browser/QueuesPane.kt`, the five queue panels)
- **New: with the Library maximized, the Sources, FX and Transitions tabs show the five queues under the browser.** Audition a source, effect or chain, then drag it straight to the place in a queue it should go. Before, it went to the bottom of the queue and you reordered it on the Queues tab. Drag the line between the halves to share the height (double-click: half and half); the rows-icon button left of Restore hides or shows the queues. On by default; the Perform view's Library and the Queues tab are unchanged.
- **Queues only take their own kind.** While you drag, a queue that can't take what you hold dims and won't accept the drop; a drop mixing kinds keeps the right ones and a toast says how many were skipped. Fixed: the FX and Transition queues accepted any dropped file, so a source could end up in an FX queue.
- **A queue's border flashes when items arrive**, by drag or by `Q` / `Shift+Q`, so you see where they went.
- **Dragging near the top or bottom of a long queue scrolls it** (the browser's tree and list too), so you can drop past the rows on screen.
- A playlist dragged from the tree drops into a queue as its items, at the drop line.
- The controller's pane step moves its cursor from the browser on into the queues under it (empty queues are skipped); the arrow keys stay in the browser.
- Fixed: dropping into the A/B queue above the item that is playing moved the "playing" marker onto the wrong row.

### Missing Playlist Items Can Be Found Again; Playlist Folders (`ui/browser/BrowserPane.kt`, `ui/browser/BrowseModel.kt`, `ui/browser/LibraryRefs.kt`)
- **New: a playlist item whose file is missing is listed under the playlist** with a ⚠, instead of only being counted. **Find** offers files of the same name elsewhere in the library, **Locate...** lets you pick the file, **Remove** drops the item, and **Find all** fixes every item with exactly one match. A found file is fixed in every playlist and queue that used the old path.
- **New: folders for playlists.** Right-click **Playlists** in the tree for **New Folder...**, drag playlists onto a folder to move them, and rename, delete or nest playlist folders like the saved sections' folders. A moved playlist stays selected.

### Tags as Crates, Favorites for Saved FX (`ui/browser/LibraryTags.kt`, `ui/browser/TagPopups.kt`, `ui/browser/BrowseModel.kt`, `ui/browser/BrowseFavorites.kt`)
- **New: a Tags group in the Library tree.** Every tag used on the tab's saved items gets a row with a count; pick one to list everything tagged with it. An item can have any number of tags, so tags work like crates in a DJ app. The group starts folded.
- **Tag items from the Library**: right-click a saved row, or a multi-selection, for **Add Tag...** (type tags or click existing ones) and **Remove Tag**, or drag rows onto a tag. Right-click a tag for **Rename Tag...** or **Delete Tag...**. This now works for saved FX, chains and transitions too, not only presets. Tags are written into each file, so they travel with it.
- **Saved single FX and chains can be Favorites** (★ in the list, listed in the FX Favorites folder). The slot ◀ / ▶ shortlist still steps through starred stock filters only.
- Fixed: a deck playing a preset whose tags you just edited wrote the old tags back on its next save.

### Folders in the Library (`ui/browser/LibraryFolders.kt`, `ui/browser/FolderPopups.kt`, `ui/browser/BrowserPane.kt`, `ui/SavePresetModal.kt`)
- **New: manage folders from the Library.** The saved sections (Saved presets, Saved single FX, Saved chains, Saved transitions) now take folders made in the app: the folder-plus button above the tree, or **New Folder...** on a section or folder's right-click menu. The same menu has **Rename Folder...**, **Delete Folder...** and **Reveal in File Manager**. Empty folders show in the tree.
- **Move items between folders**: drag rows (or a multi-selection) onto a folder, or use **Move to** in a row's menu. Drag a folder onto another to move it. If the destination already has an item with that name, you choose **Keep both** (the moved one gets `_2`) or **Skip**. Playlists, queues, Favorites, Recent and loaded decks and chains all follow the move.
- **Save As picks the folder.** The save dialog for presets, FX, chains and transitions has a **Folder** dropdown. It starts in the folder of what you loaded, so a variation lands next to the original, else in the folder selected in the Library, else at the top level. Saving used to always go to the top level.
- **Deleting goes to the system trash** where there is one (macOS, Windows, and Linux through `gio`), for single items and whole folders. The delete confirmation now names the playlists and queues the items are in, and deleting a folder says how many items it holds.

### Renaming or Deleting a Saved Item Keeps the Library Consistent (`ui/browser/LibraryRefs.kt`, `ui/browser/BrowserPopupHandler.kt`, `presets/PresetManager.kt`, `ui/PlaylistManager.kt`)
- **Fixed: renaming a saved FX single, FX chain or transition broke every playlist entry that pointed at it.** Only deck presets had their playlists updated. Now all saved kinds do.
- **A rename now also follows the item into the live queues** (A/B, BG, both FX queues, Transitions), **Favorites and Recent**, the deck or FX chain it is loaded on (so Save still writes back to the renamed file instead of recreating the old name) and, for presets, its thumbnail.
- **Deleting a saved item now also drops it from Favorites and Recent**, and a deck or chain loaded from it becomes unsaved (Save asks for a name) instead of silently writing the deleted file back.
- This is the groundwork for managing folders inside the Library, which is next.

### Multi-Select in the FX and Transitions Lists (`ui/browser/FXBrowserPanel.kt`, `ui/browser/TransitionBrowserPanel.kt`, `ui/browser/BrowserPane.kt`, `ui/LibraryNavigation.kt`, FX and transition queue panels)
- **The FX and Transitions lists now multi-select like the Sources list.** Ctrl/Cmd+click toggles a row, Shift+click selects a range, Ctrl+Shift+click adds a range. Right-click inside the selection for **Add N to A/B (FX) Queue**, **Add N to BG FX Queue**, **Add N to '<playlist>'** and **Delete N...**; `Q`/`Shift+Q` enqueue the whole selection, `Delete` deletes it (or removes it from the open playlist), and dragging carries every selected row into a playlist or queue. Stock FX filters are skipped by queue, playlist and delete (they load one at a time); stock transitions queue and go into playlists, only saved ones delete.
- **Ctrl+A (Cmd+A) selects every row the list is showing**, in all three lists, while the list has the keyboard.
- **The FX and transition queues take a multi-row drop**, in order, like the source queues already did.
- A list opened to pick for a deck, slot or transition still selects one row at a time, since a click there applies the row.

### Chain View: All Three FX Slots at Once (`macro/FxMacroSync.kt`, `rendering/FxChain.kt`, `ui/PerfRows.kt`, `ui/FxChainHeader.kt`, `ui/PerformanceMatrixPanel.kt`, `ui/ParametersState.kt`, `ui/ChainLoad.kt`, `ui/BayHeader.kt`)
- **New: Chain view.** One row per FX slot with the deck's source row under them, over the Browse list, so all three effects are playable at once. Open it from **Chain View** in any FX chain's ⋮ menu or with the **Chain** button on the pair view's Browse header (Master has one too, with Transitions at the bottom). **Load** next to it swaps the source row for a load row: the effect highlighted in the list and three targets, → FX1, → FX2, → FX3, that put it into that slot; the slot rows stay where they are, so you can load, play and compare without leaving. Esc leaves in one press. **On a Twister:** shift + tap any of a deck's SRC knobs to open (or leave) its Chain view; all 16 knobs play the four rows. Right-bottom turns Load on: knob 16 is the list cursor, as in every browse mode, and knobs 13-15 load the highlighted effect into slots 1-3, glowing in their slot's colour, while knobs 1-12 keep playing the slots. The bank buttons step decks without leaving. Chain view has no send knobs.
- **Every FX slot can now have a Perform row of its own.** A page can place `deck.A.fx1`, `deck.A.fx2`, `deck.A.fx3` (likewise `B`, `BG`, `PV`, and `master.fx1`..`fx3`). Knob 1 is the slot's Metaknob (tap to bypass), knobs 2-4 are its parameters, and the row's title badge says **FX1**, **FX2** or **FX3**. Beside the knobs: the effect's name (click to browse that slot), the chain's ⋮ menu, the slot's Dry/Wet and, for effects with more than three parameters, the page arrows. Drop an effect on the badge to load it into that slot. The deck's die and FX ON sit on the FX1 row only. On a Twister the three slot rows light in three slightly different shades of the FX colour. They make up Chain view, and you can also pick them for your own pages in **Preferences > MIDI Controls > Perform Pages**.
- **A slot row always shows its own slot**, whatever the chain's FX row is doing (group or focus mode), so three slot rows show the whole chain at once. Its knobs are also MIDI/OSC targets that always mean the same parameter (`/macro/deckA_fx_s2/knob/3` is slot 2's third parameter on its page), unlike the FX row's knobs, which change with focus.
- **Each slot remembers its own parameter page.** Focusing a slot now opens on the page that slot was last on (it used to start on page 1), so the FX row in focus mode and the slot's own row always agree. The page goes back to 1 when the slot gets a new effect and moves with the effect when you swap slots.

### Web TV: The Desktop's Stock Looks (`scripts/gen_stock_web_presets.py`, `web/presets/stock-*.lsd`, `web/playlists/default.lsdplay`)
- **The web TV now plays the desktop's built-in source looks.** 32 new presets (`stock-<source>`) are generated from the same shipped defaults the desktop uses, so each source moves with the music the way it does in the app and starts from a fresh random roll inside its ranges every time it comes on air: two airings of the same source differ. They join the foreground playlist next to the hand-made `web-*` looks, which stay. Fluid Ink (its default carries no audio response) and Fractal Flame (not a web source) are left out. The 16 stock FX chains and 8 transitions on the web TV already carry the new responses and ranges.
- **Run `scripts/gen_stock_web_presets.py` after changing a stock source default**, then the content and reactivity tests and `render_check`. Sources that run bright (Domain Warp Fluid, Hyper Slice, Hyperbolic Tiling, Mandelbox, Metaballs, Reaction Diffusion, plus the earlier full-frame ones) are tagged so the autopilot keeps feedback and bloom chains off them.

### Fractal Flame Picked From Browse Showed Nothing (`rendering/FlameEngine.kt`)
- **Fixed: picking Fractal Flame as a source (not a Garden preset) gave a black deck.** With Smooth at 0, the starting flame's setting, the density buffer kept a mipmapped filter without a mip chain, which makes the texture sample as black. Garden presets all have Smooth above 0, so they looked fine. The filter now follows Smooth.

### Left/Right Balance: Polar Tunnel, Kaleidoscope, Feedback, Chladni Cymatics (`default_filters/polar_tunnel.fs`, `kaleidoscope.fs`, `feedback.fs`, `sources/chladni_cymatics`)
- **Polar Tunnel no longer leaves the left side of the screen dark.** The tunnel wraps the picture around its circle, and the picture's left and right edges (often the darkest part) met on the left. They now meet at the bottom, with the middle of the picture running along the top, so the tunnel is balanced left to right.
- **Kaleidoscope and Feedback's Kaleido with an odd number of segments (3, 5, 7…) are now mirrored left to right.** Odd counts mirror across only one screen axis, and it used to be the horizontal one, so the pattern pointed sideways. It is now the vertical one. Even counts (including the default 6) look exactly as before.
- **Chladni Cymatics no longer has a seam on the left with a round plate.** With Plate Shape toward Circular, a Frequency M between whole numbers (which the vibration makes almost always) left a hard line on the left of the plate. It now sits at the bottom, and the circular pattern mirrors left to right at every M.

### Sources Randomize Out of the Box (`resources/stock_defaults/sources/`, `rendering/MorphState.kt`, `parameters/ModulatableParameter.kt`, `macro/MacroEngine.kt`, `ui/ParametersUndo.kt`)
- **The deck die (and the deck's Rand control) now does something on every stock source.** Each of the 32 shader sources ships with a random range on the parameters that change its look: fractal and pattern types, colour modes and palettes, twists, folds, cell and wave sizes, glow, hue and saturation. A roll picks new values inside those ranges, and Rand fades between rolls as before. Brightness, Quality, Zoom (mostly), reseed triggers and other "is the picture still watchable" controls are left alone. Each range leaves room for the parameter's built-in audio response, so a roll never pins a response against its limit. Mandala and Fractal Flame keep the randomization they already had.
- **The four macro knobs take part.** A roll on a parameter a knob drives now moves the knob to the new value, so the knob and the picture stay in step and the knob no longer snaps the value back on the next frame. The Initial Range slider and its dice are now available on knob-driven parameters too (still not on parameters an FX Metaknob drives).
- **Stepped parameters (types, modes, palettes, side counts) jump halfway through a Rand fade** instead of flickering through every step in between, and each step is now equally likely (the first and last used to come up half as often).
- **Ctrl+Z after a die roll now puts the values back**, along with the knob positions. It used to restore only the modulators, so a rolled look stayed. Fractal Flame decks keep the old behaviour (its values only make sense with the flame they came from).
- Stock presets and presets you saved keep their own values and are not randomized; pick the source itself to get the ranges. A default you saved for a source replaces them (Remove Saved Default brings them back).
- **Second pass after a first look in the app:** Cyclic CA no longer goes flat after a roll (a new threshold restarts the pattern from noise, a new state count keeps the spirals and changes their number of bands; Neighbourhood is no longer rolled, since von Neumann stays frozen noise for minutes). Gyroid flies slower and zoomed out, and also rolls Zoom and Wireframe. Mandala rolls its recipe (the 32-beat recipe drift now wanders around the rolled pick instead of pinning it at the end of the list), its lobe range stops at 8 so the slow lobe drift stays in range, and Hue Offset is no longer rolled (its LFO already sweeps the whole hue circle). Mandelbox and Mandelbulb start brighter with more glow. Reaction Diffusion's Kill Trim only rolls upward, away from the flooded solid-colour regime.

### Effects and Transitions Randomize Too (`resources/stock_defaults/filters/`, `resources/stock_defaults/transitions/`, `rendering/Deck.kt`, `rendering/FxChain.kt`, `rendering/Mixer.kt`, `ui/PerformanceTransitionsControls.kt`, `defaults/transitions/`)
- **The deck die and the deck's Rand control now roll the deck's effects as well as its source.** 25 of the 27 stock effects ship random ranges on the inputs that change their look: angles, segment and arm counts, centres, palettes and modes, streak and facet sizes, colour casts. A roll on a deck with effects in its chain gives a new source look and a new effect look together; the whole-rig die and Rand All do the same for every deck and for the Master FX chain.
- **The effect's main knob (its Metaknob) is never rolled.** It means "how much" (Bloom intensity, Feedback decay, Strobe rate) and stays yours; an effect turned down to zero stays off after a roll. Invert and Luma Key have nothing else worth rolling and ship no ranges. Brightness-style inputs, feedback gain and Strobe's Freeze Hold are left alone too, as are the drifts in Feedback and Fluid Smear beyond small amounts (they compound every frame).
- **The transition die now rolls only the transition's ranged inputs, inside their ranges,** and moves the TRANS knobs that drive them. It used to set every input anywhere in its full range, which could push Luminous Flash's Spread or Film Burn's Burn Spread high enough to make the picture pop the moment a fade started. All eight stock transitions ship ranges (Linear Crossfade rolls its curve); those two stay at or below 0.42. **Rand All rolls the transition too**, as a jump rather than a fade (a transition only shows while it fades). Ctrl+Z undoes all of it.
- **The eight stock transition presets carry the same ranges**, so AutoVJ, playlists and the web TV get them. Copies in your library that you haven't edited update themselves at launch.
- **The 16 stock FX chains carry the ranges too**, so the starting chains roll out of the box (copies in your library that you haven't edited update themselves at launch). A chain you saved yourself keeps what it stored, and a default you saved yourself for an effect or transition replaces the ranges, as it does the built-in responses.

### Reactivity Recipes: Transitions (`resources/stock_defaults/transitions/`, `rendering/isf/ISFAutoBindEngine.kt`, `presets/TransitionOps.kt`, `ui/TransitionSave.kt`, `defaults/transitions/`)
- **Seven of the eight stock transitions now move with the music during a fade.** Luminous Flash punches its midpoint flash on the kick, Film Burn flares its ember edge on the kick, Cyber Datamosh tears on the hats and shears its colours on the kick, Kinetic Zoom punches deeper on the kick and streaks harder when it's loud, Liquid Displacement melts further with the bass, Noise Dissolve fringes its edge on the kick, and Vortex Swirl surges with the bass. Each has bypassed alternates to switch on by clicking its AUD or LFO cell, as on sources and effects. Linear Crossfade has nothing to move. Nothing moves at rest: with the crossfader fully on A or B the visible deck is shown as is.
- **Spread (Luminous Flash) and Burn Spread (Film Burn) are left alone**, and the Inferno Film Burn preset's Burn Spread went from 0.464 to 0.45: above about 0.45 the flash or the burn already shows at the very start of a fade, so the picture pops the moment a fade begins.
- **The eight stock transition presets carry the same responses**, so AutoVJ, the Festival Elite playlist and the web TV show them. Copies in your library that you haven't edited update themselves at launch.
- **Save as Default for <transition>** and **Remove Saved Default** are in the transition's **⋮** menu (Transitions row and Mixer TRANS tab): picking that transition from then on starts from your values and modulators. The Save button and the `*` beside the transition name no longer count the built-in responses as a change.
- **Cyber Datamosh's Blockiness is now 0 to 100 like every other slider** (it was 8 to 64 blocks); the old range maps onto it, and the stock preset was converted. Transition presets you saved yourself with a Blockiness value need it re-set.
- Fixed in passing: a default saved or removed for an effect or transition now applies to the next copy you pick straight away, not only after a restart (new copies used to take the starting values and Metaknob targets the app read at launch).

### Transitions Rest Exactly on A or B (`rendering/Renderer.kt`)
- **With the crossfader fully on A or B, the transition shader no longer runs.** The visible deck is copied straight through, so the resting picture is exactly that deck whatever the transition or its settings do, and the GPU skips a full-screen pass (up to 48 texture reads per pixel for Kinetic Zoom). Fades look the same as before.

### Cyber Datamosh Resting on Deck B (`default_transitions/cyber_datamosh.fs`, `web/shaders/transitions/cyber_datamosh.fs`)
- **Fixed: Cyber Datamosh could garble deck B's colours with the crossfader fully on B.** At the very end of the fade the glitch envelope dipped a hair below zero (the shader's value of pi rounds slightly high), and raising a negative number to a fractional power is undefined on the GPU, so the red and blue channels sampled from a bad position. The envelope is now clamped at zero. The web TV copy has the same fix.

### FX "Save as Default" Keeps Modulators (`rendering/isf/ISFAutoBindEngine.kt`, `rendering/isf/ISFFilter.kt`, `ui/FXChainMacroStrip.kt`)
- **Fixed: saving an effect as its default dropped its modulators.** "Save as Default for <effect>" kept only the Metaknob targets, knob order and base values, so any LFO or audio modulator on the slot was lost on new copies. The default now stores full parameters, modulators included (MIDI mappings are left out, as for generator defaults, and each new copy gets its own modulator ids). Defaults saved before this keep loading as before.

### LFO Min/Max Moves Independently (`parameters/CvModulator.kt`, `parameters/ModulatableParameter.kt`, `cv/Evaluators.kt`, `web/evaluator.js`, `resources/stock_defaults/sources/`, `defaults/presets/`, `web/presets/`)
- **Fixed: changing an LFO's Max also moved its Min.** The Min/Max slider assumed every modulator swings evenly either side of its centre, but a beat LFO on a 0-to-1 parameter was secretly remapped to swing only upward from the centre, so the real minimum shifted whenever you moved Max. Every bipolar source (LFO, beat sine, beat phase, sample and hold) now swings evenly around its centre on any parameter, and the slider's Min and Max are exactly the lowest and highest the modulator reaches, relative to the base value. Audio, trigger and MIDI sources never go below zero, so their Min is the offset and Max is offset plus depth.
- **Behaviour change:** an LFO with depth *d* on a 0-to-1 parameter used to sweep from the base up to base + *d*; it now sweeps base ± *d*, clamped at the parameter's limits. The stock presets (the web TV presets and FX chains, Mandala 7 and 10) and all reactivity recipes were rewritten to keep their original sweep. Recipe LFOs on 0-to-1 parameters got a matching offset, so their sweep is unchanged; the 3d mandala and 3d spiral 2 factory presets were converted the same way. Presets you saved yourself keep their numbers and will swing wider; lower their Depth, or raise Min, to taste.
- The web evaluator and its golden vectors match.

### Harmonograph Removed From the Stock Set (`rendering/VisualSourceRegistry.kt`, `presets/GeneratorDefaults.kt`, `web/`)
- **Harmonograph is gone for now.** It drew one thin curve of at most 128 segments, which read as a single piece of string rather than the dense rosette a harmonograph should make. It is out of the stock sources, the web TV (its shader and three presets, so the playlists no longer include them) and the tour scripts (which now use Quasicrystal). A copy already in your library stays and still loads. A rebuilt version that builds up many windings is planned for v1.1.

### Browse Badges Skip Empty Decks (`ui/browser/LoadedMarks.kt`)
- **Fixed a stray deck badge on Mandala.** An empty deck quietly holds a Mandala placeholder, so Browse showed its letter (for example B) beside Mandala even though nothing was loaded there. Empty decks no longer get a badge; loading something puts it back, and ejecting removes it.

### Camera-Relative Lighting in Mandelbulb, Mandelbox and KIFS (`library/sources/{mandelbulb,mandelbox,kifs}`)
- **The lit side of these fractals now always faces you.** The light used to be fixed in the scene, so as the camera orbited (or you rotated) the view, the shaded side swung round and one side looked very dim. The light now turns with the camera, so the brightness stays steady all the way round. The KIFS fill light turns with it too. The web TV copies match.

### Knob Track and Master/Clock Colors (`ui/MacroKnobWidget.kt`, `ui/PerformanceUiContext.kt`)
- **The unlit part of a knob's arc is easier to see.** It was the deck color at 35% brightness, which nearly vanished into the dark knob face on Deck B (blue) and PV (plum). It is now brighter for every deck; the lit arc is unchanged.
- **Master and Clock now have real colors on screen:** Master is red and Clock is yellow, replacing the greys. The Twister's LEDs can only show plain RGB, so greys came out wrong; the controller now simply uses the same colors as the screen (Clock used to be plum on the hardware, the same as PV).

### Black Is Transparent in Sources (`rendering/Renderer.kt`, `library/sources/*`)
- **Generator sources now let the BG deck show through wherever they are black.** Video Feedback and 29 other generators (everything except Chladni Cymatics, Dynamic Spiral, Icosa H3, Mandala and Fractal Flame, which keep their own alpha) write an alpha that follows their brightest channel, the way Fractal Flame does. Bright areas cover what is behind them and dark areas reveal it; the picture over a black BG is unchanged.
- The renderer now stores source alpha as alpha instead of squaring it (colour x alpha, alpha kept as written), so sources with a partial alpha such as Chladni Cymatics blend a little more evenly.

### Reactivity Recipes: Sources (`presets/StockDefaults.kt`, `presets/GeneratorDefaults.kt`, `resources/stock_defaults/sources/`)
- **Thirty-three sources now react to the music out of the box:** Apollonian, Dynamic Spiral, Tunnel Scenes, Kali Set, Aurora Ribbons, Domain Warp Fluid, Voronoi Cells, Wave Ripples, Glitch Blocks, Metaballs, Halftone Matrix, Video Feedback, Mandelbulb, Mandelbox, KIFS, Pseudo-Kleinian, Hyperbolic Tiling, Icosa H3, Reaction Diffusion, Lenia, Cyclic CA, Nebula Volume, Celestial Engine, Chladni Cymatics, Escape Time, Girih Stars, Gyroid Hyperspace, Hyper Slice, Isometric Voxels, Quasicrystal, Thin Film, Mandala and Fractal Flame. Fractal Flame's recipe moves only the performance handles, camera push and tone (Breathe and Warp, a slow Spin sway, colour Drift, kick push on Magnify, kick flashes on Exposure), never the xform parameters the morph evolves. Mandala's four arm lengths each move differently (L1 jiggles with the amplitude, L2 is an 8-beat sine, L3 jumps to a new length every 16 beats, L4 rides a 6-beat ramp), the colours cycle once a beat, a new shape recipe arrives every 32 beats and a new lobe count every 256. On the simulations the always-on responses touch only the look and the speed; anything that could change what the pattern does (growth rules, thresholds) is gentle and bypassed, and Reaction Diffusion and Cyclic CA have a bypassed **Reseed** response that restarts the pattern on a hard kick (on by default in Lenia). Each has a hand-written set of audio and beat responses on its key parameters (for example the gasket breathing on the kick, aurora curtains rising with loudness, glitches landing on kick and hat hits). Where a parameter has more than one idea, the extra ones are wired but **bypassed**, so you only click an AUD or LFO cell to switch them on.
- They are ordinary modulators: edit, bypass or delete them like any other. A default you saved yourself still wins over the shipped recipe. Recipes are part of each source's shipped default (see Stock Defaults Are Files below); a test checks every file against its shader's parameters.

### Reactivity Recipes: Effects (`resources/stock_defaults/filters/`, `rendering/isf/ISFAutoBindEngine.kt`)
- **All 27 stock effects now come with audio responses.** Each gets one running response and a few bypassed alternates, as the sources do: for example the bloom pumping on the bass, the RGB split snapping open on the kick, the feedback trails pushing outward on the kick, the gradient palette cycling when the music is loud, the radial blur bursting and the VHS tracking jumping on the kick. Invert, Luma Key and Video Strobe ship their responses bypassed only: a kick-driven invert, a moving key edge or a faster strobe is too much to switch on for you.
- **An effect's main knob still means "how much".** When the response sits on the parameter the Metaknob drives, it multiplies (MUL) instead of adding, so it scales with the knob: an effect turned down to zero stays off, and turning it up makes the hits bigger too. Other responses sit on parameters that only show once the effect is on. Feedback and Fluid Smear, which build on their own past frames, get the gentlest responses. Pixelate is the one exception: its size starts at 1 (off), so a kick there makes 2-pixel blocks.
- **The 16 stock FX chains carry these responses** (and the random ranges, see below), so the starting chains on every deck and on Master react to the music. Each chain keeps its own settings; inputs a chain does not store take the effect's default. Copies of the stock chains in your library that you haven't edited update themselves at launch. A default you saved yourself with Save as Default replaces the shipped response; Remove Saved Default brings it back. The Vortex Swirl transition shares an id with the Vortex Swirl effect but never picks up the effect's default.

### Stock Defaults Are Files (`presets/StockDefaults.kt`, `presets/GeneratorDefaults.kt`, `rendering/isf/ISFAutoBindEngine.kt`, `resources/stock_defaults/`)
- **Each stock source and effect now ships one default file** (`stock_defaults/sources/<id>.json`, `stock_defaults/filters/<id>.json`) in the same shape as the default you save yourself, listing only what differs from the shader: knob targets, Metaknob targets, and the built-in audio responses. It replaces the separate recipe files and the knob tables that lived in code. Nothing changes on screen; a default you save still replaces the stock one, and Reset/Remove Saved Default goes back to it.
- Third-party shaders are unchanged: their knobs are worked out each time they load, and nothing is written until you choose Save as Default.

### Audio Response (`audio/AudioEngine.kt`, `audio/AudioAgc.kt`, `ui/AudioEnginePanel.kt`, `ui/AppPreferencesStore.kt`)
- **One Audio Response slider** in Preferences > Audio Hardware (0% to 200%, default 100%, saved) sets how strongly everything that follows the music moves, and it is the only reactivity setting. It scales the Amp, Bass, Mid, High and Flux signals after auto gain, so every audio modulator follows it the same way, whether it came with a source or you added it. 0% means nothing follows the music; above 100% quiet passages move more and loud ones reach the top sooner. Beat detection, LFOs and the beat clock are not affected. Under it, a readout shows how much auto gain is lifting each band.
- **Input Gain is now Input Trim**, and it sits with the input settings: it is for setting up the input, not for how much the picture moves (auto gain levels the audio signals, so turning it down does not calm the picture). When the input is too quiet for beat detection (the Sync State says SILENT while the meter shows sound), the panel says so and suggests raising Input Trim or the system input volume.

### Audio Auto Gain (`audio/AudioAgc.kt`, `audio/SectionWatch.kt`, `audio/AudioEngine.kt`, `ui/AppPreferencesStore.kt`, `web/dsp.js`, `web/energy.js`, `web/renderer.js`)
- **Audio-reactive parameters now respond the same at any input level.** Amp, bass, mid and high (and their flux signals) used to be divided by a fixed scale, so a quiet feed barely moved anything and a hot one pinned everything at full. Auto gain now compares each band with its own level over the last 20 seconds or so, the way MilkDrop does, so the music moves the picture the same whatever the level. Silence and room noise are not boosted (at most about 12x). It is always on and has no settings: the built-in responses are tuned for it.
- **Breakdowns stay calm and drops hit.** When the low end falls away, auto gain holds on to the level from before it, so a breakdown looks calm for as long as it lasts (it used to climb back to full motion within about 12 seconds), the bass doesn't turn leftover rumble into kicks, and the drop lands as hard as the music before it. A quieter or louder song is taken as the new normal (a quiet stretch after a minute, a louder one after a few seconds), and after a couple of seconds of silence the next feed levels in at once.
- Beat detection, downbeat detection and the silence gate still see the raw levels, so tempo tracking is unchanged.
- **The web TV levels the music the same way**, so a quiet radio show moves the picture as much as a loud one and looks move as they do in the desktop app. REACT now runs 25-200% and starts at 100% (it was 25-400%, starting at 200%, to make up for quiet shows), and a REACT you set before starts over at 100%. Its breakdowns and drops come from the same detector that now steadies the gain, which also takes a louder song as the new normal; the no-signal snow still goes by the real level. For apps embedding the TV, the `reactivity` option is now 0.25-2 with 1 as the default.

### macOS Log Cleanup and Syphon (`rendering/TextureStreamer.kt`, `rendering/Shader.kt`, `Main.kt`)
- **The Mac log is quiet again.** A missing Syphon framework is now reported once instead of every two seconds, and the shader "no vertex array object bound" validation warning and the window-icon error no longer appear on macOS. None of these changed behaviour.
- **Syphon now ships with the Mac downloads.** Both Mac zips include a universal (Apple Silicon and Intel) Syphon.framework, so Syphon video in and out can work there. It is built once by a manual CI workflow, not on every release.
- **Dynamic Spiral loses its dead Trail Decay knob.** It did nothing (the shader no longer draws trails); trails belong to the Feedback effect. Presets that mentioned it were cleaned up, and the web TV copy matches.
- **Fewer false warnings:** a Speed knob that feeds a phase (`LSD_PHASES`) no longer logs "Uniform not found" for every such source, and the Flame engine's startup line is no longer a warning.

### Downbeat Detection and Bar Length (`audio/DownbeatDetector.kt`, `audio/AudioEngine.kt`, `cv/CVRegistry.kt`, `ui/TempoSyncPanel.kt`, `ui/PerformanceClockControls.kt`, `ui/ClockKnob.kt`)
- **The app can now find the first beat of the bar.** Before, a "bar" was just every fourth beat counted from wherever the tracker started or you last tapped. Preferences > Tempo & Sync has a new **Bar & Downbeat** section: **Downbeat: Auto (from the music)** listens for where the kick and bass land hardest in the bar and moves the bar line there, so bar-length LFOs and sequences, the bar dots and the Twister clock knob's downbeat flash line up with the music. It needs the Audio Beat Tracker clock, a few bars of steady music, and works best on dance music with a clear kick; it is **off by default** (Manual). A confidence bar shows how sure it is, and the bar dots' tooltip repeats it. It only moves the bar line after a position clearly wins twice in a row, so a breakdown doesn't send it wandering.
- **Say where beat 1 is, and it stays said.** `SNAP` (and `RESYNC` in Preferences) now makes the beat nearest to now beat 1 of the bar: it moves the beat count to the closest bar line, by at most half a bar, not just to the nearest whole beat. The **first tap of a tap-tempo run** does the same ("tap on the one"); the following taps only set the tempo and keep the bar line. Either one protects your answer from the detector for 16 bars, and afterwards the detector needs strong evidence to overrule it.
- **Beats per bar:** a new setting (2 to 8, default 4) for waltzes and other metres. The bar dots, the clock knob flash and the detector follow it, and it sets the Ableton Link quantum too. With Link on, Link's quantum defines the bar and Auto downbeat pauses.
- Beat counts are now kept so a bar starts on every multiple of the bar length; LFOs and sequencers set to a bar (or more) jump once when the bar line moves, and nothing else changes. Settings are saved (`beatsPerBar`, `downbeatMode`).
- The web TV does not use this yet; it still counts bars from its own beat count.

### Web TV: Embed Mode for Spaz Radio (`web/embed.js`, `web/embedmode.js`, `web/feedring.js`, `web/feed-worklet.js`, `web/dsp.js`, `web/ui.js`, `web/autopilot.js`, `web/renderer.js`)
- **The web TV can now run inside another app.** `index.html?embed` shows only the picture: no TV body, controls, on-screen display, menu, ident or nameplate, no CRT warm-up, nothing that takes touches. It turns itself on, and it never plays the stream, uses the microphone, registers the service worker, polls the track name or follows a desktop live broadcast unless the host asks. This is what the Spaz Radio Android app will bundle in place of its oscilloscope.
- **The host feeds the audio.** The host app plays the radio itself and pushes the decoded sound in with `LSD.feed(pcm, sampleRate)` (mono 16-bit or float samples, an `ArrayBuffer`, or base64). It goes through the same analysis as the radio did (bass, mid, high, flux, onset worklet, beat clock, energy sections), so the picture moves exactly as on spaz.org. When the host stops feeding, the picture just goes quiet (no "no signal" snow).
- **Host controls:** `LSD.setOption` takes `quality` (auto / low / high), `reactivity`, `reducedMotion`, `live` and `sync` (milliseconds the picture is delayed to match the speaker); `LSD.pause()` / `LSD.resume()` stop and restart drawing and audio analysis when the picture is hidden. `LSD.next()`, `prev()` and `hold()` exist for later touch controls.
- **Smooth before sharp when embedded:** the picture renders at a 720p-class budget and steps down faster (to a quarter of that) when frames run slow; heavy looks stay off unless the host asks for quality High, since the GPU test can't be trusted on phones. `?embed&debug` adds an on-screen fps / resolution readout.
- New headless check `web/checks/embed_check.mjs` and unit test `web/tools/feedring.test.mjs`.

### Web TV: At Home (`web/ui.js`, `web/index.html`, `web/tv.css`, `web/autopilot.js`, `web/menu.js`, `web/sync.js`, `web/pairing.js`, `broadcast/BroadcastPreferences.kt`, `broadcast/WebPresetSerializer.kt`, `broadcast/BroadcastEngine.kt`, `ui/BroadcastPreferencesPanel.kt`)
- **Click the TV to turn it on.** The whole set is the power switch: any click on a TV that is off turns it on, and a click on the cabinet (not the picture or the other controls) turns it off.
- **Quieter by default:** the TV no longer names every new look on screen; MENU › Announce looks turns that back on. Looks you pick with CH or FX are still named, and I shows the info any time.
- **CH ▲ / ▼ work like a TV's channel buttons.** ▲ goes to the next channel number and ▼ to the one before it, so ▼ then ▲ always brings you back where you were (a channel you've already seen keeps its FX chain). Before, ▼ went back to whatever look had been on before, and ▲ to a random one.
- **Fullscreen and microphone from the keyboard or MENU.** `S` (or MENU › Fullscreen, or a double-click on the picture) toggles fullscreen. `A` (or MENU › Input) switches the picture from the radio to your microphone, so it follows the music in the room; the browser asks permission first, the mic is only analysed (never played back, so no feedback), and turning the TV off puts the radio back.
- **Clearer labels** under the TV's buttons and knobs, and turning a knob no longer switches the TV off when you let go over it.
- **The TV says who made it.** A Liquid LSD nameplate under the screen links to liquid-lsd.greenjon.com; the first power-on of a visit plays a short ident with the eye-and-drop logo; MENU › ABOUT describes the desktop app with a QR code to the site; pressing I (or clicking the picture) adds a Liquid LSD line; about every 30 minutes a one-line bumper invites viewers to make their own; the LIVE card says "from Liquid LSD". Shared links now show a preview picture and description.
- **The screen stays on while the TV is on.** Laptops and phones no longer dim and lock in the middle of a show (where the browser supports it).
- **Phone lock screen and media keys.** The lock screen (and your keyboard's media keys) show the show playing on Spaz Radio and the look on air; play/pause turns the TV on and off, next and previous change the look.
- **Install it like an app.** Your browser can install the web TV ("Install" / "Add to Home Screen"); it opens fullscreen with its own icon, and starts even without a network (showing no signal until the radio is reachable).
- **Kiosk mode for venue screens:** add `?kiosk` to the address and the TV body disappears, the picture fills the screen, it turns itself on, and the mouse pointer hides. Keyboard and swipe controls still work. If the browser won't start sound by itself, the screen says to click or press a key.
- **A TV service menu.** The new MENU button (or M) opens a green on-screen menu like an old set's picture menu: SYNC, Announce looks, REACT, TIME, Reduced motion and Big GPU looks, plus Reset and About; the selected row explains itself. Arrow keys, clicks or the mouse wheel change the settings, and the TV remembers them.
- **SYNC for delayed speakers.** With Bluetooth or other speakers that play late, the beat pulses used to land before the sound. MENU › SYNC delays the picture by up to 400 ms to match, and MENU › TAP SYNC works it out for you: tap Space (or the picture) on 8 beats you hear.
- **Reduced motion.** If your system asks for less motion (or you turn it on in MENU), the TV calms down: the picture reacts at most 120% as strongly (the default is 200%), hard looks, flashing and glitch effects and flash transitions are left out, there is no cut on the drop, and crossfades take twice as long.
- **Looks that suit the tempo.** Once the TV has the beat, slow music (under 95 BPM) brings up more calm, groove and mid-driven looks, and fast music (over 125) more hard, kick and hi-hat looks. It's a lean, not a rule: every look still comes up.
- **Effects answer the look instead of echoing it.** A look that mostly follows the kick no longer gets an effect chain that only follows the kick too; it gets one that also moves with the mids or hats, so more of the music shows on screen. Looks made of fine dots or thin lines (spirals, harmonographs) no longer get pixelating, halftone, tunnel, displacement or motion-blur effects, which smeared them out to near black; Beat Spiral (the first look) is also much denser and brighter.
- **A LIVE title card with your name.** When you go live, the web TV rolls in a red station ident, "LIVE" and your name, and keeps the name on its display. Set the name in Preferences › Web Broadcast › **Broadcaster name** (blank shows just LIVE). Older web pages simply ignore it. The LIVE badge on the TV now really switches, too.

### Snappier MIDI, and Esc Cancels the Unsaved-Deck Prompt (`ui/UIManager.kt`, `Main.kt`, `ui/NavigationSurface.kt`)
- **Controller knobs and buttons now take effect in the same frame.** Incoming MIDI used to be handled after the frame was drawn, so every turn reached the screen one frame late. It is now applied first. MIDI is also handled while the window is minimised, instead of piling up and replaying when you restore it.
- **Esc now cancels the "unsaved deck" prompt**, as its Cancel button's tooltip always said. Before, Esc did nothing there.
- Internal: the controller surfaces are built once instead of every frame, so the hardware knob layout is cached between frames.

### Old Feedback and 3D-View Settings Removed From Presets (`models/PresetModels.kt`, `presets/PresetMigrator.kt`, `presets/PresetDependencyAnalyzer.kt`)
- **Presets no longer have a deck-level feedback section.** Feedback has been an FX for a while; the leftover `feedbackParameters` field is gone from the preset format, along with its handling in the loader, the dependency check and the flame tools.
- **Your existing presets and sessions still load.** The old section is simply skipped, and presets saved from now on don't contain it. Only zoom and Z-rotate are stored as the deck's framing.

### Stock FX Chain Fixes (`defaults/fx_chains/*`, `web/tools/validate_content.mjs`)
- **Six stock FX chains got back settings they had been silently losing.** Renamed effect parameters had left them pointing at parameters their effects no longer have, so those settings were ignored: Pop-Art Comic Print's edge palette and overlay, Digital Bitcrush Mosaic's diamond pixels and split mode, Prismatic Crystal Kaleidoscope's spectral split, Grindhouse VHS Bootleg's phosphor mask and darker grade, Laser Concert Anamorphic's brighter grade, and Cosmic Black Hole Vortex's displacement (two values were out of range). Copies of these chains already in your library are not changed.

### Housekeeping: One Config Folder, Smaller Download (`ui/shortcuts/ShortcutManager.kt`, `ui/FileSystemManager.kt`, `build.gradle.kts`)
- **Custom key bindings now live in `~/.liquid-lsd/keybindings.json`**, next to your source notes, instead of a second `~/.liquidlsd` folder. **Custom key bindings are reset once:** the old file is not read. Copy `~/.liquidlsd/keybindings.json` over if you want to keep them.
- Removed the unused OpenAL audio library from the build, which makes the download smaller. Audio is unaffected.
- Internal: the bundled transition presets are now seeded from `default_transition_presets`, so they no longer share a folder name with the stock `.fs` transitions. Existing installs are not affected; only fresh installs and "restore defaults" use it.

### Master Knobs Say LEVEL, Not ALPHA (`macro/MacroEngine.kt`, `presets/SessionSerializer.kt`)
- **The Master bank's first three knobs are now labelled LEVEL A, LEVEL B and LEVEL BG** (they were ALPHA A, ALPHA B, ALPHA BG), matching the Level faders everywhere else.
- **Saved sessions are relabelled when they load**, but only knobs that still carry the old default label and still control the matching level. Knobs you renamed or rebound keep your label.

### Speeds Never Jump the Picture (`rendering/isf/PhaseIntegrators.kt`, `rendering/isf/ISFParser.kt`, `rendering/isf/ISFVisualSource.kt`, `rendering/isf/ISFFilter.kt`, `cv/ClockAnchors.kt`, `cv/Evaluators.kt`, every stock source and effect with a speed, `web/isf.js`, `web/evaluator.js`)
- **Fixed pictures that jumped when a speed changed late in a set.** The shaders multiplied each speed by the time since the app started, so the longer Liquid LSD ran, the further any change of speed threw the picture: an hour in, an LFO or the music on a speed made it jump every frame, and even turning a Speed knob, a macro or a preset morph scrubbed it. Liquid LSD now adds each speed up frame by frame, so changing it only changes how fast things move. This covers all 27 stock sources and the 5 effects with a speed or rate (Flight Speed, Morph Speed, Wave Speed, Hue Cycle Speed, Strobe Rate and the rest), on the desktop and the web TV. A freshly loaded source looks the same as before.
- **LFOs and step sequencers clocked in seconds or frames no longer jump when their period changes**, whether from the knob, a controller, OSC, a macro or a preset morph. Beat-clocked ones were never affected and stay locked to the bar.
- **Shader authors:** declare speeds as `"LSD_PHASES": { "FlightPhase": ["FlightSpeed"] }` in the ISF header and use `FlightPhase` instead of `TIME * FlightSpeed` (see the user guide, Visual Sources). The web TV's check that kept music off speed knobs now only applies to shaders that still multiply by time.

### Web TV: Viewer Controls (`web/ui.js`, `web/index.html`, `web/tv.css`, `web/autopilot.js`, `web/renderer.js`)
- **Change channel.** CH ▲ ▼ on the TV (or the arrow keys, or a swipe on the picture) skips to the next look or back to the previous one, with the FX chain it had.
- **FX** swaps the FX chain on the look on air; **HOLD** keeps the look until you release it.
- **TIME** sets how long each look holds (8, 16, 32 or 64 bars); **REACT** sets how strongly the picture reacts to the music (25-200%, 100% by default), to taste. Both are remembered.
- **On-screen display:** on every change the screen shows the channel, the look and its FX chain in phosphor green, plus the track playing on the radio. Click the picture or press `I` to see it again.
- **The heaviest looks only play on computers that can run them.** At power-on the TV times one frame of its heaviest fractal (about a tenth of a second). Pseudo-Kleinian, Nebula, Apollonian, Hyper Slice, Mandelbulb, Icosa, Mandelbox, Lenia and Reaction-Diffusion only join the rotation if that frame is quick (discrete graphics, Apple Silicon, fast integrated chips); laptops with basic integrated graphics and phones keep the lighter looks. Measured on an Intel UHD (Tiger Lake GT1): 52 ms, so those stay off there.
- **Smoother on slower computers and phones.** The web TV renders at a lower resolution when the graphics card can't keep up (and back up when it can), and never above 1080p internally, so 4K screens and laptops stay fluid. The next look's shaders load during the current one, so changes no longer stutter or show a look without its effects for a moment.
- **A beat light** on the badge blinks on every beat: green when locked onto the music, amber when keeping time on its own.
- **While the desktop is broadcasting live the controls are locked** and the screen says so. The badge now really switches to LIVE (it never did before).
- Fullscreen keeps the on-screen display; on a phone the picture fills the width and the controls wrap.

### Web TV: On the Beat (`web/beattrack.js`, `web/onset-worklet.js`, `web/dsp.js`, `web/autopilot.js`, `web/settings.json`)
- **The web TV finds the radio's beat and locks to it.** Pulses, flashes and beat-synced LFOs now land on the kicks of whatever is playing, not just at roughly the right tempo. It locks within a few seconds, follows tempo changes, and keeps time through breaks. The timing allows for the browser's audio delay, so the picture matches what you hear.
- **Looks change on the bar.** The autopilot counts its holds in bars (16 for the main looks, 32 for the background) and finishes each crossfade on a bar line, so the new look arrives with the music. The next look is loaded during the hold, so the change is never late.
- **No signal looks like no signal.** If the radio stream drops or goes silent, the screen fades to analog snow with NO SIGNAL, and the TV reconnects to the stream on its own every 10 seconds.
- **The TV follows the song.** When a track breaks down (the bass drops out) a calm or building look comes in on the next bar, and when the drop lands a hard look cuts in right on it, with a flash. All eight transitions are now in the rotation.
- **Very fast music (drum and bass) is followed at half time:** every kick still lands on a beat or a half beat.

### Web TV: Every Source On Air, Nothing Deaf (`web/presets/*`, `web/fxchains/*`, `web/playlists/*`, `web/tools/reactivity.test.mjs`, `web/checks/render_check.*`, `scripts/gen_web_presets.py`)
- **48 new web presets** give every web source a place in the rotation: Aurora Ribbons, Cyclic CA, Girih Stars, Glitch Blocks, Halftone Matrix, Harmonograph, Hyperbolic Tiling, Isometric Voxels, Kali Set, Metaballs, Quasicrystal, Thin Film, Tunnel Scenes, Video Feedback, Voronoi Cells and Wave Ripples each get a groove, a hard (or kick, hat or mid) and an ambient look. The ambient ones play on the background.
- **Ten more sources on the web TV:** Apollonian, Escape Time (Julia sets), Fluid Ink, KIFS, Lenia, Mandelbox, Mandelbulb, Nebula, Pseudo-Kleinian and Reaction-Diffusion, with 27 new looks; every desktop generator except Fractal Flame now plays on the web. Flights lunge forward on the kicks.
- **24 new FX chains on the web TV**, all moving with the music: reactive versions of the desktop's stock chains (Cyberpunk, Bitcrush, FLIR, VHS, Hyperspace, Laser, Chrome, Mercury, Neon, Pop Art, Prism, Warmth, Drop Weapon, Wormhole, Black Hole, 3D Elevation) and new ones for effects the web TV never used (ink smear, ripple drop, CRT, thermal drop, mirror ball, halftone, motion blur, luma key). Every one of the 27 effects is now on air somewhere. None of them strobe: fast full-screen flashing is a photosensitivity risk on a public stream.
- **Fixed pictures that jittered after a few minutes on air.** 23 presets modulated a speed (flight speed, flow speed, vibration speed...). The shaders multiply speed by the running time, so the longer the TV ran, the harder every wobble in the music jumped the picture. Those presets now move size, glow, colour and shape with the music instead.
- **Nothing deaf on the web TV.** Seven presets that ignored the music are gone, the three trail chains now move with kicks, mids and hats, and a test keeps any preset or chain that doesn't react to audio or the beat out of the playlists.
- **Full-frame looks no longer wash out.** Sources that fill the screen with colour (cellular automata, fractals, cells, ripples...) skip the trail and bloom chains, which piled up on them into one flat colour.
- **The drop strobe no longer flickers at random.** It flashes the picture negative once per loud bass hit instead of running a strobe whose rate jumped with the bass.

### Sources: Clearer Badge, One Gain, Lighter Off-Air Decks (`ui/PerformanceDeckControls.kt`, `ui/ParametersTabs.kt`, `ui/browser/*`, `ui/DeckSourcePicker.kt`, `rendering/Deck.kt`, `rendering/DeckRenderBudget.kt`, `rendering/Renderer.kt`, `rendering/VisualSourceRegistry.kt`, `presets/DeckOps.kt`, `parameters/ParameterResolver.kt`, `Main.kt`)
- **The badge says what a preset plays:** `curated-0001 · Fractal flame`, the source dimmed after the preset name (dropped first when space is short; the tooltip always has it). In Browse a saved preset's info column starts with its source, and a preset whose source isn't installed shows ⚠ and says it won't load.
- **Gain is one deck parameter, `Deck A/Gain`** (and so on), so a MIDI, OSC or macro mapping on it keeps working whatever the deck plays. Mappings saved to the old per-source address (`Deck A/Mandala/Gain`) still work. The duplicate **Alpha** rows under MST > LEVELS are gone; LEVELS is the level faders.
- **Deck Zoom and Deck Rotate** are the deck's own framing rows on the SRC tab, so they no longer look like a second copy of a generator's Zoom. Picking a new source resets them; a preset keeps its own.
- **Clicking the stock source of the preset you're playing loads that source's defaults.** Clicking the source a deck already plays bare still does nothing.
- **The A/B queue arrows say where they load:** both rows' tooltips name the off-air deck the next item goes to.
- **Off-air decks cost less GPU.** PV renders at half the output size unless it's streamed. With *Off-air decks at half frame rate* (Preferences > General, on by default), a deck the output can't show renders every other frame; its monitor runs at half rate and simulations on it run at half speed until it comes on air. Streamed decks always render in full.
- **Shaders no longer follow the mouse.** `iMouse` / `u_mouse` read the centre of the frame, so moving the cursor around the UI doesn't steer the output.
- **A source that fails to compile is marked** ⚠ in Browse, with the first compiler error on hover.
- **Bundled source fixes reach existing installs.** On startup a bundled generator file you haven't edited is updated to the new version; an edited one is kept.
- **The empty-deck card** has one *Add Source* button that opens Browse on the deck's sources and presets (the long flat preset menu is gone), in the theme's colours.
- **One name:** sources are *sources* (a procedural one is a *generator*); "visual source", "Gen" and "Stock Generator" are gone.

### Source Fixes (`rendering/Deck.kt`, `rendering/VisualSourceRegistry.kt`, `rendering/isf/ISFVisualSource.kt`, `models/PresetModels.kt`, `presets/DeckOps.kt`, `presets/PresetManager.kt`, `ui/DeckPresetController.kt`, `ui/ShaderLocationsPreferencesPanel.kt`, `ui/PerformanceDeckControls.kt`)
- **Tagged presets no longer show as unsaved the moment they load.** Every garden, curated and imported flame (and any preset with tags or notes) showed `*` and a red Save right away, and loading something else over it asked about unsaved changes.
- **Changing sources no longer leaks GPU memory.** Picking a generator or loading a preset left the previous one's buffers allocated (tens of MB per Fractal Flame load, plus simulation grids and feedback buffers), so a long queue of flames kept growing. An external-video stream you switch away from is disconnected too.
- **Save writes back where the preset came from.** Saving a preset loaded from a subfolder (garden, imported-flames, your own folders) used to create a second copy at the top of `presets/`. Save As with a new name still saves to `presets/`. Auto Save follows the same rule.
- **A preset whose generator is missing won't load.** It used to keep the previous generator, reset its parameters and show the preset's name on it. You now get a message naming the missing source, and the deck is left as it was. In a restored session such a deck comes back empty and is listed under missing items.
- **Presets of shaders added after startup now load.** Sources picked up by Rescan Now could be picked, but their presets fell back to the previous generator.
- **Rescan Now and Add Folder no longer touch the GPU off the render thread**, and rescanning no longer breaks effects and transitions already in use.
- **Deck Zoom and Rotate Z now work on Isometric Voxels and Wave Ripples.** User shaders with inputs named `RotateX` / `RotateY` now count as 3D, like the bundled raymarchers.
- **Removed 16 deck parameters that did nothing** (the old deck feedback and 3D-view controls). They no longer appear as MIDI/OSC/macro targets or get randomized, and new presets don't save them. Older presets still load.
- **Tooltips:** Eject says it empties the deck and keeps its FX chain; the deck's die lists what it randomizes; Save is greyed out on an external-video deck, with the reason. A user shader's parameter no longer borrows the old Feedback description because of its name.
- **Docs:** the Visual Sources page no longer promises live shader recompiling, and documents shader ids, `is3D` and the Eject behaviour.

### FX Polish (`ui/FxChainHeader.kt`, `ui/FxSlotCell.kt`, `rendering/FxChain.kt`, `presets/FxShortlist.kt`, `presets/FxOps.kt`, `presets/SessionSerializer.kt`, `rendering/Renderer.kt`, `ui/FXChainMacroStrip.kt`)
- **`BYPASS` is now `FX ON`.** The chain switch was lit while the chain was *on*, under a label that said the opposite. It now reads `FX ON` (lit = on), like each slot's power button, and whether it is on is saved with your session.
- **The unsaved `•` now means what it says.** It lights up for any change the chain file stores: a slot, a parameter, a Dry/Wet, a link or a Metaknob target. Turning the Super Knob or a Metaknob is still performing, not editing, so it doesn't count. **Revert to Saved** now undoes parameter tweaks too.
- **One chain menu.** The FX row's `⋮` and the chain's Edit tab show the same menu: Focus, Save As, Revert to Saved, Clear All Slots, Copy / Paste Chain. *New Chain* is gone: **Clear All Slots** empties the chain and starts a new Untitled one. Save As starts in the folder the chain came from.
- **Ctrl+Z undoes every FX change**, wherever you make it: dragging slots to swap or copy, drops, Paste, Reset Parameters, Clear, Revert and Library loads. Stepping through the shortlist and FX queue steps are not undone step by step.
- **The shortlist arrows show where you are.** The slot name's tooltip says which list ◀ ▶ walk and your place in it (`★ 3/8`, `Blur 4/12`). Stepping off either end of an effect's category now lands in your favorites.
- **The mouse wheel no longer swaps a live effect by accident.** Hold Ctrl to step a slot with the wheel; a plain wheel scrolls as usual.
- **Middle-click:** on the Super Knob it does nothing (centring it moved every linked slot), and on a focused parameter's knob it restores that parameter's default, like its ⟲ button.
- **A turned-down chain says so.** When a chain's own Dry/Wet (set on its Edit tab) is below 100%, its name shows it (`Wet 40%`), and at 0% the name is dimmed.
- **A Metaknob with no targets says so:** its knob reads `NO TARGET` instead of `META`, and the slot's tooltip explains.
- **Feedback and trail effects start clean when they come back.** A slot that was bypassed, at 0% wet or in a switched-off chain no longer flashes the picture it held when it stopped.
- **One name per thing:** the Edit block is **SUPER KNOB & METAKNOBS**, the link-all toggle is **Link All** (also on the Twister), slots are **Slot 1-3**, and the chain's level is **Chain Dry/Wet**. The duplicate `Deck X/FXChain/DryWet` parameter path is gone; MIDI / OSC mappings to it need relearning on `Deck X/FX/DryWet`.
- **Tooltips on the FX queue arrows** say which deck the item goes to, and that Decks A and B share one A/B queue position.

### FX Chain Fixes (`rendering/FxChain.kt`, `presets/FxOps.kt`, `presets/SessionSerializer.kt`, `presets/PresetRepository.kt`, `rendering/Deck.kt`, `rendering/Mixer.kt`, `macro/FxMacroSync.kt`, `ui/FxParamCell.kt`, `ui/ParametersTabs.kt`)
- **FX chains no longer all show as unsaved at launch.** A chain restored from your session is compared with the file it came from, so the amber `•` and Save only light up when it really differs; the starting chains are clean too, and Revert to Saved works on them.
- **Saving over a chain file keeps its tags.** Save used to write the file back with no tags. Save As also starts from the chain's tags, and the chain takes the name you saved it as.
- **A failed chain save tells you.** A write error (disk full, no permission) now shows a message and the chain stays marked unsaved, instead of looking saved.
- **Eject and empty presets leave the FX chain alone.** Ejecting a deck used to reset its FX chain's parameters, Super Knob and links and blank its name while keeping the effects, so a later Save wrote the reset values over the chain file. Clearing a deck's FX on purpose (Clear with FX) now also refreshes the FX row's knobs.
- **Resetting a focused parameter lands on its default.** On rate/speed/decay-type parameters (the exponential focus knobs) the ⟲ button and the Twister tap used to leave the parameter at a different value; a parameter the Metaknob drives now resets by moving the Metaknob.
- **Ctrl+Z undoes FX changes made in Edit.** Paste Chain, Clear Chain Slots, Paste Slot, Clear Slot and drops onto a chain or slot in the Edit bay can now be undone; before, Ctrl+Z skipped them.
- **The focus parameter page follows the effect.** Replacing the focused effect with one that has fewer parameters (or hiding knobs) used to leave the row on a page that no longer exists, with knobs 2-4 blank.

### Linked FX Knobs Work, Relative Super Knob, Metaknob Fixes (`macro/MacroEngine.kt`, `rendering/FxChain.kt`, `rendering/isf/ISFFilter.kt`, `ui/FXChainMacroStrip.kt`, `ui/FxLinkDefaults.kt`, `ui/LinkModeButton.kt`, `ui/FxSlotCell.kt`)
- **A linked slot's knob now moves its Metaknob.** Before, turning knob 2-4 on a slot linked to the Super Knob did nothing and snapped back, and in Focus Mode a linked slot's knob 1 was dead. Turning it now moves just that Metaknob; the Super Knob carries on from there (Relative) or picks it up again when it reaches it (Pickup).
- **The Super Knob no longer yanks a Metaknob you set by hand.** Moving a linked Metaknob any other way (its Edit row, MIDI, or editing a parameter it drives) is treated the same as turning its knob.
- **"Default FX chain linking" is now Linked or Unlinked, Linked by default.** The Auto option (unlinked while a Twister is connected) is gone: a linked slot no longer costs you its knob. A saved Auto setting reads as Linked.
- **Fixed: a Metaknob with no targets came back as a Dry/Wet control after saving.** An empty target list is now saved and restored as empty.
- **Fixed: a target naming a parameter the effect doesn't have drove Dry/Wet.** It now drives nothing and shows `(missing)` in the target editors. A user shader that shares a stock effect's id no longer gets that effect's curated target.
- **A Metaknob aimed at Dry/Wet now owns it** like any other target: the focus header's `Wet` slider moves the Metaknob instead of being overwritten every frame, and macro, MIDI and OSC writes to it are suspended.
- **Focus in Edit is the real focus.** The CHAIN MACRO block's Focus used to be a separate, Edit-only state that never moved the knobs. Focusing there (row menu) now focuses the chain everywhere, and the block shows which parameters knobs 2-4 hold, with page arrows and **Group Mode**.
- **Removed *Replace all links with...*** from the Metaknob row menu (it wiped every link at once); links are edited in the slot's Metaknob links block and on the Edit-row strip. *Reset to Factory Default* is now **Remove Saved Default for <Effect>**, and both default items explain what they save and reset.
- **New: Super Knob response** (Preferences), **Relative** by default. Every linked slot now moves as soon as you turn the Super Knob and keeps its own position: slots at 20% and 90% both rise, stay apart, both reach 100% at the top and 0% at the bottom, and come back when the Super Knob does. **Pickup** keeps the old behaviour (each slot waits until the Super Knob reaches it, then follows it exactly); a slot still waiting shows an amber link button with both values in its tooltip.
- **On the Twister, a slot waiting for Super Knob pickup blinks.** In Pickup mode its LED strobes amber and dark (2 Hz) until the Super Knob reaches it, on the stock firmware and in native mode; on the stock firmware its ring is also dimmed. The ring keeps showing the Metaknob. Amber / dark rather than row colour / amber, because the FX rows' warm LED colours are too close to amber to read as a blink.
- **One word per thing.** What a Metaknob drives are now its **targets** everywhere (Metaknob targets, Add Target, Remove Target), like macro knobs; **Link** only means a slot following the Super Knob; the knob-travel setting (full range, first half, ...) is the **zone**. A parameter's row menu in Edit has a single **Metaknob Target** check instead of a second copy of the zone list.
- **Swapping effects no longer moves their Super Knob link setting.** Dragging an effect onto another slot (or reordering a chain) moves only the effects; each slot keeps its own link, as it already did for Ctrl+drop duplicate, paste and load.
- **A tap on the Super Knob's switch does nothing** (it used to reset it to the centre, which moved every linked slot at once). Shift + tap is still Chain Link.
- **Rate, speed, frequency, decay and feedback parameters respond exponentially on the focus knobs 2-4** (also names built from those words, like `fbDecay`), so the slow end gets more of the knob. Turning focus on never changes the value.
- **A Metaknob with several targets starts where they all come closest to their defaults** when a slot loads or resets, instead of matching only the first target and moving the others.

### Queue Header Declutter (`ui/browser/QueueToolbar.kt`)
- **Export and Clear moved into a ⋮ menu** at the right of each queue column's caption ("Export as playlist...", "Clear queue"), so the button row has room to breathe.

### Pairs Follow the Twister Page (`ui/PerfRows.kt`, `ui/ParametersState.kt`, `ui/PerformanceDeepEditBay.kt`, `ui/NavigationSurface.kt`)
- **A pair is now the two rows that share a half of a Twister page, in Browse and in Edit.** On the MIXER page that makes Transitions + Master FX one pair and Master MST + Clock the other. Before, Browse paired Master MIX with Master FX and Transitions with Clock, so half of each pair had nothing to browse.
- **The Master pair is Transitions + Master FX**, and both halves browse: the Master FX chain and the transition. It opens on the half you touched last (the Master FX chain at first). The Master badge and the main monitor open it, in place when the page shows those rows. The old Transitions + Clock pair is gone.
- **Master MST + Clock have nothing to browse**, so they are not a pair view; they only pair in Edit (see below). On that Edit tab the Browse button is greyed with a tooltip saying so.
- **The Twister's pair walk is Deck A, B, BG, PV, Master**; knob 13 (send and quick switch) is the Master pair.
- **The Master MIX row's pill is now `MST`**, to match the Edit rail.

### Master Levels Editor and Clock Triggers (`ui/ParametersTabs.kt`, `ui/PerformanceClockTriggers.kt`, `ui/PerformanceClockControls.kt`, `ui/ParametersState.kt`)
- **Edit's side rail is now `MST OUT A B BG PV`.** `MST` has two sections, `LEVELS` and `CTRL`, and shows the Master MST row with the Clock row. `OUT` (the former `MIX`) has `FX` and `TRANS` and shows Transitions with Master FX.
- **LEVELS edits every deck's level and the master level in one grid** (a deck's Gain is on its SRC tab). The master level moved here from TRANS, which now starts with Crossfade. Bindings, presets and macros are unchanged.
- **The Master MST row's gear opens MST > LEVELS**, the Master FX gear opens OUT > FX and the Transitions gear OUT > TRANS. The gear stays lit on the row the editor is on.
- **The Clock row's tempo controls are a tidy 3 x 2 grid** to leave room for the queue and randomize buttons at 1280 px: `MAN AUDIO LINK` over `TAP SNAP [-|+]`, all the same size, with the BPM readout beside them and the four beat dots under it. `/2` and `x2` are gone (Preferences > Tempo & Sync still has them), `RESYNC` is now `SNAP`, and `LINK` is always in its cell (dim while Link is off).
- **The Clock row has queue and randomize buttons**, with captions and button text in the same size and colour as the captions under the knobs. `QUEUE` (left): a caption line `A/B | A/B FX | BG | BG FX | TRN` over a line of `◀ ▶` pairs, with a play / pause button beside each caption (it toggles that queue's auto-advance, lit while running). `RAND` (pushed to the right edge, with randomization on): `A B ALL` over `BG PV` (undo with Ctrl+Z). Every button is a Mixer parameter also listed on MST > CTRL, so right-click Learn MIDI / OSC works from either place. The A/B FX and BG FX queues gained those parameters (`Mixer/fxQueuePrev`, `fxQueueNext`, `fxBgQueuePrev`, `fxBgQueueNext`); a MIDI CC, OSC or a click drives them, and modulation on them does while the queue's Auto is on. The buttons start right after the tempo controls (no room is kept for the Link button while Link is off), so a block is only left out on a window too narrow for it. Every other queue group, and the `RAND` block, has a faint tinted background, like the Library's queue columns, so it is clear which captions and buttons go together.

### Slots Bind the Library In Place (`ui/ParametersState.kt`, `ui/LibraryPanel.kt`, `ui/BackNavigation.kt`, `ui/PairKnobTouch.kt`)
- **Clicking a source name, an FX chain name, an FX slot or the transition name now works right in the Perform view.** Nothing moves: the Library below starts applying to that slot, and the slot's name and buttons (Save, Clear Slot) show on the Library's tab line with a ✕. The slot is outlined on its row and the list's border takes the row's colour. A click on a row applies it (Ctrl+Z undoes it); a double-click applies it and goes back to the plain Library. Esc, the ✕, or clicking the slot again stop without applying. Changing page stops too.
- **Deck monitors, the main output monitor and the Master `M` badge do the same** for their default half: a deck's source, or the Master FX chain.
- **The pair view now only opens when the slot's rows are not on the current page**, for example clicking the BG monitor from the A/B page, or sending to such a deck from the Twister.
- **Space, or maximizing the Library, pauses the binding; Esc or Space again brings it back.**
- **The controller browses the list while a slot is bound**, as in the pair view: knob 16 is the cursor (tap applies, Shift + tap queues), knobs 1-8 stay live on the page's first two rows, and touching one of them moves the binding to that row's slot. Shift + tap on a send knob moves the binding to that deck.

### One Header for Browse and Edit (`ui/BayHeader.kt`, `ui/PerformanceDeepEditBay.kt`, `ui/PerformanceBrowseBay.kt`, `ui/NavigationSurface.kt`)
- **The pair view and Edit share one header line.** `Back`, a `Browse | Params` switch, the target with its buttons, and what the queue plays next sit in the same place in both, so switching moves nothing. Edit now has a visible Back. On the Transitions pair, Params opens the transition editor.
- **The Master pair browses the Master FX chain** when nothing has been touched yet, instead of showing an empty list.
- **Esc goes back to where you were after opening the Library from Edit or the pair view** (Space, Ctrl+F, `/`, the menu or the controller), with the same slot bound.
- **Trying sources on a deck with unsaved changes asks once.** Your Save or Discard answer is reused while that deck stays bound; Ctrl+Z still undoes each load.
- **Touching a controller knob no longer pulls the browser off the Queues or Macros tab**, unless the touch moves the binding to another slot.
- **Controller in the pair view:** right-middle steps the tab as in the Library, right-bottom steps the panes (Shift + right-bottom still clears the slot), and Shift + tap on knob 16 adds to the queue.
- **Saved presets, saved effects and saved transitions are highlighted as applied** in a bound list, not just stock items.

### Library List Polish (`ui/browser/PresetListPanel.kt`, `ui/browser/LoadedMarks.kt`, `ui/browser/BrowseRecents.kt`, `ui/browser/BrowserPane.kt`, `ui/browser/QueueToolbar.kt`)
- **Library rows are easier to read.** Stock items no longer show an empty box, long names are shortened with "..." (full name on hover), saved names like `hyperspace_crash_zoom` read "Hyperspace crash zoom" (the file name is unchanged), and the heavy-shader mark is a muted gauge with an explanation instead of a warning sign.
- **See at a glance which decks hold an item.** Each deck that holds it gets one coloured chip (`A`, `B`, `BG`, `PV`, `M`), then colour bars when space runs out; a count appears only for many slots. Hover for the full list.
- **New Recent folder** in Sources, FX and Transitions: the last 20 items you loaded or applied, newest first, kept across restarts (`library/src_recent.json`, `fx_recent.json`, `transition_recent.json`).
- **Same menus everywhere.** FX and transition rows open their menu on right-click too, the words match across tabs (`Rename...`, `Clone`, `Delete...`, `Add to '<playlist>'`), every saved file and playlist has **Reveal in File Manager**, and a bound list's menu starts with **Apply to <target>**. The tree's fold arrows, item counts and the header buttons (new playlist, new preset, save FX, save transition) have tooltips that say what they do.
- **Deleting a saved effect or transition also removes it from the queues and playlists**, as deleting a preset already did.
- **Queues tab:** an empty queue says how to fill it, all five columns have the same button strip, and the controller steps the columns left to right as drawn.
- **External video can be dragged onto a deck** like a stock source.

### Library Keyboard and Dialogs (`ui/browser/DockActions.kt`, `ui/ModalKeys.kt`, `ui/browser/BrowserPopupHandler.kt`, `ui/UIManager.kt`)
- **Enter runs the row's default action on every tab**: in the Library what a double-click does, in a bound list apply. Before, only Transitions answered Enter.
- **Typing a letter while the list has the keyboard starts a search** with it (keys bound to a shortcut, such as `Q`, keep their shortcut).
- **Delete follows Preferences > Shortcuts** (Backspace works too) instead of being fixed.
- **Alt+click a Sources row to preview it on Deck PV.**
- **Dialogs answer the keyboard.** Rename, Delete, New Playlist and Export focus their text field, Enter confirms and Esc cancels without leaving the Library. The unsaved-deck prompt saves on Enter, and its buttons are the same width.
- **Esc that closes a menu or popup no longer also goes back** a view.

### Edit View Polish (`ui/ParamLabels.kt`, `ui/ParametersRenderer.kt`, `ui/ParametersTabs.kt`, `ui/PerformanceDeepEditBay.kt`)
- **Edit shows readable parameter names.** Grid rows and Metaknob lists use the shader's own label, or split names like `CellScale` into "Cell scale". Presets, MIDI and OSC mappings are unchanged.
- **Properties is never empty in Edit.** Opening a deck or Master, or switching tabs, selects the first knob-assigned parameter (or the first row).
- **Knob captions use the readable name too.** Source and effect knobs that were labelled with a cut-off raw name ("TRACKINGJ") now carry the whole readable name ("TRACKING JITTER"), shortened with "..." only when the caption is too narrow; focus-mode effect knobs show "Tracking jitter". Looks and presets saved before keep the old stored caption until their knobs are rebuilt.
- **Fixed clipping:** the side rail no longer cuts off "CTRL", the TRANS tab's transition selector fits its name, and the Min/Max fields in the macro and Metaknob binding editors no longer cut off "Max". CTRL and TRANS labels are in sentence case ("Queue prev", "Master level").

### KIFS Color Spread (`library/sources/kifs/kifs.fs`, `rendering/SourceDocRegistry.kt`)
- **New Color Spread knob (default 1, with Saturation and Brightness now also defaulting to 1).** KIFS used to show about two colours, because the folds make every copy of a detail identical and the ramp only looked at the orbit trap. Color Spread shifts the hue by three things the folds do not erase: the fold level the orbit came closest at, the point's position in space, and the way the surface faces. Raise it for a wider spread of colours, 0 gives the old plain ramp, and the gold ramp ignores it. New KIFS decks start bright and fully spread; saved looks keep their own values.

### Reaction Diffusion Stays Out of the Black (`library/sources/reaction_diffusion/reaction_diffusion.fs`)
- **Reaction Diffusion no longer goes black when Regime, Feed Trim or Kill Trim are pushed.** The chemistry dies out for good when the kill rate is too high for the feed rate, and the end of the Regime sweep sat in that dead zone. Kill is now kept inside the band where patterns exist (measured with a CPU port of the sim), which also stops the flat, flooded grid at the other edge; the Regime path was moved to stay inside it, and the trims are a little narrower. If the grid does go empty anyway (for example from a Diffusion change), it now reseeds itself.

### Lenia Recovers From Extinction (`library/sources/lenia/lenia.fs`)
- **Lenia no longer stays black after Growth Center is pushed too high.** Above about 90 the growth peak sits above anything the field reaches, every cell decays to zero, and an empty grid can never grow again, so lowering Growth Center did nothing. The shader now checks a coarse lattice of cells each step and, when the whole grid is empty, reseeds it. Turning Growth Center back down brings the creatures back.

### KIFS Holds Still by Default (`library/sources/kifs/kifs.fs`, `rendering/SourceDocRegistry.kt`)
- **KIFS now starts static.** Morph Speed and Flight Speed default to 0, so the object no longer reshapes or drifts until you raise them. Before, the defaults (0.2 and 0.15) kept it moving even with Rotate X/Y/Z at 0. **Twist and Morph no longer turn the object.** The per-level rotation now skips the outermost level, so the overall shape stays in place while the nested geometry inside twists, and an LFO on Twist reshapes the interior without spinning it. Rotate X/Y/Z is the only control that turns the whole object. **The zero position now faces the shape.** The camera looks straight at a face (a cube face for Menger and Mixed, a triangular face for Sierpinski and Octahedral) instead of down a corner. With Flight Speed raised, the dolly dives toward a corner of that face. Saved KIFS looks with non-zero Twist or Morph will look different, and every KIFS look is framed face-on now. Presets and decks that saved their own values are unchanged.

### Locked Values Are Linked to Their Knob Both Ways (`macro/KnobDrive.kt`, `ui/ValueParamSection.kt`, `ui/CustomRangeSlider.kt`, `ui/ParametersRenderer.kt`, `rendering/isf/ISFFilter.kt`)
- **Editing the Value of a knob-driven parameter now moves the knob.** Before, a parameter driven by a macro knob or an effect Metaknob had a read-only Value in Edit, and the knob moved the Value one way only. Now dragging, scrolling or typing in **Initial Range** runs the edit backwards through the link's curve and sets the knob, and the parameter follows in the same frame. A Metaknob that is itself on a macro knob passes the edit up to that macro knob. Other targets of the same knob move with it. Stepped and S-curve links land on the nearest position, and a typed value outside the link's range stops at the knob's end. The Max Points, Lobes, Recipe and Choice widgets are still locked, as is the Value cell in the parameter grid (click only).
- **Metaknob-driven parameters now look driven.** They get the cyan accent bar, tint and label of a macro target, plus the `[K1]` badge when the Metaknob sits on a macro knob. Their tooltips name the Metaknob and its knob (`Locked: Driven by its Metaknob [K1] link`), and the Edit caption reads `Linked to its Metaknob [K1]. Editing the value moves the knob.` Randomize is off for a linked Value. (`ModulatableParameter.metaDrivenBinding` and `metaDrivenKnob` are refreshed by the filter each frame.)

### Browser Rows Show What Is Loaded Where (`ui/browser/LoadedMarks.kt`, `ui/browser/PresetListPanel.kt`, `FXBrowserPanel.kt`, `TransitionBrowserPanel.kt`)
- **Every row in the Sources, FX and Transitions lists now carries colored badges** in a fixed gutter to the left of the name, in the Library and in the Browse bay alike. Sources show the deck (`A`, `B`, `BG`, `PV`): a generator, saved preset or external stream loaded on two decks shows both, and a deck running a saved preset marks that preset's row only, not the generator underneath it. Stock effects show deck and slot (`A2`, `BG3`, `M1` for Master FX), saved FX chains show the deck (`B`), and the current stock transition shows `M`. When the badges do not fit (an effect used in several slots, say) they collapse into one gray `×n` chip; hover the gutter for the full list. Saved single effects (`.lsdfx`) and saved transitions (`.lsdtrans`) are not tracked per slot, so they carry no badge.
- The old "●" prefix is gone: in the Browse bay the row applied to the bound deck, slot or transition is now tinted across the whole row.

### Monitor Drag Moves the FX Chain Too (`presets/DeckOps.kt`, `ui/DeckControlPanel.kt`)
- **Dragging one monitor onto another now carries the deck's FX chain along with the source**, for Move, Copy and Swap. Before, only the source and its knobs travelled and each deck kept its own chain. Dropping a monitor on another opens one menu of nine choices, in groups of three: **Move**, **Copy** and **Swap**, each for **Source**, **FX** or **Source + FX**. (The old right-drag path never fired and the left-drag direct Move was dead code; both are gone.) A Source-only change leaves macro knob bindings aimed at the FX chain behind (the target deck's knobs lose them); an FX-only change leaves the knobs alone. Still not undoable. (`DeckScope`; `DeckChange.CopyFrom/MoveFrom/SwapWith` take a scope.)

### Edit Shows Two Rows (`ui/PerfRows.kt`, `ui/ParametersState.kt`, `ui/rack/RackUnit.kt`)
- **Edit now keeps the open unit's pair of rows on screen**, as Browse does: a deck's SRC and FX rows, Master's Transitions and FX rows on the OUT side tab, and Master's MST and Clock rows on the MST side tab. Switching between SRC and FX (or FX and TRANS) no longer swaps the row, so nothing redraws. The lit gear marks the row the editor is on; clicking the other row's gear moves the editor to it, and clicking the lit one closes Edit. The editor bay is one row (74 px) shorter than before.

### Edit Side Rail: CTRL Is Its Own Tab (`ui/ParametersTabs.kt`, `ui/ParametersState.kt`)
- **The Edit side rail is now `MST  OUT  A  B  BG  PV`.** The queue, clock and morph triggers moved out of the output tab onto a new first **MST** tab (section `CTRL`, beside `LEVELS`). **OUT** holds `FX` and `TRANS`, and returns to whichever you last used. **Master level** moved to the top of **MST > LEVELS**, so TRANS starts with crossfade and fade speed. Every parameter is still modulatable; macro bindings follow their parameter to its new tab.

### Transitions Row Matches the FX Rows (`ui/PerformanceTransitionsControls.kt`, `ui/PerformanceMatrixPanel.kt`)
- **The Transitions row is laid out like a deck FX row.** Line 1 is the transition picker with the Edit gear at its end (the gear no longer sits under the XF badge). Line 2 is `[⋮] [Save] [◀] [▶] [A] [B] [AUTO] [time]` in equal cells. **Save** stores the current transition as a `.lsdtrans` preset and turns amber when it differs from its defaults; the **⋮** menu has Save As, Browse Transitions. The queue position (`3/12`) moved into the ◀ ▶ tooltips.
- **The MIXER page now runs Transitions, Master FX, Master MST, Clock.** Transitions moves to the top row (Twister bank 3 knobs 1-4) since it is the row you perform with; Master MST drops to the third row (knobs 9-12). A saved copy of the MIXER page in `library/perform_pages/` keeps its old order until you delete it.

### Edit FX Tab: Slots Are an Accordion (`ui/ParametersTabs.kt`, `ui/ParametersState.kt`)
- **Only one FX slot is expanded at a time** in a chain's Edit FX tab, so a long effect no longer pushes the other slots off screen. Opening a slot collapses the others; collapsed slots show their Dry/Wet percentage on the header. The first filled slot is open by default. Chain Wet/Dry stays at the top, and the **CHAIN MACRO** section (Super Knob and Metaknob rows) has its own chevron to collapse it; Link all stays on its header. (`ParametersState.fxExpandedSlot` replaces `fxSlotCollapsed`; `fxMacroCollapsed` holds the macro section's state.)

### Step Sequencer: Glide Trace, Ghost Steps, Auto-Randomize, Snap, Keyboard, Undo Everywhere (`ui/SeqSection.kt`, `ui/ModulatorUndo.kt`, `parameters/SeqPatterns.kt`, `rendering/MorphState.kt`)
- **The bars now draw the output line and a live dot.** A white trace shows what the sequencer will really output: flat steps at 100% Step Hold, linear or S-curve slides below it, so Step Hold and Glide Curve are visible instead of guessed. A dot rides it at the current position.
- **Steps past the length show ghosted** after the last playing step, so it is clear they are kept. Patterns shorter than 8 steps now keep 8-step-wide cells instead of stretching to fill the panel.
- **New Auto toggle** (shown when randomization is enabled): preset and deck randomization also re-roll the pattern, and the deck's morph slides between patterns. Step Hold's randomize range now takes part in deck morphs too (it did nothing there before).
- **Snap menu** (Off, 5%, 10%, 12.5%, 25%) for painting and nudging; **keyboard editing** (click a bar, then arrows, Delete, Enter while the pointer is over the bars); **Euclid** gets a Rotate slider and a hit preview; bars dim while the modulator is bypassed.
- **Ctrl+Z now covers the LFO, Audio and MIDI CC panels as well** (one step per drag), not just the sequencer.
- Internal: `SeqPatterns.glide` is the one glide formula for the evaluator and the editor trace (output unchanged; `Evaluators.kt` re-marked in `sync_manifest.json`, web vectors regenerated for the new `randomizeSeqSteps` field); `CvModulator.randomizeSeqSteps`; `ModulatorSnapshot` carries `seqHold` and `seqSteps`; `ModulatorUndo` replaces the sequencer-only undo wrapper.

### Toggle Buttons Share One Helper (`ui/ButtonChrome.kt`)
- **Selected toggle and pill buttons now use `ButtonChrome.toggleButton`**: the Audio Continuous/Transient pair, the sequencer's Glide Curve, the beat-preset pills, and the Max Points and Lobes pills. A selected button now lightens on hover and darkens on press like other lit buttons (the old ones stayed flat), unselected ones use the theme's own button color instead of fixed greys, and the label ink is chosen to read on the fill instead of always black.

### Step Sequencer On by Default; Pattern Edits Undoable (`ui/AppPreferences.kt`, `ui/AppPreferencesStore.kt`, `ui/SeqSection.kt`)
- **The step sequencer is now enabled by default**, so its column and SEQ tab are there from the start. Turn it off in Preferences -> General if you don't want it. Settings saved before this change held the old default, so the first launch after updating turns it on once (`sequencerDefaultedOn` in the settings file); after that your choice sticks.
- **Ctrl+Z now undoes sequencer edits.** A paint drag, a toolbar action (Randomize, Fill, Paste...) or a slider drag on the SEQ panel is one undo step.

### Wider Default Modulation Range (`ui/ParametersRenderer.kt`, `ui/PropertiesPanel.kt`)
- **New LFO and Audio modulators now start at -100% to 100%** (depth 1.0) instead of -50% to 50%. Existing modulators and presets are unchanged.
- **New modulators default to Clock Unit = Beat with an interval of 1 beat** (was Time). This applies to the LFO and the Step Sequencer (`CvModulator.genUnit`). Saved presets keep their stored unit; the web evaluator test vectors were regenerated.
- **The LFO now has the same one-click Beat Presets row as the Step Sequencer** (1/8 to 16 beats) above its Beat Div slider. The pill drawing is shared (`ui/BeatPresetPills.kt`).

### Tour Staleness Report (`scripts/tour_staleness.py`, `scripts/render_tour.sh`)
- **New `scripts/tour_staleness.py` lists which walkthrough videos need re-rendering**, from git instead of a hand-kept list. Each render now stamps its commit in `rendered_at.json`; the script maps a tour's widget keys to source files and reports commits since then that touched them, the tour script or the renderer. Developer tooling only; see `docs/developer/tour_renderer.md`.

### Step Sequencer: Bar Editor, Pattern Tools, Phase and Offset (`ui/SeqSection.kt`, `parameters/SeqPatterns.kt`, `cv/Evaluators.kt`)
- **The step grid of 32 text boxes is now a bar graph.** Click and drag to paint a pattern (values snap to 5%, `Shift` for free), scroll over a bar to nudge it, double-click to type a value, right- or middle-click to reset. Rows hold up to 16 steps; the playing step is outlined.
- **New pattern toolbar:** Randomize, Invert, Shift < / >, Copy / Paste (shared between sequencers, includes length), Fill... (Ramp Up/Down, Triangle, Alternate, Pulse, All On), Euclid... and Clear.
- **Length is a 1-32 slider** instead of 8/16/32 buttons, so odd lengths work; steps past the end are kept. **New Phase slider** (with randomize) replaces the hidden value "Reset to Step 0" used to overwrite; the button is now "Sync to Step 1". **New Offset slider** beside Depth. **Step Hold** gets a randomize toggle and reads "100% (stepped)" / "0% (full glide)"; Glide Curve greys out when nothing glides.
- Changing Clock Unit now converts the step duration instead of resetting it, and no longer leaves the old unit's randomize range behind.
- Internal: playhead and evaluator share `seqCyclePosition`; pattern operations are pure functions in `SeqPatterns` (tests in `SeqPatternsTest`); `CvModulator.randomizeSeqHold`. The tour widget key `seq_step_<i>` is now `seq_bars_<row>`, and `tours/modulation.json` paints the pattern by dragging. The web evaluator is unchanged (the evaluator edit was a pure extraction; `sync_manifest.json` re-marked).

### Web Broadcast Hidden Behind Advanced; Relay Requires a Token (`ui/PreferencesPanel.kt`, `server/server.js`)
- **The Web Broadcast preferences tab is now hidden by default.** Turn on *Show Advanced Preferences* in General to show it; it also shows when a relay URL and token are already saved.
- **The relay server no longer has a default token.** It exits at startup unless `LSD_TOKEN` (or `lsd_relay_token` in rc.conf) is set, since the old default was in the public repo. If you ever ran a relay without setting one, change its token.

### Tour Renderer: Live Pipeline Diagram (`tour/PipelineDiagram.kt`, `tour/TourRunner.kt`, `rendering/FxSlotTaps.kt`)
- **The walkthrough now opens with a live schematic of the video pipeline** before it shows any UI: decks, their FX chains, the transition, BG behind, master FX and the audience, with PV apart. Every box shows the real video at that point, each FX slot included, and the camera then zooms in on a generator, an effect and a transition to show their parameters (with live value bars) and the ways to control them. The diagram shrinks into a corner mini-map that comes back at the start of every chapter of every walkthrough video, lighting the part being discussed. Developer tooling only; nothing changes in the app.
- Internal: new script actions `pipe`, `pipe_add`, `pipe_focus`, `pipe_params`, `pipe_controls`, `pipe_tag`, `pipe_minimap`, `trans_param` and `deck_level`; `durationSec` eases `set_param`, `fx_param`, `trans_param`, `crossfade` and `meta_knob`; `move` aims at `pipe:<node>`; a chapter's `minimap` lights nodes at its start; `fx_param` warns when the slot's Metaknob owns the parameter. The synthetic cursor is larger, and the renderer warns when a chapter's last caption is not up for at least 5 s before the chapter ends. `FxSlotTaps` copies each rendered FX slot into a 384x216 texture, only while the diagram is up. The intro is the first chapter of `tours/overview.json`; plan in `.planning/pipeline-intro-plan.md` (removed; in git at 4fa7646).

### Transition Parameter Names (`default_transitions/*.fs`, `ui/ParametersTabs.kt`)
- **The eight stock transitions' parameters now have readable names** in the Edit view's transition rows ("Burn Spread" instead of "burnSpread", "RGB Split" instead of "rgbSplit"), as effect parameters already did: the rows now show an ISF input's `LABEL` when it has one. Behaviour, parameter paths and existing mappings are unchanged.

### User Guide: Live Video Input and Three FX Slots (`docs/user_guide/visual_sources.md`, `docs/user_guide/your_workspace.md`)
- **New "Live Video Input" section** on showing Spout, Syphon or PipeWire streams on a deck. The guide no longer describes four FX slots and a separate feedback loop: each deck has three slots, Feedback is an effect that can go in any of them, and the signal flow now includes Master FX and how BG shows through.

### Level Faders: Slider, Knob, MIDI and Modulation No Longer Fight (`rendering/Mixer.kt`, `macro/MacroEngine.kt`, `parameters/SoftTakeover.kt`, `ui/DeckControlPanel.kt`)
- **The deck-tile level faders (A, B, BG, PV) now behave like the crossfader.** Dragging a fader no longer snaps back when a Performance knob is bound to it: the knob follows the fader instead, and whichever moved last wins. A manual drag, wheel step or reset also mutes non-MIDI modulation on that fader and makes any MIDI/OSC mapping on it in Soft Takeover mode pick it up again instead of jumping.
- **The fader handle now marks the fader's own value** (what a drag sets); the filled bar still shows the live level after modulation, so the two can differ while a modulator is active. The wheel steps from the fader's own value, not the modulated one.
- Internal: `Mixer.setLevelByUser`; `MacroEngine.mirrorLevelFader` (linear, full-range bindings on `Mixer/level*`); the soft-takeover pickup rule is now one shared `SoftTakeover.caught`, used by MIDI, OSC and the FX Super Knob link. Tests in `LevelFaderMirrorTest`.

### Tour Renderer: FX, Transition, View and Overlay Actions (`tour/`, `scripts/render_tour.sh`)
- **The deterministic `--tour` renderer can now script FX chains, Super Knob/Metaknob, transitions, the crossfader, Library/Preferences/theme changes and knob drags**, draws a highlight ring on each target, can burn captions into the video, and writes chapter and caption JSON beside the video. `scripts/render_tour.sh` turns one script into the hero mp4/webm, poster, `.vtt`, chapter-tagged video and per-chapter silent loops. Developer tooling only; nothing changes in the app.
- Internal: new widget keys across the deck rows, FX cells, browser tabs and list rows, deck preview faders, the FX chain BYPASS switch and Preferences (`WidgetRegistry.note`); script format in `docs/developer/tour_renderer.md`; checked bit-identical with `scripts/tour_determinism_check.sh scripts/tour_phase3_test.json`. Each walkthrough video is its own script under `tours/` (`render_tour.sh --all` renders every one); the overview (about 5 minutes, six chapters) is `tours/overview.json`, and it loads sources by clicking them in the browser, raises BG with its preview fader and turns an FX chain on with its BYPASS switch, rather than doing these by script (new `fx_chain_enable` action for setup); the Modulation deep dive (`tours/modulation.json`) sets up an LFO, an audio modulator and a step pattern entirely through the Edit grid, using new `type`/`key`/`scroll` actions, `ox`/`oy` offsets for combo items and widget keys across the grid and modulator panels (every `ButtonChrome.button` is keyed by its label); first drafts of the other five deep dives are in `tours/` too (`fx_chains`, `mixing`, `library`, `hardware`, `output`), driven by new `rclick`, `fx_new` and `output_view` actions, `key` with letters, Space, Backspace and Ctrl/Shift (app shortcuts such as Q fire), `drag` onto a target or point (drag-and-drop loads), and keys for the focus-mode Wet slider, page arrows and effect name, the chain Save and menu buttons, the Transitions row's A/B, AUTO, fade time, picker and die, plus `btnid_<id>` for every `ButtonChrome.button` with an id (stable when its text changes); tour renders no longer read or write the broadcast and OSC preferences (the relay URL and token stayed visible in the Web Broadcast panel) and skip the no-MIDI-device warning; a script with a soundtrack now shows the AUD column; captions sit in an opaque box beside the control being shown, steps can be timed relative to each other, captions can point to other chapters, and the renderer warns about captions too short to read and targets that are not on screen. A draft mode (`--tour-draft`, or `render_tour.sh --draft`: 30 fps, half size, NVENC) renders the whole tour in about 2 minutes instead of over 6, plus the hours a VP9 encode took; WebM is now opt-in (`--webm`) (soundtrack placeholder generated by `scripts/make_tour_beat.sh`); tour mode now discards dirty-deck prompts so scripted loads are never blocked.

### No-MIDI Warning Readable Again (`ui/PopupManager.kt`)
- **The "No MIDI Devices Connected" popup, shown when you right-click a knob to learn MIDI with no controller plugged in, was squeezed into a column one word wide.** It now opens at a fixed readable width.

### Audio FFT Texture Now Live (`audio/SpectrumAnalyzer.kt`, `audio/AudioEngine.kt`)
- **The `audioFFT` / `iChannel0` spectrum row was always zero and now carries the live spectrum.** Row 0 had been fed from the beat tracker's FFT, which the live audio path never ran, so every shader reading it saw silence (the waveform row 1 was unaffected). No bundled source uses the row, so it went unnoticed; third-party Shadertoy-style ISF that read it now react to audio.
- **Contract:** 512 linear-frequency bins from 0 Hz to half the sample rate (bin spacing sampleRate/1024), Hann-windowed 1024-sample mono mix after input gain and channel routing. A full-scale sine reads 1.0; magnitude is mapped from -80 dB..0 dB onto 0..1. Attack is instant and release is a 0.08 s decay.
- **Cost:** about 19 microseconds per 512-frame block on the dev machine (one 1024-point FFT plus 512 logs), no allocation. Beat detection is untouched: it never sees this FFT.
- Internal: new `SpectrumAnalyzer` (double-buffered, written on the audio thread, read by `AudioTexture`); `AudioEngine.copyAudioTextureData` reads it and `resetForOfflineFeed` resets it, so tour renders stay bit-identical. The unused `BeatTrackerEngine.copyMagSpectrum` and its `magSpectrum` buffer were removed (beat results unchanged). Tests in `SpectrumAnalyzerTest`.

### Update Icon Instead of Popup (`ui/MenuBar.kt`, `ui/UIManager.kt`)
- **A new version no longer opens a popup at startup.** When the startup check finds one, a download icon appears in the menu bar; hover it for the current and latest version, click it for the same Download / Remind Later / Skip Version dialog as before. Skip Version hides the icon for that release.
- Internal: `UIManager` no longer calls `UpdatePromptModal.request`; `MenuBar` reads `UpdateChecker.lastResult`.

### Output Monitor Choice (`ui/OutputMonitors.kt`, `ui/MenuBar.kt`, `Main.kt`)
- **New Output → Output Monitor menu** picks which screen the secondary output window fills. **Automatic** keeps the old behaviour (the first monitor that is not primary); naming a monitor fixes setups where that guess is wrong, notably Wayland, where the output could jump to the laptop screen instead of the projector. The choice is saved by monitor name and the output reopens at once if it is already running.
- Internal: `outputMonitorName` in `AppPreferences` and `AppPreferencesStore`; `OutputMonitors` lists and resolves GLFW monitors.

### Eleven More Light Generators (`library/sources/{cyclic_ca,metaballs,wave_ripples,harmonograph,aurora_ribbons,isometric_voxels,halftone_matrix,kali_set,girih_stars,glitch_blocks,voronoi_cells}/`)
- **Eleven more generators for integrated graphics, on desktop and web.** **Cyclic CA** (self-organising spirals), **Metaballs**, **Wave Ripples** (interference of orbiting wave sources), **Harmonograph** (a glowing oscilloscope curve), **Aurora Ribbons**, **Isometric Voxels** (a Q*bert-style cube field), **Halftone Matrix** (dots, LED pixels and CMYK screens), **Kali Set** (an inversion-fold fractal), **Girih Stars** (Islamic strapwork), **Glitch Blocks** and **Voronoi Cells**. None carries the GPU-intensive triangle.
- **Costs on an Intel UHD at 1080p range from about 4 to 20 ms.** Aurora Ribbons and Halftone Matrix are the heaviest; lower their Quality first. Harmonograph now draws a longer, spiralling trail of several windings with finer segments (Quality 48 to 128), so the figure reads as a rosette instead of a single swoosh. It evaluates its curve once into a small lookup strip and skips segments far from each pixel, and Metaballs has smooth glossy shading with a cheaper default Quality. Cyclic CA needs a few seconds to form its spirals, and Glitch Blocks reshuffles its sequence when you change Glitch Rate.
- **Four macro knobs each** and a tooltip on every parameter.
- Internal: stock ids in `VisualSourceRegistry.DEFAULT_SOURCE_IDS`, curated knobs and `GeneratorDefaultsTest`; `Neighborhood`, `RatioPreset` and `Ribbons` added to the `BundledIsfRangesTest` selector allowlist; web manifest entries and `web/shaders/*.frag`; user guide, `rendering.md`, licence and clean-room ledger rows. Only some per-source notes exist in `.planning/light-sources-notes/`.

### Five Light Generators for Integrated Graphics (`library/sources/{quasicrystal,thin_film,tunnel_scenes,video_feedback,hyperbolic_tiling}/`, `rendering/VisualSourceRegistry.kt`, `rendering/SourceDocRegistry.kt`, `presets/GeneratorDefaults.kt`)
- **Five new generators that run comfortably on integrated graphics, on desktop and web.** **Quasicrystal** (5 to 8 interfering gratings in four styles and four palettes), **Thin Film** (oil-slick iridescence), **Tunnel Scenes** (a synthwave grid, a Truchet tunnel or an N-sided wormhole, with no ray marching), **Video Feedback** (a classic feedback loop of zoom, rotation, drift and seed shapes) and **Hyperbolic Tiling** (a Poincare-disk {P,Q} tiling with edge glow). They carry no GPU-intensive triangle; the absence of the badge is the signal.
- **Measured about 2 to 6 ms per frame at 1080p on an Intel UHD (Tiger Lake GT1), one deck, at the defaults.** Each has a Quality input for the rest. Video Feedback keeps a small persistent frame, so its cost is the same at any output size, and it is square, so a widescreen output shows about half of its height.
- **Four macro knobs each**: Quasicrystal (Freq, Sharp, Spin, Drift), Thin Film (Flow, Scale, Film, Turb), Tunnel Scenes (Speed, Twist, Glow, Sway), Video Feedback (Zoom, Rot, Hue, Decay), Hyperbolic Tiling (Speed, Drift, Edge, Glow). Every parameter has a tooltip.
- Internal: stock ids added to `VisualSourceRegistry.DEFAULT_SOURCE_IDS`; curated knobs in `GeneratorDefaults.CURATED_KNOBS` and `GeneratorDefaultsTest`; `SeedShape`, `P`, `Q` and `Outside` added to the `BundledIsfRangesTest` selector allowlist; web manifest entries and `web/shaders/*.frag`; user guide, `rendering.md`, licence and clean-room ledger rows.

### Nebula Volume and Three Simulation Generators Join the Stock Generators (`rendering/VisualSourceRegistry.kt`, `rendering/SourceDocRegistry.kt`, `presets/GeneratorDefaults.kt`, `library/sources/{nebula_volume,reaction_diffusion,fluid_ink,lenia}/`)
- **Four new generators, desktop only.** **Nebula Volume** (a ray-marched gas nebula with self-shadowing, a drifting inner light, a starfield and camera flight), **Reaction Diffusion** (Gray-Scott maze, worm, coral and spot patterns that grow and split), **Fluid Ink** (orbiting emitters stirring ink through an incompressible flow) and **Lenia** (a continuous cellular automaton of soft blobs, rings and stripes). They ship with the app, are restored if deleted, and are not part of the web player.
- **The three simulations run on fixed-size persistent grids** (512, 384 and 256 square), so they cost the same at any output size and measured under 2 ms at 1080p on an RTX A2000 Laptop GPU. They re-seed themselves when the grid is empty, for example after a resize, and each has a Reseed latch (Reaction Diffusion, Lenia). They advance a fixed number of steps per frame, so they run faster at higher frame rates. They carry no warning triangle.
- **Nebula Volume carries the GPU-intensive triangle.** The defaults take about 17 ms at 1080p on one deck; Quality, Lighting and Detail are the cost knobs, and the maximum of all three is very heavy (about 68 ms measured).
- **Lenia is a texture generator, not a creature simulator.** It does not reliably produce the gliding creatures of the published Lenia; treat it as living bubbles, rings and stripes.
- **Four macro knobs each**: Nebula Volume (Density, Cover, Turb, Speed), Reaction Diffusion (Regime, Diffuse, Speed, Relief), Fluid Ink (Force, Swirl, Turb, Fade), Lenia (Center, Width, Radius, Speed). Every parameter has a tooltip.
- Internal: stock ids added to `VisualSourceRegistry.DEFAULT_SOURCE_IDS`; curated knobs in `GeneratorDefaults.CURATED_KNOBS` and `GeneratorDefaultsTest`; `nebula_volume` added to the `StockGpuCostAuditTest` heavy allowlist (`LSD_COST` 3) and to `Source3DModeTest`; the sims are `LSD_COST` 2. These are the first stock generators using `PASSES` (persistent `FLOAT` targets, one target per sub-step). No `web/sync_manifest.json` entry. Written from the published equations (rows in `docs/developer/clean_room_provenance.md` and `docs/licenses/SHADERS_LICENSE.md`); details in `docs/developer/rendering.md`; per-source notes in `.planning/heavy-sources-notes/`.

### Escape Time Generator (`library/sources/escape_time/`)
- **New 2D generator, desktop only.** **Escape Time** draws high-iteration Julia, Burning Ship Julia, relaxed Newton (three cubic roots) and Mandelbrot fractals with smooth colouring, orbit-trap glow, a fractional power and a Julia constant that orbits on its own (Morph Speed).
- **Detail** scales the iteration cap and, above 0.75, turns on 2x2 antialiasing. It has its own Zoom (up to 3000x; fp32 goes blocky beyond that), Center X/Y and Rotation, and four colour modes. It carries the GPU-intensive triangle in the browser, though at the defaults it measured under 1.5 ms at 1080p on an RTX A2000 Laptop GPU.
- Internal: stock id `escape_time` added to `VisualSourceRegistry.DEFAULT_SOURCE_IDS`, curated knobs, tooltips (`SourceDocRegistry`), `FractalType` added to the `BundledIsfRangesTest` selector allowlist, heavy-tag audit, user guide, `rendering.md`, licence and clean-room rows.

### Five Heavy Raymarched Fractals Join the Stock Generators (`rendering/VisualSourceRegistry.kt`, `rendering/SourceDocRegistry.kt`, `presets/GeneratorDefaults.kt`, `library/sources/{mandelbox,kifs,mandelbulb,pseudo_kleinian,apollonian}/`)
- **Five new generators, desktop only.** **Mandelbox** (box fold, sphere fold and a scale that can go negative, with a camera gliding in and out), **KIFS** (kaleidoscopic folds: Menger, Sierpinski, octahedral and mixed, with twist, morph and an endless self-similar zoom), **Mandelbulb** (animatable power, a Julia blend and a slow power swing), **Pseudo Kleinian** (a periodic mirror fold plus sphere inversion, flown through) and **Apollonian** (a sphere gasket, flown through). They ship with the app, are restored if deleted, and are not part of the web player.
- **Each has a Quality knob** that scales ray-march steps, fold iterations and ambient-occlusion taps together, plus a Color Mode selector and a signed Flight Speed (negative reverses). The defaults are tuned for headroom: measured on an RTX A2000 Laptop GPU at 1080p, the defaults take roughly 5 to 11 ms per frame on one deck (Mandelbox 7.7, KIFS 4.8, Mandelbulb 5.2, Pseudo Kleinian about 11, Apollonian about 8.7). Raising Quality, or zooming in close, costs more. Two heavy decks plus a crossfade is the case to watch.
- **They carry the GPU-intensive warning triangle** in the browser, like Icosa H3, Gyroid Hyperspace and Hyper-Slice. Expect them to run slowly on integrated graphics; lower Quality first.
- **Four macro knobs each**, ready to play: Mandelbox (Scale, Fold, Radius, Speed), KIFS (Type, Scale, Twist, Morph), Mandelbulb (Power, Swing, Julia, Speed), Pseudo Kleinian (Slab, Invert, Core, Speed), Apollonian (Cell, Invert, Twist, Speed). Every parameter has a tooltip.
- Internal: stock ids added to `VisualSourceRegistry.DEFAULT_SOURCE_IDS`; curated knobs in `GeneratorDefaults.CURATED_KNOBS` and `GeneratorDefaultsTest`; heavy allowlist in `StockGpuCostAuditTest`; `Source3DModeTest` expects them 3D. Each shader is `LSD_COST` 3, GLSL 3.30 only, with no `web/sync_manifest.json` entry (nothing in `WebSyncTest` or `checkWebSync` covers them). Written from the defining mathematics (rows in `docs/developer/clean_room_provenance.md` and `docs/licenses/SHADERS_LICENSE.md`); loop caps and timings in `docs/developer/rendering.md`; per-source notes in `.planning/heavy-sources-notes/`.

### Heavy Shaders Get a GPU-Cost Warning in the Browser (`rendering/isf/ISFModels.kt`, `ui/browser/PresetListPanel.kt`, `ui/browser/FXBrowserPanel.kt`)
- **A warning triangle marks GPU-intensive stock shaders.** Generators and effects whose author declared them heavy show a butter-coloured triangle at the right edge of their browser row, and the tooltip says "GPU-intensive: may run slowly on integrated graphics." Nothing is hidden or blocked; the badge only tells you what to expect. The raymarchers Icosa H3, Hyper Slice and Gyroid Hyperspace are tagged heavy.
- **New optional ISF header key `LSD_COST`** (1 light, 2 medium, 3 heavy). Other ISF hosts ignore it, so shaders stay portable. Only 3 shows a badge; values outside 0-3 are clamped. Your own shaders in the stock folders can use it too.
- Internal: `ISFHeader.LSD_COST` / `gpuCost`, `AssetItem.gpuCost`, `PresetListPanel.drawCostBadge`. Tagged in `library/sources/` and its `default_sources` copy. Transition rows and saved presets do not badge yet. Test: `StockGpuCostAuditTest`.

### FX Metaknob Links and Focus Knobs Get a Real Editor (`ui/FxMetaBindingEditor.kt`, `ui/FxMetaEdit.kt`, `ui/BindingEditorParts.kt`, `rendering/isf/FxMetaBinding.kt`, `rendering/isf/ISFFilter.kt`)
- **Edit what an effect's Metaknob drives, the same way you edit a source row's macro targets.** In the Edit view, select a slot's Metaknob: the row strip shows one chip per linked parameter, **Add Target** (a menu of the parameters not linked yet, plus Dry/Wet) and the selected link's editor line: enable, link mode, response curve, step count, range bar, Min/Max and delete. The Edit bay shows the same editor for every link in a collapsible **Metaknob links** block under each slot header. Before, the only control was a right-click menu with link mode and invert.
- **All five response curves.** Metaknob links now offer Linear, Exponential, Logarithmic, S-Curve and Step (with a step count), the same as macro targets, and use the same math. Existing links behave exactly as before.
- **Choose which parameters sit on the focus knobs.** A collapsible **Knobs** block under each slot header lists the parameters in focus-mode knob order (knobs 2-4, three per page). Move them up or down, take them off the knobs, bring them back, or reset to the effect's own order. The order is saved with the slot and chain, and with **Save as Default**. A parameter the Metaknob drives shows a lock: its knob does nothing while the link is enabled. Without a custom order nothing changes (the effect's own order, minus what the Metaknob drives).
- **Fixed: focus knobs could go stale after changing a link.** The Metaknob Link menu, the link buttons, *Replace all links with...* (formerly *Retarget Metaknob*) and *Reset to Factory Default* changed the links without updating knobs 2-4 or the page count, and their undo did not restore the links. They now update the knobs at once and Ctrl+Z puts the links (and the knob order) back. Dragging a range handle is one undo step.
- Internal: `FxMetaEdit` is the single entry point for editing a slot's links and knob order (mutate, push a restore, re-sync `FxMacroSync` only when `focusParameters` changed). `FxMetaBinding` gained `stepCount` and delegates its transfer math to `MacroCurve`; `FXSlotDto.knobLayout` and `FxDefaultDto.knobLayout` are optional, so older presets load unchanged.

### Fractal Flame Generator With an Evolving Garden (experimental) (`rendering/FlameSource.kt`, `FlameEngine.kt`, `FlameGenome.kt`, `FlameSampler.kt`, `presets/Garden.kt`)
- **New generator, Fractal Flame.** Millions of points iterate through up to six transforms with 98 variations (the paper's 49, 46 more, hemisphere and plusrecip, from exp, log and the trigonometric and hyperbolic family to wedge, curve, bipolar and flux) and are drawn as feathered, glowing filaments. Everything is a parameter, so modulators, macros and MIDI/OSC learn work on every xform, affine and variation. The Edit row's SRC sub-tab has tabs for Look, Mods, each xform and the final xform; the default macro knobs are Zoom, Spin, Warp and Breathe, and Spin, Breathe, Warp and Drift move every xform at once. Math follows Draves & Reckase, "The Fractal Flame Algorithm" (clean-room, credited in the licenses page). Experimental: not in the stock generator set yet.
- **Evolving looks.** The deck's die makes a brand-new random flame and frames the camera on it; blank, exploded, collapsed or fog-like candidates are rejected and re-rolled automatically. A new **R / M / P / B** button beside the die picks how the next morph target is chosen: Random, Mutate (default, strength = the `Mutation` parameter), Pool (a kept offspring) or Breed (a cross of two kept offspring, then mutated). It applies to the die and to the deck's Rand morph and is saved with the preset when not the default. Variation ids cross-fade during a morph instead of sweeping through every shape in between.
- **Keep, Skip and the Garden.** The star at the end of the flame editor's tab strip keeps what is playing as an offspring preset in `library/presets/garden/` (tagged `garden`, `gen:N`, `parent:<name>`, with a preview image shown in the browser tooltip). **Skip** discards the target the morph is heading to and picks another. Drifting flames now carry their own framing: Zoom and centre morph along with the genome, and the ZOOM knob drives a new **Magnify** multiplier instead. Keep saves the nearer morph end rather than a mid-morph blend, and Pool/Breed favour newer offspring and starred presets. The default macro knobs are now ZOOM, SPIN, WARP and EVOLVE (Mutation); Breathe moved off its knob. **Breaking:** every flame control is now stored and shown normalised (0-100, -100-100, angles -180-180; zoom-like controls have 50 = unchanged), so flame presets saved before this change, including Garden offspring and imported flames, load with different values and should be re-imported or re-made.
- **Holds its frame rate.** A new preference, *Flame GPU Budget (ms)* (General, default 3 ms per flame deck, 0 = off), lowers the point count when a deck runs over budget and restores it when there is room, keeping brightness unchanged. Fewer points no longer dim the picture. **Flame Quality** (Low / Medium / High, General) replaces the per-flame `Points`, `Passes` and `Kernel` parameters: it is a per-machine setting, not stored in presets, and brightness is kept across tiers (saved values for the old parameters are ignored).
- **Flames are transparent where they are black.** The tone-map pass now writes premultiplied alpha that follows the brightest channel, so the BG deck (and anything under a flame deck) shows through the dark areas instead of being covered by an opaque black frame.
- **The Garden starts stocked.** About 150 curated Fractal Flame presets (with thumbnails) are installed into `library/presets/garden/curated` on first run, so Pool and Breed have material from the first launch. *Restore Factory Presets* re-adds any you delete; your own files are never overwritten.
- **Import `.flame` files.** The Sources browser's `...` menu has *Import Flame...*: pick a flame genome you own (a file with one or several flames) and each becomes a Fractal Flame preset in `library/presets/imported-flames/`. Xform weights, colours, affines (pre and post), final xform, up to four variations per xform (including `pre_blur`, which acts on the point before the others) with their parameters, and the camera (zoom, centre, rotation) carry over. What cannot is listed in the preset's notes and the log: variations the generator does not have (it now reads `inversion` as spherical and `linear3D`/`spherical3D` as their flat twins, with a note), extra variations or xforms beyond three and six, values outside the parameter ranges (clamped), the tone settings, 3D camera. The flame's 256-colour palette is kept and saved inside the preset (optional `DeckPresetDto.palette`), so presets stay portable and the `Palette` parameter shifts it. Flames from other programs have the image's y axis pointing down, so imports set the new **FlipY** camera parameter (also in the Look tab's camera section; it is the camera mirrored, not a mirrored genome). The reading of the affine coefficients and of the camera rotation was checked against reference renders of two flames. To make room for flames found in the wild, parameter ranges grew: translations to +-10, scales and shears to +-4, variation weights -4..4 (negative allowed), camera zoom 0.01-32, camera centre +-16, Julia-N/Julia-Scope power -20..20, and larger Blob waves, N-gon sides and Pie slices. A new **Softness** look parameter (point size, 1-10, default 3) smooths sparse flames, and imports set it from the original's smoothing filter. A new **Smooth** look parameter (0-1, default 0) is a density-estimation blur: sparse regions blur towards a coarser version of the image while dense ones stay sharp; imports start at 0.5. Imports start with Decay 0.85 and Toe 0 to fill in with far fewer points than the originals used. Mutate keeps its old jitter size and never shrinks an imported flame's larger scales.
- Not yet: palette import, the web player version, a thumbnail grid in the browser.
- Internal: see `docs/developer/flame_source.md`. New: `FlameProbe`/`FlameQuality` (quality gate on a hidden state texture), `FlameSampler.mutate/random/breed` (pure), `FlameGovernor`, `SamplerStrategy` on `DeckMorphController` with `GenomeMorph.sampleMorphTarget(..., strategy, fresh)` and `vetoTarget()`, `DeckMorphSnapshot.origin` (lineage), `Garden`/`GardenThumbnails`, `FlameImporter` (pure parser/mapper) and `FlameImportOps`, optional `DeckPresetDto.samplerStrategy`, `AppPreferences.flameBudgetMs`. Tests: `FlameQualityTest`, `FlameSamplerTest`, `FlameGovernorTest`, `GardenTest`, `FlameProbeTest` (GL, run under xvfb).

### Web TV Gets a `web-*` Preset Pack That Reacts to the Beat and the Bass (`web/presets/`, `web/fxchains/`, `scripts/gen_web_presets.py`)
- **Ten new audio-reactive presets and five new FX chains for the web TV.** Presets pulse on the beat or on multiples of it (every beat, every half beat, every 2, 4 or 16 beats), swell on kick drums, follow the mids and hats, and, in some, a feature appears only when the bass is loud (Mandala's fourth arm, a spiral's twist, an icosahedron's spikes). All eight web sources are used. The five new chains (`web-kaleido`, `web-bloom`, `web-glitch`, `web-punch`, `web-drop-strobe`) react too (bloom swells with bass, glitch on hats and bass hits, radial blur on kicks, strobe on bass drops).
- **Every preset runs through a rotating FX chain**, so the same preset looks different from one visit to the next. The foreground playlist now lists 48 presets, the background playlist 9, and `settings.json` rotates 11 `web-*` chains. The seven older web presets were renamed with a `web-` prefix.
- **Batch 2 adds a second, deliberately different look for each source**: a solid spiky crystal, a glassy prism, thick-walled gyroid caves, round-plate cymatics rings, a dense twelve-fold celestial flower, slow lava, a fine spiral galaxy, a sparse spark spiral, and two more mandalas. Two new FX chains, `web-tunnel` and `web-vortex`, join the rotation. `web/checks/render_check.mjs` now also fails near-black or washed-out presets and writes a contact sheet of every preset frame (needs ImageMagick).
- **Batch 3 sorts presets by energy**: four `ambient` presets (slow cymatics, nebula, tides and crystal; only slow LFOs and loudness, so they sit in the background playlist), three `groove` presets (beat, mids and bass) and three `hard` presets (kicks, hats, two-beat jumps and bass-gated features). The reactivity test now fails an `ambient` preset that uses kick/hat flux or an LFO faster than 8 beats.
- **Batch 4 gives presets a single musical role**: two driven only by hi-hats, three only by the mids, three that build up over an eight-bar phrase and land a bass-gated drop (with a matching `web-build-drop` FX chain), and two driven only by kick drums. The reactivity test checks the new `build` and `hat` tags.
- **Batch 5 completes the pack at 57 `web-*` presets** (6 each of celestial, cymatics, fluid and gyroid, 7 icosa, 8 hyper-slice, 9 spiral, 9 mandala): four gyroid, three icosa and three hyper-slice presets, plus ten presets pinned to a signature FX chain (`preset | chain` in the playlist), such as the build-up presets with `web-build-drop`. The render check honours those pins, and its timeout was raised for the larger pack.
- Presets are ordinary desktop `.lsd` files. Copy one to `library/presets/` on the desktop and it plays there too (if it only uses sources the web has).
- Internal: `scripts/gen_web_presets.py` writes the files from short definitions (beat LFO, kick/bass/mid/high followers and gates), and documents how modulators behave. `web/tools/reactivity.test.mjs` runs every preset and chain through the evaluator while sweeping a synthetic beat position and bass, kick, mid and hat levels, and fails if a preset's `tags` (`beat`, `bar`, `bass`, `kick`, `mid`, `high`, `amp`, `bass-gated`) are not backed by a parameter that moves, or if a bass gate would dip below its base at silence. `render_check.mjs` renders every preset through a different chain.

### Web Autopilot Runs Desktop-Format Presets, FX Chains and Transitions (`web/preset.js`, `web/mandala.js`, `scripts/sync_web.py`)
- **A preset is now the same file on the desktop and the web.** The web TV's autopilot loads real `.lsd` presets (with modulators, ranges and randomised bases), `.lsdfxchain` FX chains and `.lsdtrans` transitions. A preset written for one runs on the other, and modulated parameters (beat LFOs, audio, sequencers) behave the same. The desktop's 16 FX chains and 8 transition presets now ship with the web TV, and a playlist line can pin an FX chain to a preset (`my-preset | my-chain`); `settings.json` lists the transitions the autopilot rotates through.
- **Mandala presets work on the web.** Lobes and Recipe Select pick from the same 296-recipe table as the desktop, so a Mandala preset looks the same in both places. Before, the web only understood raw arm and frequency numbers.
- Internal: `sync_web.py --apply` copies `defaults/fx_chains` and `defaults/transitions` into `web/content/`, generates `web/mandala_recipes.json` from `MandalaLibrary.kt`, and lists everything in `web/catalog.json` (`fxChains`, `transitionPresets`; web-authored chains live in `web/fxchains/`, named `web-*`). `Mandala.pickRecipe`/`hueSweepCycles` are now plain functions shared with the render loop; `WebMandalaVectorsTest` writes `web/tools/mandala_vectors.json` and fails when it or the recipe table is stale (regenerate with `UPDATE_WEB_VECTORS=1 ./gradlew test --tests '*WebMandalaVectorsTest*'`). `node --test web/tools/mandala.test.mjs web/tools/content.test.mjs` replays the vectors and validates every web preset, FX chain and transition against the shader headers (`web/tools/validate_content.mjs`, also for preset authoring). The check found nine parameter names in the desktop's own shipped FX chains that their shaders no longer have (for example `exposure` on `color_levels`); both desktop and web ignore them.
- Old web-only preset files were converted to the desktop format and their feedback moved into `web-trails*` FX chains.

### Web Beat Clock and Audio Signals Match the Desktop (`web/beatclock.js`, `web/dsp.js`, `web/autopilot.js`, `web/renderer.js`)
- **During a live broadcast the web's beat phase now follows the desktop smoothly.** The browser coasts on its own beat clock and blends in each clock message from the desktop instead of jumping to it, so network jitter no longer shows as stutter in beat-synced motion, and the phase never steps backward by a small amount (the same guard the desktop uses). A real jump (a tap-tempo correction, a seek) still snaps.
- **Standalone, tempo changes no longer jump the phase.** The web's own tempo estimate is integrated into a running beat count; before, the beat position was `bpm x time`, so every tempo update rescaled the whole history.
- **Real per-band flux.** `audio_flux_amp/bass/mid/high` are now computed like the desktop (half-wave rectified growth of each band's level, the amp flux a weighted sum of the bands) instead of all standing in for one bass-only trigger. `audio_amp/bass/mid/high` use the desktop's fixed scaling (level / 0.25) in place of the old peak-following normalisation, and the bands use the desktop's crossovers (bass up to 150 Hz, mid around 1 kHz, high from 5 kHz), so a preset's audio depths mean the same on both. The web's levels will look lower on quiet streams than before, as the desktop's do.
- Internal: `BeatFlywheel` (`web/beatclock.js`) ports `CVRegistry.getSynchronizedTotalBeats` and adds anchor blending; `dsp.js` exports a pure `bandSignals()`; `cvState.trigger_onset`, `beatPhase` and `beatSine` are gone (`beatSine` is derived from the beat count in the renderer). Tests: `node --test web/tools/*.test.mjs`.

### Web Broadcast Carries FX Chains, Transitions and the Beat Clock (`broadcast/WebPresetSerializer.kt`, `server/state.js`, `web/autopilot.js`)
- **A live broadcast now shows what the desktop shows on the web TV.** The stream carries each deck's source parameters under their exact names, view zoom and roll, global alpha, the three FX slots (filter, wet amount, parameters) and chain wet, the master FX chain, the transition and its parameters, the A/B/BG levels, and Mandala's recipe. Before, the web saw only a few renamed source parameters and the crossfader.
- **The web follows the desktop's beat.** Every message carries the beat count and tempo, so beat-synced modulation on the web is locked to the desktop instead of free-running.
- **Viewers who join mid-broadcast now get the current state**, not the state at the last full snapshot. The relay keeps a merged copy and hands it to late joiners with the beat clock advanced.
- **Not compatible with old web clients.** The wire format is now version 2; a browser still on the old page ignores the stream until it reloads, and the relay must be redeployed with the web client.
- Internal: `PROTOCOL_VERSION = 2` in `WebPresetSerializer`; FX slots are objects keyed `"0".."2"` so deltas can address a single parameter; an empty delta every second is a clock heartbeat. `Mandala.uniformSnapshot()` gives the shader-ready Mandala uniforms. Tests: `WebPresetSerializerTest`, and `cd server && npm test` for the relay state (`state.js` is split out of `server.js` so it needs no sockets). `node web/checks/render_check.mjs` replays wire messages through the real client handler.

### Web Client Repaired and Rebuilt on ISF (`web/isf.js`, `web/graph.js`, `web/renderer.js`, `scripts/sync_web.py`)
- **The web TV works again and now renders what the desktop renders.** It had been left behind by the move to ISF shaders and could not start. Every ISF source (including `dynamic_spiral`, `icosa_h3`, `hyper_slice`, `gyroid_hyperspace`, `chladni_cymatics`, `celestial_engine`, `domain_warp_fluid`), all 27 FX filters and all 8 transitions from the desktop library now compile and run in the browser, including multi-pass and persistent-buffer filters (bloom, fluid smear, feedback). Each deck has the desktop's three-slot FX chain with per-slot and chain dry/wet, the A/B crossfade uses the desktop transition shaders, and the master bus has its own FX chain. Mandala keeps its own renderer.
- **Built-in feedback is now the `feedback` FX filter**, as on the desktop, so web presets carry feedback as an FX slot instead of a separate feedback block. The bundled web presets were converted and use the new parameter names and 0..1 ranges.
- Internal: `scripts/sync_web.py` now also syncs `default_filters` and `default_transitions` into `web/shaders/fx` and `web/shaders/transitions`, drops uniform initialisers (illegal in GLSL ES 3.00), and generates `web/catalog.json`, which the client fetches to find sources, filters and transitions (assets compile on first use). `web/isf.js` ports the desktop ISF wrapper and multi-pass runner; `web/graph.js` is the deck/FX/transition/master pipeline. `3d_elevation.fs` compared an int input to a float, which ES rejects; it now compares to `1`.
- Internal: `node web/checks/shader_check.mjs` compiles every catalog shader in headless Firefox, and `node web/checks/render_check.mjs` renders every source, filter, transition and bundled preset, failing on blank frames, console errors or GL errors (PNGs go to `/tmp/lsd-render-check`). Both need only `firefox` and `node`. Live-broadcast state from the desktop does not yet carry FX or transitions (next phase).

### Web Evaluator Matches the Desktop (`web/evaluator.js`, `web/tools/evaluator.test.mjs`, `WebEvaluatorVectorsTest.kt`)
- **Modulated web parameters now come out the same as on the desktop.** The web evaluator is a port of `ModulatableParameter.evaluate()` rather than its own approximation: ADD scales by the parameter's range, a bipolar source on a unipolar parameter is remapped to 0..1, `depth` and `dcOffset` apply per modulator, the result is clamped to the range and snapped to the steps of a stepped input, and MUL and SCALE behave as on the desktop. LFOs use the desktop shape (slope, morph, hold, the SQUARE duty), RANDOM waveforms draw the same values as the desktop for the same modulator, the step sequencer holds and glides identically, and audio sources honour the envelope follower (attack and decay). A parameter set to an explicit 0 stays 0.
- **What the web no longer accepts**: the web-only operators (SUB, MIN, MAX, OVERRIDE), the SAW waveform and the `amp`/`bass`/`onset` aliases, none of which the desktop can load. A modulator the web cannot interpret is skipped instead of breaking the frame. `midi_cc_*` sources are skipped (no MIDI on the web), and `audio_flux_*` still follows the bass onset until the web gets per-band flux.
- Internal: `web/tools/evaluator_vectors.json` holds golden results generated from the real desktop evaluator by `WebEvaluatorVectorsTest`, which fails when the file is stale (regenerate with `UPDATE_WEB_VECTORS=1 ./gradlew test --tests '*WebEvaluatorVectorsTest*'`). `node --test web/tools/evaluator.test.mjs` replays them against `web/evaluator.js` (no npm needed). `evaluateParameter(param, ctx, spec)` takes the per-frame context from `makeEvalContext()` and the clamp range and steps from `paramSpec(isfInput)`; `resolveBase` resolves `randomizeBase` at load.

### Page Tabs Close Edit (`ui/ParametersState.kt`, `ui/MenuBar.kt`, `ui/PerformSurface.kt`)
- **Clicking a Perform page tab now closes Edit and the Pair view**, then shows that page. Before, the tab changed but the Edit bay stayed open over the rows you asked for. Clicking the tab of the page you are already on closes Edit too, so the whole tab is a big "back to the rows" target. A Twister bank change (or any controller command that selects a page) does the same. A module held open by an active Learn stays open.
- Internal: `ParametersState.leaveEditForPageChange()` (collapse every rack module, then `leavePair()`); the tab click and `PerformSurface.showPage` call it before setting `performancePageId`.

### Twister Clock Knob: Beat Pulse, Tempo Ring, Push to Tap (`ui/ClockKnob.kt`, `ui/PerformSurface.kt`, `control/KnobCommands.kt`, `control/KnobSurface.kt`)
- **The first knob of the Clock & Global row (MIXER page, knob 13) is now the clock knob.** Its **LED pulses in time with the beat**: a dim plum at rest, a short flash of light plum on beats 2-4 and an orange flash on beat 1 of the bar, so you can find the bar line at a glance. Its **ring shows the tempo** across the beat tracker's BPM search range (Preferences > Tempo & Sync), so it moves when you tap or the tracker retunes. **Pushing the knob taps tempo** (on the press, not the release, so the tap lands when you push); turning it does nothing, since the BPM is deliberately not a knob. The pulse follows whichever clock is running (manual, audio or Ableton Link) and only shows while the MIXER page is up.
- On the stock firmware, which has one hue per knob, the pulse is the ring brightness instead of a second colour. While the Twister is browsing the Library or a picker, the knob does its browse job instead.
- Internal: `ClockKnobFeed` turns the beat phase, BPM and search range into a `KnobLight`; `PerformPages.resolveInto` returns the Clock knob's index (first knob of the `global` row). `KnobSurface.pressDown(knob)` lets a knob act on switch-down; `KnobCommands` then ignores that press's release. Colours are shared constants, so a frame allocates nothing, and `ControllerFeedback` sends only the few colour changes per beat.

### Twister XT Firmware: Native Mode with Ring Styles and RGB LEDs (`control/NativeMode.kt`, `control/ControllerFeedback.kt`, `control/ControllerManager.kt`, `midi/MidiOutputPorts.kt`, `resources/controllers/midi-fighter-twister-xt.json`)
- **New optional profile, "Midi Fighter Twister (XT firmware, native mode)"**, for a Twister flashed with the custom XT firmware. The app switches the device into native mode while it runs: **each ring follows its parameter** (a bar, a bar with a centre detent for -100..100 parameters, a dot for endless and stepped ones, updating live as pages, effects and sources change) and **the switch LEDs show the true row colour** instead of the nearest of 126 hues. There are no hardware banks: the bank-step button (right-top, Shift + right-top for back) walks the Perform pages, and the other side buttons keep their stock jobs.
- **Opt-in, and the stock profile is unchanged.** Both profiles fit the same device name, so in **Preferences → MIDI Controls → Controller Profiles** a **Use profile** selector appears for a device that more than one profile fits; the choice is remembered per device and applies immediately. Automatic matching still picks the stock profile.
- **The device is released when the app lets go of it**: on quit, unplug and profile change the app turns every switch LED black and returns the Twister to normal. After a crash the Twister stays in native mode until it is replugged. Native mode has no ring brightness, so the live send knobs in the Library and Pair view leave the ring off and the switch LED shows the target colour.
- Internal: `NativeSysex` builds the SysEx messages (one setting per message; the firmware misreads several in one); `MidiSink.sendSysex` and an ordered, never-coalesced SysEx FIFO in `CcQueue` are drained before control changes, and `DeviceSink.close` flushes them. Profiles gain `output.native` (SysEx header and a ring style per `MeterType`, editable in the JSON) and `banks.virtual` (the app's pages stand in for hardware banks); both are validated. `ControllerFeedback` sends the ring style and RGB colour only when they change, before the ring position. `KnobSurface.currentPageId` lets a virtual-bank profile step pages from the page on screen. The profile choice is `controllerProfileChoices` (device name without its `[hw:...]` suffix to profile id); `ControllerProfileStore.matchFor` honours it and `candidatesFor` lists the options.

### Source Knobs Control the Video After a Source Switch (`presets/GeneratorDefaults.kt`, `rendering/DynamicVisualSource.kt`, `rendering/VisualSourceRegistry.kt`)
- **The four default knobs of a generator now drive it.** The default bindings pointed at a parameter path no parameter had (`Deck A/Speed` instead of `Deck A/<source name>/Speed`), so after loading or switching a source the knobs and rings moved but the picture did not, and bipolar parameters showed as unipolar on the knob. Both are fixed for newly loaded sources. A preset or session saved with the old binding paths keeps the dead knobs until you re-save the generator default or rebind the knob.
- **Custom (meta.json) source parameters with a negative minimum are now bipolar** unless the file says otherwise; before, a missing `type` meant unipolar.
- Internal: `GeneratorDefaults.deckParamId` builds `Deck/<displayName>/<param>`; `ParamMeta.type` is nullable and `ParamMeta.meterType()` falls back to `ModulatableParameter.defaultMeter`.

### Angles Read as Degrees Everywhere (`ui/ValueFormat.kt`, `parameters/ModulatableParameter.kt`, `ui/FxParamCell.kt`)
- **A -3.142..3.142 range now reads as -180..180** on knob faces, macro binding readouts and range fields, the Min and Max fields of the binding editor, and the effect parameter cell (for example RGB Split's Angle). Typing a value uses degrees too. The ranges the app treats as an angle now cover any author's rounding of pi from 3.1 to 3.2 (3.14, 3.141, 3.142 and so on); the shader still receives radians.
- Internal: `ValueFormat.scaleFor(min, max)` returns `ValueFormat.DEGREES` for `ModulatableParameter.isPiRange`; code that converts angles itself still uses the three-argument form.

### Stepped Parameters Snap to Their Choices (`parameters/ModulatableParameter.kt`, `rendering/isf/*`, `ui/DiscreteTicks.kt`, `ui/ParametersRenderer.kt`, `ui/MacroKnobWidget.kt`, `library/sources/*`, `default_filters/*`)
- **Mode, palette and count parameters now snap to real choices.** A knob, LFO, audio source, macro, MIDI or OSC move used to sweep these continuously while the shader saw the value rounded down (so 0.99 read as 0). They now land exactly on a choice, and rounding is to the nearest one. This covers the 3D mode and blend mode, the transition curve and tint modes, and about 25 mode, palette and count inputs across the stock effects and sources (Kaleidoscope segments, Polar Tunnel symmetry, Retro CRT scanlines, Dynamic Spiral max points, and so on). Saved values load unchanged and snap when used.
- **Stepped knobs show their choices**: one tick per choice around the ring (none above 16), and the focus-mode value shows the choice's name where it has one. Hovering the value says how many choices there are. The Max Points tooltip no longer claims it cannot be modulated; it can, and it snaps.
- **The VAL panel gives every stepped parameter a choice list** (for example the 3D mode, a palette or a blend mode), showing the choice names where the effect defines them, instead of a plain slider. The live value and the starting value read as the choice name or number too. Parameters with more than 16 choices (scanline count, Max Points) keep their slider.
- Internal: `ModulatableParameter` gains `steps`/`labels` and snaps in `evaluate()` (`baseValue` stays continuous). ISF `long`/`int`/`bool` inputs fill them from `VALUES`/`LABELS`; a new optional `"STEP"` header key marks a `float` input as discrete (see `docs/developer/rendering.md`). `ISFVisualSource.createParameters` now honours `VALUES`, `MIN`/`MAX` and an integer default for `long` inputs, and integer uniforms are rounded, not truncated. `MeterType.DISCRETE` is split from ENDLESS (bounded sweep plus ticks). The dead `Background/Style` branch in `ValueParamSection` is removed, and the hard-coded `mode3D` combo (`MODE_3D_LABELS`) is replaced by a generic chooser built from `DiscreteTicks.choices`. `web/shaders` re-synced for the annotated sources. `StockDiscreteInputsAuditTest` checks every stepped stock input.

### Twister: One Profile, Ready-Made Utility Settings (`resources/controllers/midi-fighter-twister.json`, `midi-fighter-twister.mfs`, `control/ControllerProfileStore.kt`)
- **The Twister now has a single built-in profile, the former six-button one**: the app steps the banks (right-top, Shift + right-top for back), right-middle opens the Library (Shift + right-middle: on the FX tab), left-middle toggles Chain Link (Shift + left-middle taps tempo), left-top goes back (Shift + left-top toggles Edit mode), and right-bottom opens the row picker (Shift + right-bottom toggles Pair view). All six side buttons are `CC Hold`. The firmware-bank "standard" profile and the separate `midi-fighter-twister-6btn` id are gone; a user profile copied from `-6btn` keeps working under its own name.
- **Knob 16's ring tracks the browse cursor**: in the Pair view and the Library it shows the cursor's position in its list instead of sitting at 50% (full when there is no cursor yet). Internal: `NavSurface.browsePosition`, `LibraryNavigation.cursorPosition`, `BrowserPane.treeIndex`.
- **Live send knobs light their whole ring at half brightness**: while the Library or Pair view can send the highlighted item, knobs 9-13 show a full ring in the target's colour at 50% brightness (ring brightness is sent on channel 6, 65-95, so any ring style shows it as a full ring only if the Utility makes it a bar). Internal: `KnobFeedbackDef.indicatorChannel` / `indicatorBrightnessMin/Max`, `KnobLight.ringBrightness`; the Twister profile sets `indicatorChannel` 5 (0-based) and every ring now gets one extra brightness message.
- **New `midi-fighter-twister.mfs`**, saved from **Preferences → MIDI Controls → Controller Profiles → Save Utility Settings...** (the folder is remembered; **Open Folder** shows it): load it in the Midi Fighter Utility to set every encoder to relative, every button to `CC Hold` and every LED to black in both states. This also fixes unused knobs glowing the factory blue while browsing or editing.
- Internal: profiles gain an optional `utilityFile`, read by `ControllerProfileStore.utilityFileBytes`; the folder is the `utilitySettingsDirectory` preference. `ControllerProfileStore.BUILT_IN_NAMES` has one entry; the runtime and profile tests use it for the side-button layout (six CCs per bank).

### Browser Lists Glide to the Selection (`ui/SmoothScroll.kt`, `ui/browser/*`)
- **Stepping through a browser list (knob 16, arrow keys) now eases the list toward the selected row** instead of snapping, which is easier on the eyes. A selection far outside the view (a list that has just opened) still jumps straight there.
- Internal: the `setScrollHereY` calls in the browser panels are replaced by `SmoothScroll.follow`, called every frame for the selected row.

### Focus Knobs Skip the Parameter the Metaknob Already Moves (`rendering/isf/ISFFilter.kt`, `macro/FxMacroSync.kt`, `rendering/FxChain.kt`, `ui/PerfKnobSpec.kt`, `ui/FXChainMacroStrip.kt`)
- **In FX focus mode, knobs 2-4 no longer offer a parameter that knob 1 (the Metaknob) is already driving.** Previously the first parameter appeared twice, and its second knob did nothing. The parameter list and page count now leave out Metaknob-owned parameters, so every knob does something. Changing a parameter's Metaknob link updates the knobs straight away.
- Internal: `ISFFilter.focusParameters` feeds `FxMacroSync.syncFocusMode`, `FxChain.totalParamPages` and `FxRowState.of`. Test fixtures that need all parameters pin the Metaknob to dry/wet.

### Metaknob-Owned Values Show a Lock; FX Browser Menu Loads Are Undoable (`ui/ParametersRenderer.kt`, `ui/ValueParamSection.kt`, `ui/browser/FXBrowserPanel.kt`)
- **An effect parameter driven by its Metaknob link now shows it is locked**: the VAL cell gets the same highlight as a macro-bound value, its tooltip names the link, middle-click reset is ignored, and the VAL panel greys out its controls with a "Driven by its Metaknob link" note. Disable the link to edit by hand.
- **"Load to <chain> / Slot n" in the FX browser's right-click menu can be undone with Ctrl+Z**, like every other way of loading an effect.
- Internal: `ModulatableParameter.metaDrivenBy` is read by the value cell and VAL section; the menu paths pass `undoable = true` to `FxOps`.

### Light Theme: First Contrast Pass (`ui/TangoPalette.kt`, `ui/CvTheme.kt`, and the panels that used white-alpha or pastel literals)
- **Hover and press washes, grid cell stripes, header tints and locked-control captions that were white-on-dark now have light-theme versions** (icon buttons, link-mode chips, the parameter grid and its headers, slider captions), so they no longer vanish on a light panel.
- **Status text (OK / warning / error) and the queue column headers use darker Tango shades on the light theme** (Broadcast, MIDI and Shortcuts preferences, save and popup warnings, rack titles, preset-list errors).
- **Modulation signal colours (value, MIDI, LFO, sequencer, audio) are darkened on the light theme** for contrast. The dark theme is unchanged.
- Internal: new `TangoPalette` Roles (`HOVER_OVERLAY`, `PRESS_OVERLAY`, `HEADER_TINT`, `CELL_WASH`, `HOVER_BORDER`, `TEXT_FAINT`, `TEXT_DIM`, `TEXT_OK`, `TEXT_WARN`, `TEXT_ERROR`, `QUEUE_AB_TEXT`, `QUEUE_BG_TEXT`); `CvTheme.LIGHT_THEME_SCALE`. Remaining literals are listed in `.planning/theme-color-audit.md` (removed; in git at 4fa7646).

### Controller FX Tap Applies; Browser Scope Is Remembered per Kind; Tooltips Mention the Pair View (`ui/browser/DockActions.kt`, `ui/browser/FXBrowserPanel.kt`, `ui/browser/ApplyTarget.kt`, `ui/browser/BrowserPane.kt`)
- **Tapping an FX in the Library from a controller applies it to the live deck** like a double-click: a single effect goes into the first empty slot (the last slot when all are full, since a controller has no popup), a chain replaces the deck's chain. Ctrl+Z undoes it and a toast says where it landed. **Shift + tap** still adds it to the FX queue.
- **The browser remembers your place per kind**: the folder, search and cursor you left in Sources, FX or Transitions now carry over between the Library and every deck, slot and transition (moving between pairs no longer resets them). Choosing a whole FX chain still starts in saved chains and gets its own memory, because it can only list chains.
- **Tooltips** on the source badge, chain name, FX slot names, transition picker and the deck/Master monitors now say they open the pair view.

### Shift + Tap on a Send Knob Switches Pairs (`control/KnobCommands.kt`, `control/NavSurface.kt`, `ui/NavigationSurface.kt`)
- **In the pair view, Shift + tap on knob 9-12 (or 13 for Master) jumps to that deck's pair without sending anything**, and it works with nothing highlighted. A plain tap still sends the highlighted item.

### Twister Bank Buttons Walk the Pairs in the Pair View (`control/ControllerRuntime.kt`, `control/KnobSurface.kt`, `ui/PerformSurface.kt`, `ui/UIManager.kt`)
- **In the pair view a bank change moves to the next pair** (Deck A > B > BG > PV > Master > Transitions/Clock, wrapping) instead of changing the Perform page: a higher bank button is the next pair, a lower one the previous, and a bank-step button steps by one. You can reach every destination without the mouse or a send.
- **The device keeps the bank you pressed** while a pair is focused (it is no longer pulled back to the page's bank); outside the pair view banks still pick the Perform page.
- Internal: `KnobSurface.stepPair` / `pairFocused`.

### Pair Focus View: Browse a Deck's Source and FX Together (`ui/ParametersState.kt`, `ui/PerfRows.kt`, `ui/PerformanceDeepEditBay.kt`, `ui/PerformanceBrowseBay.kt`, `ui/PairKnobTouch.kt`, `ui/NavigationSurface.kt`, `ui/BackNavigation.kt`, `ui/ViewState.kt`, `control/NavSurface.kt`)
- **Clicking a badge now focuses a pair of rows**: a deck's SRC badge, FX chain name or slot, the Master FX chain or slot, the transition name, a preview monitor, or the controller's picker button shows that pair's two rows (deck SRC + FX, Transitions + Master FX) with the Browse list below. Every other row hides (the deck monitors stay visible).
- **The Browse list follows the half you touched**: click a row's slot, or turn a knob on it, and the list switches to that half (SRC to sources, an FX slot or chain to effects, the transition to transitions). Master MST and Clock have nothing to browse.
- **Back, Parameters, Esc**: a **Back** button and one **Esc** (or the controller's back button) return to Perform. **Parameters** opens the full parameter editor on the half you touched. The editor no longer has a Browse tab; the row's EDIT gear still opens it directly.
- **Twister**: knobs 1-8 are the pair's two rows (live while you browse), 9-12 send the highlighted item to A/B/BG/PV and 13 to Master FX, knob 16 is the cursor. A send moves the focus to the destination deck's pair.
- **No more bound Perform dock**: the Library dock in Perform is always the plain Library; binding happens in the pair view. Entering the full Library leaves the pair view.
- Internal: `ParametersState.focusedPair`, `PerfRows.PAIRS`, `NavSurface.browseLiveKnobs` (replaces `browseRowLive`); `SectionMode`, `rackSectionMode`, `openBrowseTab`, `dropStaleDockSelection` and `ViewState.dockBound` removed.

### Library / Browser / Edit Lifecycle: Consistent Exits, Edit-Bay Unbind, Send Knobs Stay in the Library (`ui/ParametersState.kt`, `ui/BackNavigation.kt`, `ui/PerformanceBrowseBay.kt`, `ui/browser/BrowserDock.kt`, `ui/LibraryNavigation.kt`, `ui/browser/FXBrowserPanel.kt`)
- **Every way out of Edit ends the browse binding**: Esc, the EDIT gear, Space, Ctrl+F, Menu > Library, Close Edit and the controller's Library button used to leave the Perform dock bound and the bay on Browse. Now closing the last open bay always returns to an unbound Library and Params.
- **The pair view's chip has the unbind button**: the X (and a double-click on a list row) leaves the pair view. Esc and the controller back button do the same in one press.
- **Clicking the slot you already have bound re-selects its tab** after you wandered to another Library tab (the chip showed "paused" and nothing happened).
- **Twister send knobs from Library FULL only load**: the view, scope and cursor stay put, so you can send several items in a row; FX sends toast where they landed. From the pair view a send moves the focus to the target's pair. FX chain and slot sends are now undoable (Ctrl+Z).
- Internal: `bindingFor(..., onEnd)` replaces `ownsSelection`; `ParametersState.dockSelectionEpoch`; `collapseAllRackModules` owns the end-of-Edit reset.

### Bundled ISF Inputs Are Normalized to 0..1 / -1..1 (`default_sources/*`, `default_filters/*`, `default_transitions/*`, `ui/ValueFormat.kt`, `rendering/isf/ISFAutoBindEngine.kt`, `defaults/*`)
- **109 generator, FX and transition inputs that used raw ranges now span 0..1 or -1..1** (Domain Warp Fluid: Warp 0-4, Swirl -3..3, Speed -2..2, Viscosity, Gloss, Hue Cycle Speed; the FX amounts, intensities, decays, speeds, twists and radii; the transition amounts). They read as 0 to 100 in the UI. The shaders remap to their original working units, so the visuals at equivalent settings are unchanged.
- **Zoom (and the Celestial Engine / Chladni Scale) is centered**: 50 is 1x, with an exponential feel either side.
- **Kept as-is**: enums and counts (palettes, modes, segments, symmetries, Max Points, pixel size, strobe Hz, frequency integers) and angles in +-180 degrees.
- **More angles show in degrees**: the 0..2PI inputs (Hyper Slice 4D rotations, Spike Phase, wave phase) now span +-PI, and Halftone Screen Angle is +-180 degrees instead of 0..90.
- **Breaking, deliberately**: saved presets and sessions that stored old-unit values for these inputs will clamp or look different. The shipped FX chains and transitions were converted; web broadcast shaders were re-synced.
- Internal: `ISFAutoBindEngine.CURATED` Metaknob ranges converted to the new units.

### Unit-Range Values Display as 0 to 100 (`ui/ValueFormat.kt`, `ui/CustomRangeSlider.kt`, `ui/ValueParamSection.kt`, `ui/SeqSection.kt`, `ui/MacroKnobWidget.kt`, `ui/MacroBindingEditor.kt`, `ui/FxParamCell.kt`, `ui/PerfKnobSpec.kt`)
- **Anything that spans 0 to 1 or -1 to 1 now reads as 0 to 100 or -100 to 100**: parameter and LFO/Seq/MIDI value boxes, sequencer steps, macro knob faces and readouts, FX parameter cells and their tooltips, and the macro binding Min/Max fields. A decimal shows only when needed (`37`, `37.4`); typing `37.4` stores 0.374.
- **Stored values are unchanged**: presets, MIDI, OSC and shader uniforms still use 0 to 1. Angles stay in degrees and parameters with their own units keep them. The OSC preferences panel stays raw on purpose.
- Up/Down, Shift and Ctrl+Shift nudge steps are now 0.1 / 1 / 10 in the displayed units (the same underlying 0.001 / 0.01 / 0.1).
- Internal: one `ValueFormat` helper (`scaleFor`, `format`, `knob`) replaces the scattered `%.2f` / `%.3f` formatters; sliders opt in with `ValueFormat.AUTO`.

### Queue Headers Are One Row of Icon Buttons (`ui/browser/QueueToolbar.kt`, `ui/browser/*QueueActionsPanel.kt`, `ui/browser/TransitionQueuePanel.kt`)
- **Each Library queue column now has a small caption (A/B Queue, BG Queue, A/B FX Queue, BG FX Queue, Transition Queue) centered over a single row of equal-width icon buttons (a narrow column trims the gaps between them so the whole row always fits)**: `◀`, play/pause (preset and transition queues only), `▶`, Repeat, Shuffle, Export (download icon) and Clear (trash icon). The text "Export" and "Clear" buttons and the second button row are gone; hover any button for its tooltip.
- **Queue columns alternate their background shade** so the five strips read as separate queues, and the order is now A/B, A/B FX, BG, BG FX, Transition.
- Internal: the five copy-pasted headers are one `QueueToolbar.draw(session, Spec)`; the optional `Auto` spec is what makes the play/pause button appear.

### External Video Streams Are Listed in the Source Browser (`ui/browser/BrowseCatalogs.kt`, `ui/browser/BrowseModel.kt`, `ui/browser/PresetListPanel.kt`, `ui/PerformanceBrowseBay.kt`, `ui/LibraryNavigation.kt`, `ui/AssetType.kt`)
- **Live external video streams (Spout, Syphon, PipeWire) now appear in the SRC tree under an "External video" folder**, one row per stream running right now. Rows come and go as streams start and stop; there is no refresh button. Click one in the Edit bay's SRC tab to make it that deck's source, or use the usual double-click / `⋮` menu / send knobs in the Library.
- **The `External video...` button beside Save is gone**, and so is the blank "External Video" stock row that loaded a source with no stream selected.
- Live rows are not files: they have no favorites star, cannot go into playlists or queues, and cannot be deleted. The folder is always shown and is empty when no stream is active.
- Internal: `AssetType.SOURCE_EXTERNAL`, `BrowseSection.LIVE`, `BrowseCatalogs.EXTERNAL_SOURCE_PREFIX` / `externalName`; the SRC catalog cache also watches `ExternalVideoDiscovery.availableServers`.

### Library Toolbar Removed: Q, BGQ and the Audition Lock Are Gone (`ui/browser/BrowserActionToolbar.kt` deleted, `ui/browser/BrowserDock.kt`, `ui/LibraryPanel.kt`)
- **Removed the toolbar `Q` and `BGQ` buttons.** Queueing is still on `Q` / `Shift+Q` and in each row's `⋮` menu (*Add to A/B Queue*, *Add to BG Queue*).
- **Removed the audition lock** and its auto-load-to-Deck-PV behaviour. Opening Browse from a row and one-clicking a source or FX chain already loads it at once. The Library header is now just the tabs (plus the binding chip when a row is bound).

### Deck Rows Use Two Lines and a Two-Tone SRC/FX Badge (`ui/PerformanceMatrixPanel.kt`, `ui/PerformanceDeckControls.kt`, `ui/FxChainHeader.kt`, `ui/TangoPalette.kt`)
- **The deck badge names its half.** The `A` / `B` / `BG` / `PV` badge is now one rounded box with a caption strip under the letter: slate `SRC` or cyan `FX`. The separate `SRC` / `FX` pills are gone from deck rows, so you can tell a source row from an FX row at a glance.
- **Line 1 is one long name box** across the whole left block: the generator or preset on a source row, the chain name (or the focused effect in Focus Mode) on an FX row. Click it to Browse, as before. The Edit gear sits at its right end; it used to sit under the badge.
- **Line 2 holds the small controls, stretched to fill the line**: `⋮`, Save, queue `◀ ▶`, Eject (PV: `PREVIEW` instead of the arrows) on a source row; `⋮`, Save, `◀ ▶`, slot pills `1 2 3` on an FX row. In Focus Mode the FX line shows `⋮`, the effect's `Wet %` slider (now wider), the page stepper and the pills. Buttons are bigger targets than before.
- **Master rows match**: the `M` badge carries an `MST` / `FX` caption and the pills are gone, with the same two-line layout. The caption is white on a slate or deep-cyan strip, in the body font, so it reads at a glance.
- **The FX line is the grid; the source line follows it.** Line 2 on every deck and Master row uses the same six equal cells after the `⋮`, with a little extra space left of `◀` and right of `▶`. On a source row Save, `◀` and `▶` are the same size and position as on the FX line, and Eject is right-aligned to the last cell. PV and Master FX have no queue, so their `◀ ▶` cells are left empty.
- **Removed the PV source row's green `PREVIEW` button** (the Edit gear opens Deck PV already).
- **Removed the crossfader slider from the Transitions row.** The crossfader is knob 1 there and the Mixer panel's slider; the row's line 2 is now four equal cells: `A`, `B` snap badges, `AUTO`, fade time. The slider's right-click MIDI/OSC Learn menu went with it (learn the knob or the Mixer slider instead).
- Internal: `FxChainHeader.drawNameLine` / `drawControlLine` split the deck FX header (the Master row still uses `drawControls`); the queue arrows and page stepper are shared helpers; `TangoPalette.TAG_SRC` / `TAG_FX`; `drawTitleBadge` takes an optional caption strip; `drawDeckRowLeftControls` takes the block width and `editW`.

### `F11` Toggles Fullscreen; "Clean Mode" Is Now "Output View" (`Main.kt`, `ui/WindowFrameController.kt`, `ui/shortcuts/ShortcutManager.kt`, `ui/UITheme.kt`)
- **`F11` makes the main window fullscreen** on the monitor it mostly sits on, UI intact; press it again to restore the previous size and position. Frameless edge-resize and title-bar double-click are disabled while fullscreen. Rebindable in Preferences → Shortcuts ("Toggle Fullscreen").
- **`F` / `Esc` (hide all UI, show only the master) is renamed Output View**, in shortcut labels and docs. The shortcut ids are now `global.output_view` / `global.exit_output_view`; `global.fullscreen` now means the window fullscreen on `F11`, so a rebinding saved under the old id carries over to the new fullscreen action, and Output View returns to its default keys.
- Internal: `UITheme.cleanModeEnabled` is now `outputViewEnabled`; the settings file writes `outputViewEnabled` and still reads the old `cleanModeEnabled` key.

### Performance Rows Are a Fixed Height; the Library Fills the Rest (`ui/PerformanceMatrixPanel.kt`, `ui/UIManager.kt`, `ui/PerfRowGeometry.kt`)
- **Every Perform row is 74px**, whatever the window or Library size. Knobs and wing controls no longer resize, the row grid no longer scrolls (click-drag scrolling is removed), and there is no compact/full control variant.
- **The Library takes the remaining window height** below the four rows (a taller window gives a taller Library). The Library title-bar splitter, its double-click reset and the saved `libraryRatio` preference are gone; old preference files just ignore the key.
- Internal: `PerformanceMatrixPanel.ROW_H` / `PERFORM_TOP_H` replace `MIN_ROW_H` and `hiddenLibraryH`; `SplitterManager`, `UITheme.libraryRatio`, `applyDragScroll` and the `##perf_grid_drag_scroll` button deleted.

### A Queues Tab Shows All Five Queues Side by Side (`ui/browser/QueuesPane.kt`, `ui/browser/BrowserDock.kt`, `ui/LibraryNavigation.kt`)
- **New `Queues` tab** between Transitions and Macros: A/B, BG, A/B FX, BG FX and Transition queues, one column each, so you can watch and reorder them all without switching tabs. The Sources, FX and Transitions tabs no longer carry a queue column; their list gets the room (the info column is half the dock).
- **Adding stays where the items are**: `Q` / `Shift+Q`, the toolbar buttons, the row menu and drag-and-drop still work from the other tabs; on the Queues tab the buttons explain this in their tooltip and the shortcuts do nothing.
- **Keyboard / MIDI navigation**: on the Queues tab the cursor steps left to right through the five queues; the kind tabs step through tree and list only. Tab stepping now includes Queues.
- The preset queue title now reads "A/B Queue" (was "Queue").
- Internal: `LibraryViewMode.QUEUES`, `QueuesPane`; `BrowserPane.drawQueues` removed; `LibraryNavigation.panes()` per tab.

### The FX Wet/Dry Row and the MASTER Page Are Gone; Clock Moves to MIXER (`ui/PerfRows.kt`, `macro/MacroEngine.kt`, `resources/perform_pages/`, `control/ControllerRuntime.kt`)
- **Removed the per-deck FX Wet/Dry row** (and its Resync button). Chain dry/wet is in the Edit bay; there is no Perform-side knob for it any more. Its `fxSends` macro bank is deleted, so MIDI/OSC mappings to those four knobs and banks saved from them no longer exist (old sessions just ignore it).
- **Three Perform pages now: A/B, BG/PV, MIXER.** MIXER is Master MST, Master FX, Transitions and Clock & Global; the MASTER page is gone. A saved active page `master` falls back to the first page, and a user page that names `wetdry` is skipped with a log line.
- **Twister: bank 4 loops back to bank 1.** The stock profile gets a new `banks.wrapPages` flag: entering a bank past the page list shows the first page and the app switches the device back to bank 1, so Next Bank on bank 3 wraps. The 6-button profile's bank-step button already wraps over the three pages, and now also steps on correctly from a spare bank 4.
- Internal: `PerformanceFxSendsControls`, `MacroEngine.FX_SENDS`, the `FX_SENDS` session migration and `PerformSurface.PAGE_MASTER` removed; `ControllerRuntime.enterBank`/`stepBank` and `BankConfig.wrapPages`.

### Deck and Master Rows Show One Half; the SRC/FX and MIX/FX Toggle Rows Are Gone (`ui/PerfRows.kt`, `ui/PerformanceDeckControls.kt`, `ui/PerformanceMasterControls.kt`, `resources/perform_pages/`)
- **Removed the `deck.<tag>.srcfx` and `master` rows, their SRC/FX and MIX/FX pill toggles, and the DECKS page.** Every deck and Master row is now a source row or an FX row (`deck.<tag>.src` / `.fx`, `master.mix` / `master.fx`), as the Twister pages already were. The pill column keeps its footprint, so row geometry is unchanged.
- **Built-in pages are now A/B, BG/PV, MIXER, MASTER** (the Twister's four banks, in bank order). MASTER's first row is Master MIX (Master FX lives on MIXER). New pages start as Deck A and Deck B, source over FX. A saved page that names a removed row is skipped with a log line; a saved active page `decks` falls back to the first page.
- **Edit still follows its own tabs**: opening a deck in Edit shows its source or FX row according to the Edit bay's SRC/FX tab (Master: MIX/FX), and those tabs no longer share state with any row pill. Clicking an FX slot pill no longer jumps a source row over to FX.
- Internal: `PerfRows.withDeckRowMode` and `PerformanceUiContext.isDeckRowFx` / `isMasterRowFx` are gone (`PerfRows.rowsForPage`, `isDeckBayFx` / `isMasterBayFx`); `FxChainHeader.Actions.focusSlot` removed; `PerformSurface.PAGE_DECKS` removed.

### Transitions Row Knobs Follow the Transition (`macro/TransitionMacroSync.kt`, `rendering/Mixer.kt`, `macro/MacroLearnState.kt`)
- **Knob 1 is the crossfader; knobs 2-4 are the active transition's first three float sliders** (authored order; selects, toggles and images are skipped; spare knobs show "—"). They re-map on every transition change, preset load and session restore.
- **Read-only like the FX knobs**: Learn is refused and Properties / the slider popups say "Driven by the active transition". Dry/Wet stays in the Edit bay.
- **The crossfader knob mirrors the crossfader both ways** rather than binding it, so the slider, auto-fade, snaps and MIDI/OSC mappings keep working; turning the knob counts as a manual takeover (disarms Auto-VJ, stops an auto-fade).
- Internal: `TransitionMacroSync.sync/mirrorCrossfade` (called from `Mixer.setTransition`, `applyTransitionPreset`, `MacroEngine.tick`, `SessionSerializer`), `ISFFilter.floatParamNames`, `TransitionMacroSync.isSyncOwned/ownerNote` shared by the editors; the MIDI learn path treats TRANS knobs as soft-takeover.

### Master Knobs Say Level, Not Alpha (`macro/MacroEngine.kt`, `ui/PerformanceMasterControls.kt`)
- **The Master row's default knob labels are now LEVEL A, LEVEL B, LEVEL BG and MASTER** (they still drive `levelA`, `levelB`, `levelBG`, `masterLevel`), and the row badge reads **Deck Levels & Master**. Banks already saved in a session keep their old labels until reset.

### The Library Dock Applies to Whatever Row Slot You Click, in Any View (`ParametersState.dockSelection`, `ui/DockOutline.kt`, `ui/browser/BrowserDock.kt`, `ui/PerformanceBrowseBay.kt`)
- **Click a row's source badge, chain name, effect cell or transition name and the Library dock below becomes bound to it**, with no layout change: the four rows stay on screen, the slot gets an outline in the row's colour, the dock border takes that colour, and the header line shows a chip such as `● Deck A · FX 1  [Clear Slot]  ✕`. A single click on a list row still applies it (try several effects in a row).
- **Ending it**: the chip's **✕**, `Esc`, or a **double-click** on a list row (applies and lets go). It also ends when the row leaves the screen (page change, SRC|FX flip) or its Edit bay closes. Picking a tab of another kind greys the chip ("paused") and keeps the binding.
- **Edit tabs are now `Parameters | Browse`**: the `Pick:` strip (SRC / Chain / FX1-3) is gone; the row itself is the slot selector, and Browse shows the dock bound to the slot you clicked last.
- Changed: browsing a slot in Perform uses the HALF dock, so the list is shorter than in the Edit bay (the splitter and Maximize still work; Maximize keeps the binding).
- Internal: one `dockSelection` replaces the per-row `rackBrowseTarget`; `BrowserPane.hosted()` and `ViewState` no longer depend on 300 ms "drawn recently" clocks (`UiClock` removed). Twister sends still open the row in the Edit bay.

### The Library and the Edit Bay Browse Tabs Are One Browser (`ui/browser/BrowserDock.kt`, `ui/browser/DockActions.kt`, `ui/ViewState.kt`, `ui/PerformanceBrowseBay.kt`, `ui/LibraryPanel.kt`)
- **The Edit bay's Browse tab now shows the same browser as the Library**, not a copy: the same tabs (**Sources | FX | Transitions | Macros**), the same toolbar (audition lock, **Q**, **BGQ**, deck load buttons), the same queue columns, and the same `Q` / `Shift+Q` / `Up` / `Down` keys.
- **A line above the list says what a tap does.** On the tab of the row's own kind it reads "Applies to: Deck A source" (or "Deck A FX 2", "Deck B FX chain", "Transition") with that row's buttons (Save, External video..., Clear Slot / Clear Chain), and a tap applies. On any other tab it is the plain Library: double-click loads to the inactive deck, and the line tells you which tab applies to the row.
- **Fixed: new playlist (+ in the folder tree) and playlist Rename did nothing in the Edit bay**, because their dialogs were only drawn by the Library window.
- **The Library queue columns are now in the Edit bay**, so the dimmed "Next: ..." line moved: it only shows on the Parameters tab.
- Changed: leaving Edit leaves the Library on the tab you were browsing there (one tab selection for both).
- Internal: `BrowserDock` (tabs, toolbar, pane, shortcuts, popups; `DockBinding` for the row), `DockActions` (tap / double-click / controller accept in one place), `ViewState` (Perform / Edit / Library derived once; `LibraryPanel.isEditView` is an alias). Library FULL with a focused row stays unavailable: Edit is that layout.

### Twister: Send the Library Cursor Item to Any Deck or the Master Bus (`control/NavSurface.kt`, `control/KnobCommands.kt`, `ui/LibraryNavigation.kt`, `ui/NavigationSurface.kt`, `ui/PerformSurface.kt`)
- **In the Library or the picker, tap a knob to send the highlighted item straight to a deck.** Row three is the decks: **knob 9 = Deck A, knob 10 = Deck B, knob 11 = Deck BG, knob 12 = Deck PV**. In the FX tab **knob 13 = Master FX**. Sources and presets load through the same path as the context menu (unsaved-changes prompt and undo included); an FX chain replaces all three slots of that deck's chain; a single FX goes into the first empty slot (the last slot when the chain is full).
- **The target's row opens right away** in the Edit bay's Browse tab: the deck's source row for a source, its FX chain (on the slot a single FX landed in) for an effect, Master FX for the master bus. Row one (**knobs 1-4**) now plays what you just loaded while knob 16 keeps browsing and row three keeps sending, so you can audition on Deck PV, tweak, and send the next item elsewhere without leaving the flow. Back returns to Perform.
- **The knobs light up in their target's colour** while the highlighted item can go there (a source never lights knob 13; nothing lights on a folder, queue or transition). Turning these knobs still does nothing. Knob 16 is unchanged.
- Internal: `SendTarget`, `NavSurface.sendTargets/browseSend`, `LibraryNavigation.send` (also calls `ParametersState.openGenBrowse/openFxChainBrowse`); `FXBrowserPanel.loadSingle` now takes the chain so the panel and the controller share it.

### Twister: Browse Cursor Moves to Knob 16, Row One Stays Live in the Picker (`control/KnobCommands.kt`, `control/NavSurface.kt`, `ui/NavigationSurface.kt`, `ui/PerformSurface.kt`)
- **The browse cursor is now knob 16** (bottom right, the easiest to reach), not knob 1. Turn to move, tap to apply, Shift + tap for the alternative. Outside browsing it is a normal knob.
- **While a picker is open, the row you are filling stays live on knobs 1-4**, so you can load a source or chain with knob 16 and tweak its macros straight away. Knobs 5-15 stay inert (and dark), so a stray touch can't change anything. In the Library view, where no row is on screen, only knob 16 is live.
- **The Twister shows it**: during browsing only knob 16 (white) and, in the picker, knobs 1-4 (in the colour of the row being edited) stay lit.

### Controller Browsing Beats Learned Mappings (`midi/MidiMappingManager.kt`)
- **While you browse (Library view, or the Browse tab in the Edit bay), the controller profile gets its inputs first**, even on a channel/CC you learned before. Before, a leftover learned mapping on a Twister knob 1 kept driving its parameter and the browse cursor never moved. Outside browsing nothing changes: a learned mapping still wins.
- **Knob 16 moves one row per click while browsing.** The profile's turn acceleration used to skip 3-4 rows per click and slam into the ends of long lists and queues; browsing now ignores it.
- Internal: `processGlobalMidiEvents` skips the `hasLearnedMapping` check when `navSurface.browsing` is true.
- Internal: `KnobCommands.browseTurn` caps a turn message at one step.
- **Knob 16 keeps scrolling after you click a list.** A clicked row kept ImGui's keyboard focus, and the list re-selected the focused row every frame, so each knob step was undone before it was drawn (Sources list and every queue). Selection now follows focus only when the focus moves (arrow keys still work).
- **The Edit bay's Browse list no longer sticks to the cursor.** After one knob step its list stayed pinned to the cursor row and kept grabbing keyboard focus (mouse-wheel scrolling snapped back, search couldn't be typed into) until the Library was opened again.
- Internal: new `ui/browser/FocusFollow.kt` replaces the `isItemFocused() && !isSelected` auto-select in `PresetListPanel` and the five queue panels; the one-shot `shouldScrollToSelection`/`shouldReclaimFocus` flags are cleared by `LibraryPanel.endFrame()` at the end of `UIManager.render`, not inside `LibraryPanel.draw` (skipped in Edit view).

### UI Terminology Pass: Edit, Macros, A/B Queue (`ui/*`, docs)
- **One name per thing in menus, tooltips and the docs.** "Deep Edit" is now **Edit**; the Library's **Maps** tab is **Macros** and **Trans** is **Transitions**; "Play Queue" and "Live Queue" are the **A/B Queue** (with **BG Queue**, **A/B FX Queue**, **BG FX Queue** and **Transition Queue**); **Output → Record Output** and **Render Video (Offline)...** replace "Record Master Output" and "Export Video (Offline Studio)"; deck alphas are **Levels**; the View menu's "Library Drawer" is **Library**; the crossfader row badge is **XF**; LFO 2's toggle says Mute/Unmute; the menu-bar FBO readout says **GPU buffers**; New Preset says **To Deck Background / Preview**. The Edit view's right-hand **Properties** column is now **Modulation**, and the Edit bay's first tab is **Parameters** (was Edit). "Performance Mode" is the **Perform view** in the docs. A short glossary is in the user guide (Your Workspace).
- Internal: strings only; class and identifier names (`PerformanceDeepEditBay`, `LibraryViewMode.MAPS`, `FX_SENDS`) are unchanged.

### Twister: Optional Six-Button Profile with App-Controlled Banks (`resources/controllers/midi-fighter-twister-6btn.json`, `control/ControllerRuntime.kt`, `control/NavCommands.kt`)
- **New built-in profile `midi-fighter-twister-6btn`** for a Twister whose two middle side buttons are set to `CC Hold` in the Midi Fighter Utility. **Right-middle** steps to the next bank (Shift + it: previous, wrapping); **left-middle** toggles **Chain Link** on the FX chain of the row you touched last, in group and focus mode. The default Twister profile is unchanged; setup is in the user guide (copy the profile to your profiles to use it).
- Internal: commands `controller.bank_next`, `controller.bank_prev` (`CommandContext.bankDelta`, applied by `ControllerRuntime.stepBank`: it shows the neighbouring bank's page and `ControllerFeedback.syncActiveBank` sends the bank change) and `fx.chain_link_toggle` (`KnobSurface.toggleChainLink`). With the middles on `CC Hold` the side buttons send six CCs per bank (`8 + 6n .. 13 + 6n`), so the profile uses `bankStride` 6.

### Configurable FX Chain Linking and a Chain Link Toggle (`rendering/FxChain.kt`, `ui/FxLinkDefaults.kt`, `ui/FxSlotCell.kt`, `ui/PerformSurface.kt`)
- **New FX chains can start unlinked.** Preferences has **Default FX chain linking**: **Auto** (default: unlinked while a knob controller like the Midi Fighter Twister is connected, linked otherwise), **Linked** or **Unlinked**. It only applies to chains with no saved link flags: new or reset chains, and presets that don't store them. The factory FX chains no longer store link flags, so they follow the setting; chains you saved keep what they saved. Older presets that omit the flags now follow the setting too (they used to load linked).
- **Chain Link button beside the Super Knob** (Perform rows in group mode, and the Macro Strip header): links or unlinks all three slots at once. If only some are linked, one click links all. Linking does not make Metaknobs jump (soft takeover still applies). Empty slots are ignored when deciding whether a chain is fully linked.
- **On the Twister, Shift + tap on knob 1 of an FX row toggles Chain Link** (group mode only; in Focus mode that gesture leaves focus).
- Internal: `FxChain.defaultLinked`, `linkedSlotCount/filledSlotCount/areAllSlotsLinked/areAllSlotsUnlinked/setAllSlotsLinked/toggleAllSlotsLinked`; `SideButtons.ChainLink`; `FxLinkDefault` + `FxLinkDefaults.resolve`; preference key `fxLinkDefault`.

### The Classic Library Columns and the Old Picker Are Gone (`ui/LibraryPanel.kt`, `ui/PerformanceBrowseBay.kt`, `ui/NavigationSurface.kt`)
- **The folder tree | list | queues browser is now the only browser**, in the Library and in the Edit bay's Browse tabs. The **Unified** toggle in the Library tab bar and the `-Dlsd.unifiedBrowser=false` switch are gone, together with the old four columns, the playlist editor columns and the inline picker. Playlists are entries under **Playlists** in the folder tree. **Ctrl+F** (or `/`) focuses the search box of the open tab, and the Macros tab fills the whole Library.
- **What you lose compared with the old picker**: category multi-select, the Folders/Flat toggle and the row manage buttons in the Edit bay (use the tree, search and the row's right-click menu), and the activity dot beside live external video servers (the **External video...** menu lists names only).
- Internal: `ShaderPickerPopup`, `ChainListBrowse`, `PlaylistEditorPanel`, `FXPlaylistEditorPanel`, `TransitionPlaylistEditorPanel`, `BrowserPane.enabled/supports` and `SelectionSource.PLAYLIST/FX_PLAYLIST/TRANSITION_PLAYLIST` deleted; `BrowserPane.focusSearch`; `NavigationSurface.inPicker` is `isEditView && BrowserPane.hosted() != null`.

### Ctrl+Z Works in the Edit Bay's Browse Tabs (`ui/PerformanceDeepEditBay.kt`)
- Fixed: **Ctrl+Z did nothing after a pick in the Edit bay's Browse tabs** (source, preset, FX, Chain, TRANS). It works now.
- Internal: `PerformanceDeepEditBay.drawRackBayModule` runs `handleDeepEditKeys(fullSet = false)` for the keyboard-owning module in Browse mode (only `drawRackDeepEdit` did before).

### Unified Pane Polish: Playlist Enqueue from the Tree, Honest Folder Counts in the Edit Bay (`ui/browser/BrowserPane.kt`, `ui/browser/BrowseModel.kt`)
- **Shift + tap on a playlist in the tree adds the whole playlist to the A/B queue** (the Shift + left-top button adds it to the BG queue), like the playlist's right-click menu. On other folders it still does nothing.
- **In the Edit bay the folder counts only count rows that tab can take** (the Chain tab no longer says 47 for All when it lists 18 chains).
- Internal: `BrowserPane.enqueueCursorPlaylist`; `BrowseCatalog.tree(accepts)`.

### Ctrl+Z Undoes FX and Transition Picks Made in the Edit Bay (`presets/FxOps.kt`, `presets/TransitionOps.kt`, `ui/UIManager.kt`)
- **Picking or clearing an FX slot, a whole FX chain or the mixer transition in the Edit bay can now be undone with Ctrl+Z** (before, only deck source and preset picks could). Undo puts back the previous effect with its knob values, the previous chain (with its file name, so it isn't marked unsaved), or the previous transition and its settings. Loads from the Library, queues, macros and session restore are not undoable.
- Internal: `FxOps.undoSink` / `TransitionOps.undoSink` (same stack as `DeckOps`) and an opt-in `undoable` parameter; the snapshot is taken when the queued change applies.

### Edit Bay Browse Tabs Can Use the Unified Pane (`ui/browser/ApplyTarget.kt`, `ui/PerformanceBrowseBay.kt`, `ui/NavigationSurface.kt`)
- **The Edit bay's SRC, Chain, FX1-3 and TRANS tabs show the same folder tree | list | queue pane as the Library.** One click applies the row to that deck, slot, chain or the mixer transition; the row that is currently applied shows a `●`. Each tab lists only what it can take (an FX slot: single effects; Chain: saved chains) and starts in its own folder (Chain: Saved chains, FX slots: Stock filters); each tab remembers the folder you last used there. **Clear Slot / Clear Chain** sit above the pane, the deck's Save button stays, and live external video feeds are under **External video...**. 
- **On the Twister** in the bay: the right-top button steps tree > list > queues (instead of the category), turning knob 16 steps the cursor, a tap applies the list row, and a tap on a folder selects it and jumps to the list. **Shift + right-bottom** clears the slot or chain, left-top goes back.
- Internal: `ApplyTarget` + `ScopeMemory`; `BrowserPane.hosted()/applyCursorRow()`; `LibraryPanel.navMode`; `-Dlsd.editBrowse=gen|chain|fx1-3|trans` opens Deck A's bay on a tab (screenshots). 

### Controller Navigates the Unified Browser Tree (`ui/browser/BrowserPane.kt`, `ui/LibraryNavigation.kt`, `ui/browser/BrowseModel.kt`, `control/KnobCommands.kt`)
- **The Twister's pane button walks tree, list, BG queue, A/B queue** (FX: FX BG and FX A/B queues; Trans: its one queue). A fresh tab starts in the list. In the tree, turning knob 16 moves a cursor over the visible folders and playlists (shown as an outline) and **a tap selects** the folder or playlist, which fills the list. Turning never changes the list. Changing the folder or playlist, by controller or mouse, clears the list selection so a row of the previous view can't be loaded by accident.
- **Tree cursor outline & knob sensitivity**: The controller cursor is drawn as a full-width, clean rounded cyan box (inset from window clip boundaries so all borders are visible, instead of appearing as an underline). Encoder knob 16 travel is 1 tick per item (was 4 ticks), so every single physical detent click on the Twister steps exactly one item forward or backward immediately.
- Internal: `SelectionSource.TREE`; `BrowserPane.stepTree/acceptTree/treeCursorOf/treeSize`; pure `visibleSelectableScopes` and `stepTreeCursor` in `BrowseModel.kt`; `LibraryNavigation.panes()` has a unified branch (`unifiedKind()`); `KnobCommands.BROWSE_STEP = 1f / 127f`.

### Unsaved-Changes Prompt Can Be Answered from the Controller (`ui/PopupManager.kt`, `ui/NavigationSurface.kt`)
- **The "unsaved changes on this deck" prompt now answers to the Twister.** While it is up, **left-top** (or Esc) is Cancel, **right-top** or a **knob 16 tap** is Save, **right-bottom** or **Shift + tap** is Discard. Nothing else navigates until you answer, so a stray turn can't change the Library behind it. The prompt shows the mapping.
- Internal: `DeckConfirmPrompt` / `DeckConfirmChoice` (implemented by `PopupManager`; the choice is applied inside the modal on the next draw so `closeCurrentPopup` targets it); `NavigationSurface` takes the prompt and reports `browsing` while it is pending.

### Maps Tab in the Library, Save Transitions from Anywhere (`ui/browser/MapsBrowserPanel.kt`, `ui/TransitionSave.kt`, `macro/MacroBankSerializer.kt`)
- **New `[ Maps ]` Library tab** with **Banks** and **Pages**. Banks lists your saved macro banks; **Save bank from...** saves a deck, Master, Transition or FX Sends row's knobs, and right-click applies a bank to a row or deletes it (no raw file browser). Pages lists the Perform pages: click to show one, right-click to hide/show it in the tab strip, copy a built-in to a user file, or delete a user file. Editing page rows stays in Preferences.
- **Transitions can be saved from the Mixer's TRANS tab** (**[⋮] > Save Transition As...**) and from the inline picker (**Save current as preset...**), not only the Library "+".
- Internal: `MacroBankSerializer.applyFileToBank` (the old private `PerformanceMacroStrip.importInto`); `TransitionSave.requestSaveCurrent` shared by three call sites; `LibraryViewMode.MAPS` (no playlists/queues; keyboard/MIDI list stepping skips it; the MIDI tab-step now includes it).

### FX Favorites in the Library; A/B and BG Queue Steps of More Than One (`ui/browser/FXBrowserPanel.kt`, `presets/FxShortlist.kt`, `presets/PlayQueueManager.kt`, `presets/BgQueueManager.kt`)
- **The Library FX browser now shows and sets your favorites.** Starred stock filters show a ★, right-click offers **Add to / Remove from Favorites**, and **[⋮] > Favorite stock filters only** filters the list. They are the same favorites as the inline FX picker.
- **A MIDI, CV or key step of +3 on the A/B or BG queue moves three items** (it moved one). Only the final item is loaded and faded to; the ones in between are skipped. Without Repeat it stops at the first or last item; with Repeat it wraps; in Shuffle the skipped picks count as played, so Previous retraces them. A deck you staged by hand still takes the whole step as one.
- Internal: `PlayQueueManager.advanceBy` / `BgQueueManager.advanceBy` (`triggerNext`/`triggerPrevious` are the single-step case; `pickNextIndex` is shared); `FxShortlist.version` invalidates the browser's row cache; `UIManager.MAX_QUEUE_STEPS_PER_FRAME` (8) caps all queue deltas.

### Failures Are Visible, Transition Queue Steps Add Up, Shortcut Rebinding Reaches the Transitions View (`presets/FxOps.kt`, `presets/TransitionOps.kt`, `ui/UIManager.kt`, `ui/LibraryPanel.kt`)
- **A failed FX load now says so.** A `.lsdfx` / `.lsdfxchain` that can't be read, an unknown effect, a file that isn't an FX file, or a change that fails when applied shows a toast (they only wrote to the log before). Transition changes that fail to apply do the same.
- **A MIDI or CV step of +3 on the transition queue moves three items** (up to 8 per frame); it used to move one.
- **The queue key in the Library's Transitions view follows your shortcut binding** (default Q) instead of being hard-wired.
- Internal: `FxOps.reportFailure`; `UIManager.MAX_TRANSITION_STEPS_PER_FRAME`; the Transitions view uses `ShortcutManager.isTriggered("library.queue_ab")`. The A/B and BG queue deltas still collapse to one step (each step loads a preset). Dormant GLOBAL-strip code in `MacroStripVisibility`/`PerformanceMatrixPanel` is now commented as waiting for the v1.1 free-knob row.

### Learn and Slider Fixes: Esc Cancels Every Armed Learn, Min/Max Bound Labels and Beat Division Labels Behave Like Other Sliders, MIDI Learn Labels, Typed Knob Values Follow the Curve (`ui/BackNavigation.kt`, `ui/CustomRangeSlider.kt`, `ui/BeatDivisionSlider.kt`, `ui/MacroKnobWidget.kt`, `ui/PropertiesPanel.kt`, `ui/MidiModulatorSection.kt`)
- **Esc cancels every armed Learn in one press** (Add Target, MIDI Learn and OSC Learn). Before, it only cancelled Add Target, so a MIDI or OSC Learn stayed armed until it timed out.
- **The randomize-bound labels on a two-track slider** ("Min Bound Range" / "Max Bound Range") now have the right-click Learn MIDI / Learn OSC menu like the other labels. A bound Beat Division label now opens the knob's target editor when clicked, as the other sliders do.
- **MIDI learn names say what they do.** The slider menu item is **Learn MIDI Mapping** (a controller mapping saved in your profile that sets the value). The Properties button is **Learn MIDI Modulator** (a modulator saved in the preset that adds on top), with a tooltip explaining the difference.
- **A value typed on a knob now matches what the parameter receives.** It used to map linearly through the first target's range and ignore its curve, invert and link mode; the knob readout and tooltip showed the same wrong linear value. Both now use the real mapping.
- Internal: `BackNavigation.back` clears `MacroLearnState`, `OscLearnState` and `ParametersState.midiLearnTarget`; `MacroKnobWidget.displayValue` uses `MacroCurve.mapToRange` and the new `knobValueFromTyped` uses `MacroCurve.inverse`.

### FX and Library Load Rules: One Place for a Single FX, One Rule for Which Deck, Matching Drop Targets (`presets/FxOps.kt`, `rendering/MixerDecks.kt`, `ui/browser/FXBrowserPanel.kt`, `ui/ParametersTabs.kt`, `ui/PerformanceMatrixPanel.kt`)
- **Double-clicking a single effect in a full FX chain asks which slot to overwrite**, like the audition latch. It used to silently replace slot 1.
- **Dropping an effect works the same everywhere.** Stock filters can now be dropped on a slot in the Parameters FX tab (as in the Performance Matrix), and the deck badge in the Performance Matrix accepts a single `.lsdfx` (first vacant slot; a toast tells you if all 3 are full). The deck monitor still takes presets and generators only.
- **One rule for which deck:** FX goes to the deck the crossfader is on, presets and generators to the other one. At exactly the middle, FX goes to Deck A and presets to Deck B (as before, now in one place).
- **Labels:** the slot menu's "Reset Slot" is now "Clear Slot" (it empties the slot, as in the Performance Matrix), and the Sources "+" says it makes a new blank preset.
- Internal: `FxOps.firstVacantSlot` and `FxOps.dropAsset`; `Mixer.liveDeck` / `Mixer.inactiveDeck` extensions replace six copies of the crossfade test. FX queues and playlists still apply a `.lsdfx` as slot 1 of an otherwise empty chain.

### Deck Load Ordering, Export Cancel and Queue Accept (`presets/DeckOps.kt`, `ui/VideoExportModal.kt`, `ui/LibraryNavigation.kt`, `ui/PopupManager.kt`)
- **A slow preset load can't overwrite a newer change.** Clicking a preset and then quickly picking a generator on the same deck used to apply the generator first and the preset last. The deck now ends on what you did last.
- **Closing the Video Export window cancels an export that was still waiting** on its preset load or the unsaved-changes prompt.
- **MIDI accept on an A/B queue item now behaves like a double-click**: it moves the queue position, fades to the loaded deck and advances the transition queue.
- **The "Don't ask again" label and the Manual Load Dirty Behavior tooltip say what Ctrl+Z covers**: preset and generator loads, not eject or copy/move/swap.
- Internal: per-slot `requestSeq`/`lastApplied` in `DeckOps` (stale ops get `onResult(false)`); `VideoExportModal.exportToken`; `LibraryNavigation.accept` QUEUE_AB calls `playIndex`.

### Macro Knob Cleanups: One Selected Knob, Bank Import Checks the Target Deck, Master/Transition/FX-Send Knobs Take Only Their Own Targets, FX Knobs Are Read-Only Everywhere (`macro/MacroLearnState.kt`, `macro/MacroBankSerializer.kt`, `ui/PerformanceMatrixPanel.kt`, `ui/PerformanceMacroStrip.kt`, `ui/ValueParamSection.kt`, `ui/PropertiesPanel.kt`, `ui/MacroBindingEditor.kt`)
- **The highlighted knob and the knob strip can no longer disagree.** Clicking a parameter that a knob drives used to open that knob's strip while the card highlight stayed on the previously clicked knob, and closing the strip left the highlight (and its Add Target button) behind. There is now one selected knob.
- **Importing a macro bank into a deck checks the deck it lands on.** Parameters were checked against the deck the bank was exported from, so importing a Deck A bank onto Deck B kept targets Deck B doesn't have and dropped ones it does (the "skipped" count was wrong too). Importing also no longer rewrites `Mixer/...` or `Master/...` targets to the deck, and caps each knob at 4 targets.
- **Master, Transition and FX Send knobs only accept their own targets.** A Master knob could be pointed at a Deck parameter, whose strip is never shown in the Master row. Master and Transition knobs now take Mixer targets only, FX Send knobs take the per-deck FX send only, and importing a bank into one of them drops targets it couldn't take. Global knobs still take anything.
- **FX knobs are read-only everywhere.** Deck and Master FX knobs are rewritten from the FX chain, but the parameter panel, the Properties panel and the slider badge popup still offered the full editor (and delete), and Add Target could attach a target that the next sync wiped. They now show "Driven by the FX chain", and Add Target is refused.
- Internal: `acceptsTarget` rejects `FxMacroSync.FX_BANK_IDS` banks and scopes MASTER/TRANS/FX_SENDS by path prefix (`sectionFor` is unchanged for these, so leaving a Mixer sub-tab does not disarm Learn); new `FxMacroSync.isFxBank`, `MacroBankSerializer.remapDeckPath` and `importFromFile(..., targetDeckLabel)`; `ParametersState.selectedRackMacroId` removed in favour of `MacroLearnState.selectedControlId`.

### Who Wins When Several Things Drive a Value: Macro Knobs Suspend MIDI/OSC Mappings, Metaknob Links Own Their Parameter, and Range Sliders Lock (`macro/MacroEngine.kt`, `midi/MidiMappingManager.kt`, `osc/OscMappingManager.kt`, `rendering/isf/ISFFilter.kt`, `ui/CustomRangeSlider.kt`, `ui/ValueParamSection.kt`)
- **A MIDI or OSC mapping made before a knob target no longer fights it.** While a macro knob drives a value, the mapping on that value is suspended (before, the knob silently won every frame and soft takeover could sit on "Awaiting Pickup" forever). The mapping tables in Preferences show "Suspended: driven by ...", and the mapping works again when you release the target.
- **An effect's Metaknob link owns its parameter.** You can't add a macro knob target to a parameter an enabled Metaknob link (or the Super Knob through it) drives, and an existing target there is ignored while the link is on. MIDI/OSC mappings on it are suspended too. Disable the link to use a knob there. The order is now documented in the Macros guide ("Who wins when several things drive the same value").
- **Min/Max range sliders lock when a knob drives them.** The Min and Max boxes and the range handles (LFO min/max, and the randomize bounds) were still editable and fought the knob. They now lock like the other sliders, and so do the max-points, lobe and recipe pills and the 3D mode combo on a knob-driven value.
- **Slider mapping paths always use the stable modulator id**, and the OSC help text now shows `:mod/<modulator id>/...`.
- Internal: new `MacroEngine.isMappingTargetLocked/mappingSuspendReason/metaOwnerOf` and `ModulatableParameter.metaDrivenBy` (set each frame by `ISFFilter.applyMetaKnobBinding`); `MacroEngine.tick` skips meta-driven parameters and `MacroLearnState.bindTarget` refuses them. Sliders on a Metaknob-owned uniform don't show a lock badge yet.

### Unsaved-Changes Fixes After the Deck-Load Refactor (`ui/PopupManager.kt`, `presets/SessionSerializer.kt`, `presets/PresetManager.kt`)
- **"Save" in the unsaved-changes prompt no longer overwrites an older preset.** A deck with no preset name (for example a freshly picked generator) used to be saved as `Untitled_DeckA` every time, replacing the previous one. It now picks the first free name (`Untitled_DeckA`, `Untitled_DeckA_2`, ...).
- **A restored session now notices macro-knob edits.** After restarting with a restored session, changing a deck's knob targets or labels did not mark the deck as having unsaved changes until you next loaded or saved a preset. It does now.
- Internal: `SessionSerializer.loadSession` and `startEmpty` go through `PresetManager.setActive` / `clearActive` (after the macro banks are registered, so the baseline includes them). The `activePreset*` and `cachedDto*` fields are now `private set`; everything else must use `setActive` / `clearActive`, which also snapshot the macro bank as the dirty baseline.

### Library Q/BGQ Buttons, Ctrl+F and Missing-Files Relink Now Follow the Current Tab and Asset Type (`ui/browser/BrowserActionToolbar.kt`, `ui/LibraryPanel.kt`, `ui/UIManager.kt`, `ui/MissingItemsPanel.kt`)
- **The toolbar Q and BGQ buttons act on the tab you are looking at.** After clicking in the FX or Trans tab, Q still queued the Sources tab's hidden multi-selection (and could put a transition into the preset queue). They now behave like the Q / Shift+Q hotkeys: Sources items go to the A/B or Background play queue, FX items to the FX queues, transitions to the transition queue (BGQ is greyed out there, as transitions have no background queue). Tooltips name the queue.
- **Ctrl+F (and `/`) focuses the search box of the open tab** (Sources, FX or Trans). Before, it always focused Sources.
- **"Locate..." in the Missing Session Files dialog sends the file to the right queue.** A relinked transition (`.lsdtrans` / `.lsdtransplay`) now goes to the transition queue instead of the A/B play queue. Relinked presets still go to the A/B play queue: the dialog doesn't record which queue an item came from, so a missing Background Queue item is relinked into the A/B queue.
- Internal: the toolbar reuses `LibraryNavigation.enqueueTargets/enqueue`; new `LibraryPanel.focusActiveSearch()` and `MissingItemsPanel.isTransitionAsset`.

### Learn MIDI/OSC Is Disabled on Values a Macro Knob Is Driving; Base-Value Lock Ignores Modulator Targets (`macro/MacroEngine.kt`, `ui/CustomRangeSlider.kt`, `ui/BeatDivisionSlider.kt`, `ui/ParametersRenderer.kt`, `ui/ValueParamSection.kt`)
- **No more silently dead mappings.** A value driven by a macro knob target is rewritten every frame, so a MIDI or OSC mapping on it did nothing. Its right-click **Learn MIDI / Learn OSC** is now greyed out as "locked by K#", and clicking the value cell in OSC map mode selects the knob instead of arming a learn. Release the target (uncheck it) to map the value directly.
- **A knob aimed at an LFO's depth no longer locks the parameter's own value.** The value cell and base slider locked whenever any knob targeted anything on that parameter, even though the arcs showed it as unbound. They now lock only when a knob drives the base value itself, and a modulator property (e.g. LFO depth) locks only that property.
- Internal: new `MacroEngine.findBaseBindingInfo` (cached, base-value bindings only) and `lockingBindingInfo(paramKey, modulatorId, propertyName)`; `ParametersRenderer`, `ValueParamSection` and both sliders use them instead of `findPrimaryBindingInfo(null, paramKey)`. Existing MIDI/OSC mappings on a locked value are kept but inert while the lock is on.

### Saving an FX Chain From the Kebab or Library "+" Now Clears Its Unsaved Dot (`ui/ParametersTabs.kt`, `ui/browser/FXBrowserPanel.kt`)
- Saving a chain from the Deep Edit kebab ("Save Chain As...") or the Library "+" menu left the chain's unsaved-changes dot on, and the chain stayed unlinked from the file it had just been saved to. Both now behave like the chain header's Save: the dot clears and the chain remembers the file.
- The saved file now holds the chain as it is when you click Save in the dialog, not as it was when you opened the menu.
- Internal: both call sites build the DTO inside the confirm callback and call `FxChain.markClean(file)`. Covered by `FxChainMarkCleanTest`.

### Unchecking a Knob Target No Longer Hides It From the Editor (`macro/MacroEngine.kt`, `ui/PropertiesPanel.kt`, `ui/ValueParamSection.kt`)
- Unchecking a macro target in a parameter's or modulator's editor used to make the target disappear from that editor, so you could not re-check it there (only the knob's own strip could). It now stays listed with an unlocked icon and "released from <knob>", and the slider is free to edit until you re-check it.
- Internal: `MacroEngine.findBindingInfos(..., includeDisabled = true)` scans the controls' own binding lists; the lock and arc queries still read the enabled-only resolved cache. `ValueParamSection` no longer gates its list on the enabled-only "is bound" check.

### Knob Targets and MIDI/OSC Modulator Mappings Now Follow the Modulator, Not Its Position (`macro/MacroModels.kt`, `macro/MacroEngine.kt`, `midi/MidiMappingManager.kt`, `osc/OscMappingManager.kt`)
- **Deleting or reordering a modulator no longer breaks knob targets.** Before, a knob target on an LFO/Seq/Audio property was remembered as "the Nth modulator", so removing an earlier modulator (Reset, Clear all CVs, MIDI unbind, undo) made the target go dead or drive a different modulator. Targets now stick to their own modulator. If that modulator is removed, the target simply stops and a line is logged.
- **Existing presets, sessions and knob banks keep working.** Old position-based targets are converted the first time they load; no action needed.
- **MIDI/OSC mappings to modulator properties** are now written as `...:mod/<modulator id>/<property>`. Old `:mod/0/...` mappings still load and still resolve by position. Their labels in the mapping tables now read "Mod <property>" for id-based paths.
- Internal: `MacroBinding.modulatorIndex` is now a legacy read-only field; `modulatorId` (the `CvModulator.id`) is the identity. `MacroEngine` migrates legacy bindings once in `resolveControls`. `ModulatorPropertyAccessor.findById` / `findByPathRef` resolve ids; `MacroEngine.findBindingsTargeting` and `MacroLearnState.bindTarget` take `modulatorId`. Slider/section `modulatorIndex` parameters remain for display labels only. Placeholder (not yet activated) modulators keep their fixed `virtual_*` id, so a target set on one starts working once it is activated.

### Deck Loads Go Through One Entry Point: Prompts, Undo and Knob Banks Now Agree (`presets/DeckOps.kt`, `ui/UITheme.kt`, `ui/PreferencesPanel.kt`)
- **Manual loads ask before discarding your edits.** Loading a preset, picking a generator, ejecting, or Copy/Move/Swap onto a deck with unsaved changes now shows the Save / Discard / Cancel prompt by default. Before, the AutoVJ setting (default: discard) decided, so most loads silently threw edits away. The new **Manual Load Dirty Behavior** preference (Preferences → General, next to the AutoVJ one) can be Prompt, Discard or Auto-Save. The prompt has a "Don't ask again" box that switches it to Discard. AutoVJ queue advances still use the AutoVJ setting only.
- **Loading a preset can be undone.** Ctrl+Z after a manual preset load or generator change puts back the old deck, its knob bank and its preset name. Queue and AutoVJ loads don't add undo steps. Eject and Copy/Move/Swap are still not undoable (they can also clear the deck's FX chain, which undo doesn't restore).
- **A fresh generator now shows unsaved changes.** Pick a generator, tweak it, and the deck shows `*` and is protected by the prompt. Before, a new generator was never "dirty".
- **Changing a knob's label or its targets makes the deck dirty.** Turning a knob doesn't.
- **Re-picking the generator a deck already runs no longer resets it.** Changing to a different generator on a clean deck no longer asks for confirmation (it can be undone now). The separate "Change Visual Source" dialog is gone; the normal unsaved-changes prompt covers it.
- **Copy / Move / Swap carry the knob bank.** After copying Deck A to B, B's knobs now control B's copy of A's parameters. Before, B kept knobs aimed at its old generator. Moving a deck clears the source deck's knobs.
- **Presets saved without a knob bank get the generator's default knobs** instead of blank ones.
- Internal: new `DeckOps` (queue, then apply once per frame on the render thread, like `FxOps`/`TransitionOps`). Every caller (context menus, launchpad, Browse bay, queues, drops, Apply Default / Reset to Factory) now uses it, so each gets the guard and undo; `PresetRepository.loadDeckPresetAsync` is removed. `PresetManager.applyPendingPresets` and the four per-deck preset queues are removed; `DeckLifecycleManager` copy/move/swap, `DeckSourcePicker.swapSource`, `DeckPresetController.guardDeckTransition` and the dead file-browser code are removed. The queue managers' and FX queue's own dirty checks are removed (FX changes don't touch the deck preset).

### Video Export Waits for Its Preset Snapshot (`ui/VideoExportModal.kt`, `presets/DeckOps.kt`)
- When a video export names a preset snapshot, the export now starts only after that preset has actually been loaded into Deck A. If Deck A has unsaved changes you get the Save / Discard / Cancel prompt first, and Cancel (or a preset that can't be read) aborts the export with a message instead of rendering the wrong deck. **Start Export** is disabled while the load is pending.
- Internal: `DeckOps.request` takes an optional `onResult(Boolean)` callback (true once applied, false if dropped, cancelled or failed), and `DeckOps.prompt` / `PopupManager.requestDeckConfirm` take a cancel continuation.

### Transition Changes Are Applied on the Render Thread (`presets/TransitionOps.kt`, `presets/DeckSlot.kt`)
- Dropping a transition preset (`.lsdtrans`) onto the crossfader, the Mixer transition button or the Master row used to swap the transition on a background thread. Swapping creates and deletes GPU resources, so this could glitch or crash. Every way of changing the transition (drops, the Library Transitions browser, the transition queue and playlists, the inline picker, "Reset Transition") now goes through one queue that applies the change at the start of the next frame, the same way FX changes already do.
- If a transition preset can't be read, a message now says so and the matching stock transition is used instead. Before, this only went to the log.
- Internal: new `TransitionOps` (replaces five copies of the drop handler and the queue manager's own loader; `PresetRepository.loadTransitionPresetAsync` is removed). New `DeckSlot` enum (A/B/BG/PV) with per-slot accessors on `PresetManager` (`activePreset`, `cachedDto`, `setActive`, `clearActive`, `mtime`), replacing hand-written four-way `when` chains in `DeckLifecycleManager` and `DeckPresetController`. No behaviour change from `DeckSlot`.

### Ctrl+Z Now Undoes Macro Knob Edits (`ui/MacroUndoTracker.kt`, `macro/MacroEngine.kt`)
- Adding or deleting a target, dragging a target's Min/Max, changing its curve, steps, invert, link mode or enabled state, renaming a knob, and importing a macro bank into a deck can all be undone with Ctrl+Z. A drag is one undo step.
- Not tracked: knob positions (they move constantly while performing) and FX knobs (the FX chain manages those). Loading a preset or source resets the macro knobs as before; that is covered by the source/deck undo step, not a separate one. Importing into Master/Global is undone as one step too.
- Internal: a per-frame tracker compares a hash of each knob's label and targets, so no widget had to be changed. `MacroEngine.bankReplaceEpoch` marks wholesale bank loads so they are not mistaken for hand edits.

### Edit View Shows What the Queue Plays Next (`ui/PerformanceDeepEditBay.kt`, `presets/QueueNextUp.kt`)
- (Superseded: the Browse tabs now show the queue columns; this line only appears on the Parameters tab.) The bay's tab row now ends with a dimmed one-liner, right-aligned: "Next: <preset> (2/12)", "Next: staged on Deck B" (a preset you loaded onto the standby deck, which plays first), "Next: shuffle (12 in queue)", "End of queue" or "Queue empty". Decks A/B and Master show the play queue, Deck BG shows its own queue, Deck PV shows nothing. It is hidden when the bay is too narrow, and long names are shortened (hover for the full text).
- Row geometry is unchanged: the text sits in the existing tab row, not in the Perform rows.

### Edit Bay Tabs Are Grouped: Edit, then "Pick:" (`ui/PerformanceDeepEditBay.kt`)
- The bay's tab row mixed one tab that shows parameters (`Edit`) with tabs that open pickers (`SRC`/`TRANS`, `Chain`, `FX1-3`). A small "Pick:" label now sits between them so the two kinds read as separate groups.

### FX Knob Tooltip No Longer Offers Rename (`ui/PerformanceMacroStrip.kt`)
- In the Edit-row strip, an FX knob's name tooltip said "Double-click to rename" although FX knobs can't be renamed. It now says they follow the FX chain.

### One Search Rule for Every Browser (`ui/browser/SearchMatcher.kt`, `ui/ShaderPickerPopup.kt`, `ui/browser/*Panel.kt`, `ui/PerformanceBrowseBay.kt`)
- The Library's Sources / FX / Transitions lists, the inline source/FX/transition picker in Edit view, and the saved-chain list now all search the same way: type several words and an item matches when every word appears in its name, id, folder, category or tag (any order, any case). Before, the Library's FX list searched names only, the picker ignored tags on stock items, and a multi-word search needed the exact phrase.
- Every search box now accepts up to 256 characters (the inline picker's was 64).

### Macro Status Messages Are Now Visible (`ui/ToastOverlay.kt`, `ui/UIManager.kt`)
- Messages such as "ADD TARGET: Click any parameter...", "Added target: ...", "Already a target", "Cannot add target...", "Add Target cancelled" and macro bank "Exported / Imported / failed" were being set but never drawn. They now appear in the bottom-centre message (`ToastOverlay`).

### Changing a Deck's Source Now Says When It Replaces Your Macro Bindings (`ui/DeckSourcePicker.kt`, `ui/ToastOverlay.kt`, `presets/GeneratorDefaults.kt`)
- Picking a different source resets the deck's macro knobs to that source's defaults, as before. If that discarded bindings you had set up, a message at the bottom of the window now says so ("Deck A macro knobs reset to Gyroid defaults (previous bindings replaced)").
- **Ctrl+Z undoes a source change**: it puts back the previous source, the macro knobs (labels, values, targets) and the deck's active preset. Before, undo ignored source changes entirely. Parameter edits made after the change are not undone separately; one Ctrl+Z reverts the whole swap. The message says "Ctrl+Z to undo".
- Internal: new `ToastOverlay` (one transient bottom-centre message, drawn from `UIManager`); `GeneratorDefaults.applyToDeck` now returns whether it replaced existing bindings; `ParametersUndoSnapshot` gained an optional `restore` lambda, and `DeckSourcePicker.swapSource` now pushes its snapshot before the swap, not after.

### Fixed: Deck and Master Row Modes Could Disagree With Deep Edit (`ui/PerformanceUiContext.kt`, `ui/PerformanceDeckControls.kt`, `ui/PerformanceMasterControls.kt`, `ui/FxHeaderActions.kt`)
- **Bug**: after clicking a deck row's `[FX]` pill, switching the Edit bay to its `SRC` tab (or picking a source) left the row's knobs and pill on FX while the bay showed the source.
- **Fix**: the deck's Deep Edit sub-tab is now the only stored SRC/FX state. The pill, the bay's SRC/FX tabs and Browse all write it, and the row reads it, so they always agree. The separate pill state (`PerformanceUiContext.deckRowMode`) is removed.
- **Master row**: the same fix. After clicking Master's `[FX]` pill, switching the bay to `TRANS` left the row on FX. The Mixer sub-tab is now the only stored state and `masterRowMode` is removed.

### Clearer Language: Add Target, MIDI Learn, OSC Learn (`ui/*`, `macro/MacroLearnState.kt`, `osc/OscLearnState.kt`)
- **Macro knobs now "add targets"**: the macro `Learn` button is `Add Target`, banners and toasts say "Add Target" / "Added target: ...", and bindings are called targets everywhere (tooltips, the knob tooltip's `Target: ...` line, the target strip, "Delete this target"). FX Metaknobs are "retargeted" instead of rebound.
- **MIDI and OSC keep "Learn"** and now say "map" instead of "bind": "Move a knob to map it", "Mapped X -> Y", controller profiles have a **Mappings** list (was Bindings), and the per-modulator `Unbind MIDI` button is `Clear MIDI Mapping`.
- The macro knob's right-click tooltip now reads "MIDI Learn". Behavior is unchanged; this is text and docs only (class names such as `MacroBinding` are unchanged).

### Removed the Column 3 MACROS Tab; Binding Editing Lives in the Edit View (`ui/UIManager.kt`, `ui/PerformanceMacroStrip.kt`, `ui/UITheme.kt`)
- **Column 3 is the Mixer only**: the `[ MIXER | MACROS ]` toggle, the MACROS panel and the Binding Inspector are gone. Binding a macro knob (Learn, targets, Min/Max/Curve/Link/Invert/Enabled, rename) is done in the Edit-row macro strip and the Properties editor.
- **Global knobs** use a guest strip on whichever Edit row is open, so they can be bound without leaving the deck being edited.
- The Mixer gets back the ~36px the toggle used. The saved `column3Mode` preference is no longer read or written; old settings files are unaffected.
- **Export / Import Macro Bank** are now in a new kebab menu (⋮) on the macro strip, alongside Rename (the old inspector never exposed them). Import skips bindings to missing parameters and reports the count.
- **Clock row has no macro knobs**: the 4 Global knobs on the MASTER page's Clock row did nothing without a way to bind them, so they are removed (the Twister's knobs 13-16 on bank 4 are unassigned). The Clock controls are unchanged. A configurable row of free "global" knobs is planned for v1.1. Old sessions load fine; bindings on those knobs are dropped.
- Internal: `PerformanceUiContext.navigateMacroPanelTo` is now `focusDeepEditTab`; `ParametersState` no longer has the GLB-tab pin (`showGlobalMacros` and friends); `FxMacroSummary.draw` removed.

### Perform View Macro Binding Strips & Edit Row Integration (`ui/PerformanceMacroStrip.kt`, `ui/MacroBindingNav.kt`, `ui/PerformanceMatrixPanel.kt`)
- **Macro Binding Strips in Edit Rows**: When a macro knob is selected in an Edit view row, the row now displays a dedicated inline binding strip allowing direct inspection, curve/range adjustment, and binding management without needing the old Column 3 Macro Inspector.
- **Shared Navigation (`MacroBindingNav`)**: Centralized parameter navigation so clicking bound parameter chips or inspector targets reliably jumps to the correct deck/mixer sub-tab and highlights the target parameter.

### Macro Binding Ranges, Brackets & Overhang Button Enhancements (`ui/*`)
- **MacroBindingEditor & Sliders (`BeatDivisionSlider`, `CustomRangeSlider`)**: Sliders and range inputs now support direct macro binding popups, target range tracking (`noteTargetRange`), log-scaled dragging, and cyan `[ ]` brackets on slider tracks marking macro travel ranges.
- **PerformanceMatrixPanel Overhang Buttons**: the Add Target (was Learn) / Cancel buttons in matrix rows now use custom rect hit-testing (`overhangButton`) to ensure they remain fully clickable beneath overlay child windows.

### Macro Binding ID Stability & Macro Learn Parameter Navigation Fixes (`ui/MacroBindingEditor.kt`, `ui/PerformanceMatrixPanel.kt`)
- **MacroBindingEditor**: Replaced `hashCode()` with `System.identityHashCode(binding)` for ImGui ID push and link mode hashing to ensure stable IDs regardless of object content changes.
- **PerformanceMatrixPanel**: Fixed Macro Learn navigation to directly open Deep Edit *Params* for the target module rather than checking disclosure state against collapsed enum values incorrectly.

### Automated GitHub Release Pruning (`.github/workflows/release.yml`)
- Added automated release cleanup via `dev-drprasad/delete-older-releases@v0.3.3` in the release workflow (`release.yml`).
- Keeps the latest 3 `v0.9.*` releases and deletes older ones with their tags. Only `v0.9.*` tags are matched (`delete_tag_pattern: v0.9.`): the first version matched any tag containing "v", which also deleted the `syphon-natives` release the build downloads its Syphon libraries from.

### Bi-directional Bank Sync & Bipolar MeterType Support for Controller Feedback (`control/*`, `ui/*`)
- **Bi-directional Bank Switching**: When switching Perform view tabs or pages in the software UI (via mouse, menu, or keyboard shortcuts), connected controllers with hardware bank support (like the DJ TechTools Midi Fighter Twister) now automatically switch their active hardware bank to stay synchronized with the active screen page.
- **Bipolar & Endless MeterType Detection**: Perform knobs and macro controls now detect whether their bound parameters or link modes are bipolar (e.g., Crossfader, Pan, Pitch/Detune, Bipolar link mode) or endless. `KnobLight` carries this `meterType` so hardware ring feedback (such as the Twister's EQ/Center Fill mode) accurately aligns center-detent values at CC 64.

### Schema Version in Controller Profile and Perform Page JSON (`control/ControllerProfile*.kt`, `ui/PerfPageStore.kt`)
- Controller profiles and Perform pages now carry `"version": 1`. Files without it keep loading as version 1, and everything this app writes includes it.
- A file written by a newer build still loads, with an amber warning under the profile/page list. The app will not overwrite such a file on Save, so nothing in it is silently lost; edit it by hand or delete it.

### Esc Backs Out of the Full Library Like the Controller's Back Button (`ui/NavigationSurface.kt`, `ui/UIManager.kt`)
- Esc now backs out of the full Library the same way the controller's Back button does: it first undoes anything open (Learn, Preferences, FX focus, expanded modules) and then returns the Library from full to half.
- Internal: picker-visibility tests no longer sleep; they advance a fake clock.

### Smoother Controller and Perform Rows (`control/*`, `MidiEngine.kt`, `Performance*.kt`)
- Internal: knob twists, controller LED feedback and the Perform rows no longer allocate on every event or frame, which reduces garbage-collection hitches during long sets.
- The MIDI event queue is now capped, so a stalled UI can no longer grow memory without bound; extra events are dropped and counted.
- Held-button state and half-finished browse travel are cleared when a controller is reset or unplugged.

### Perform UI Colours Now All Come From the Tango Palette (`ui/TangoPalette.kt`, `Performance*Controls.kt`, `LibraryPanel.kt`)
- Badges, buttons, beat dots, TAP/AUTO/LINK states, Library mode toggle and panel surfaces now use named `TangoPalette` roles that resolve per theme, instead of dark-theme RGB literals with Tango colours only in the light theme. The dark theme looks essentially the same (a few blues and ambers shift to the nearest Tango swatch); the light theme is unchanged.
- The MIDI-learn border is now the Tango sync cyan everywhere in the Perform rows (slightly deeper than the old bright cyan).
- The crossfader, macro Learn/Cancel buttons, matrix selection card and FX slot/parameter cells also use Tango roles now; the crossfader amber is now Tango butter, and the selection cyan and Cancel red sit on the nearest Tango swatches.
- Internal: the four near-identical queue prev/next buttons on the deck row share one helper; no layout or ImGui ID changes.

### User Profile and Perform Page Files Are Safer (`control/UserJsonFiles.kt`)
- An unreadable file in `library/controllers/` or `library/perform_pages/` (permissions, a folder named `x.json`) is now listed as rejected instead of causing errors. Two files with the same id no longer override each other silently: the first by file name is used and the other is rejected as a duplicate. Saving writes to a temporary file and moves it into place, so a crash or full disk can no longer truncate your profile or page.

### Twister Documentation Rewritten Around a First Walkthrough (`docs/user_guide/performance_controls.md`)
- The Midi Fighter Twister section is now ordered for a new user: Utility setup, what each bank and knob controls (with a table), gestures, a step-by-step "load an effect onto Deck A with only the Twister" walkthrough, a side-button table per view (Perform, picker, Library), lights, troubleshooting, and your own profiles.

### Hidden Page Selected From a Controller Gets a Temporary Tab (`UITheme.visiblePerformPages`)
- A page hidden with **Show in tab strip** off still appears as a tab while it is the active page (for example when a Twister bank selects it), so the strip always highlights where you are. The tab disappears again when you switch to another page.

### Perform Pages: Copy As New Page, Controller Names Shown
- **Copy As New Page**: every page in Perform Pages has a "Name for a copy" field and a button that makes an independent user page with the same rows and its own controller name (`perform.<name>`), leaving the original untouched. Use it instead of renaming a copied built-in (which keeps its old `perform.decks`-style name); hide the original with Show in tab strip if you don't want its tab.
- Each page now shows its **controller name** (`perform.<id>`) as the thing to put in a controller profile's `banks.pages`.

### Hide Perform Pages, Tabs Shrink to Fit (`ui/PerformPagesPanel.kt`, `MenuBar.kt`, `UITheme.kt`)
- **Show in tab strip**: each page in Preferences > MIDI Controls > Perform Pages has a checkbox. Unticking it removes the tab (for example hide DECKS to keep four pages); the setting is remembered. A controller bank that selects the page (`perform.<id>`) still shows it, and the last visible tab can't be hidden. Hiding the page you are on switches to the first visible one.
- **Tab strip overflow**: with more than five tabs they narrow to stay within the width of five, and a tab's tooltip always shows its full name.
- **Perform Pages stays available when MIDI is disabled**: the section moved above the MIDI-enabled check.

### Perform Page Editor (`ui/PerformPagesPanel.kt`, `ui/PerfPageStore.kt`)
- **New "Perform Pages" section** in Preferences > MIDI Controls: lists the pages of the Perform tab strip (built-in, user, or user override). **Copy to User File** makes a built-in editable; **New Page** creates a page; **Delete User File** reverts a copy to the built-in or removes your page; **Reload Pages** re-reads `library/perform_pages/` after a hand edit.
- **Edit a user page** in place: rename it and choose each of its four rows from the row catalog (deck rows with the SRC/FX toggle, pinned SRC or FX halves, Master, Transitions, FX Wet/Dry, Clock & Global). Every edit is validated and saved at once, and the tab strip updates immediately; problems are listed under the pages. Page files that fail to load are listed with the reason.
- Controller profiles select a page per bank with `perform.<id>` (shown next to each page name).

### Learn Into a Controller Profile (`midi/MidiMappingManager.kt`, `control/ProfileBindingEdit.kt`)
- **Learn button in the Bindings editor**: pick a command, optionally a modifier (such as shift), press **Learn**, then move or press a control on the device. The binding is written to the profile and takes effect straight away.
- **Unknown controls become inputs**: a control the profile does not define yet (a new device, or an unmapped knob) is added as a new input named from its message (`note-1-36`, `cc-10-20`); notes become buttons, relative-encoder CCs encoders and other CCs faders. Modifier and bank buttons are ignored while learning; move another control.
- If a learned mapping from the Learned Mappings list sits on the same control it still wins, and the panel says so.

### Binding Editor for Controller Profiles (`ui/MidiPreferencesPanel.kt`, `control/ProfileBindingEdit.kt`)
- **Bindings table**: each user profile in Preferences > MIDI Controls > Controller Profiles has a **Bindings** list (input key to command). Click a command to pick another from a filterable list grouped by category; the trash button removes a binding; the add row takes an optional modifier (such as shift), an input and a command.
- **Kind check**: commands whose kind cannot be driven by the input (an encoder bound to a trigger, say) are dimmed in the picker, and an existing binding of that sort is shown in orange, since it would silently do nothing. Unregistered commands are flagged the same way.
- **Safe saves**: every edit is validated before it is written; problems are listed under the table and nothing is saved. Connected devices pick the change up about half a second after the last edit.
- Built-in profiles are read-only: use Copy to User File first. Only global bindings are editable for now (per-bank bindings stay in the JSON).

### Controller Profiles Section in MIDI Controls (`ui/MidiPreferencesPanel.kt`, `control/ControllerProfileStore.kt`)
- **New "Controller Profiles" section** in Preferences > MIDI Controls: lists every controller profile with its source (built-in, user file, user file overriding a built-in), which connected device currently uses it, and any binding that names an unknown command.
- **Copy to User File** writes an editable copy of a built-in profile to `library/controllers/<id>.json` (it replaces the built-in); **Delete User File** removes it and the built-in is active again; **Reload Profiles** re-reads the folder after you edit a file by hand. All three apply to connected devices immediately.
- **Broken files are shown**: a user profile that does not parse or fails validation is listed with the reasons instead of only being logged.
- The old "Active Mapping Profile" bar is now **Learned Mappings**, since it holds learned CC mappings, not controller profiles.

### Twister Opens and Drives the SRC / FX / Transition Pickers (`ui/NavigationSurface.kt`, `ShaderPickerPopup.kt`, `PerformanceBrowseBay.kt`)
- **Open**: in the Perform view the right-bottom side button opens the picker for the row of the knob you touched last: a deck's SRC row opens its source list, an FX row opens the slot under that knob (knob 1 opens the saved-chain list), the Transitions row opens the transition list.
- **Browse**: while a picker is showing, **knob 1 is the cursor** (turn = move the highlight, tap = apply the highlighted row; moving never applies anything). Right-top steps the category (shift: back), shift + right-bottom clears the slot or chain, left-top closes the picker. Moving the cursor switches the list to the flat view.
- The highlighted row is also drawn on screen, so the picker is usable from the mouse too.
- **Applied item marked**: the SRC, FX-slot and transition pickers put a `●` before the row the target currently uses (stock generators, effects and transitions; saved presets are not marked).
- **FX queue transport commands**: `fx.queue_next/prev` (A/B) and `fx.bg_queue_next/prev` step the FX queues. Not bound in the built-in Twister profile (every button is taken); bind them in a user controller profile.
- **FX queue panes accept**: in the Library FX tab, knob 1 tap on an item of an FX queue applies it to its deck.
- **Browsing locks the other knobs**: while a picker or the Library is being browsed, knobs 2-16 ignore turns and taps, so a stray touch can't change a Perform parameter. Knob 1 is the only live knob.

### Twister Side Buttons Navigate the Library (`control/NavCommands.kt`, `ui/NavigationSurface.kt`, `ui/LibraryNavigation.kt`)
- **Perform view**: the left-top side button is **back** (the same steps as Esc: cancel Learn, close Preferences, leave FX focus, close Edit); the right-top button opens the **Library** view.
- **Library view**: left-top leaves the Library, right-top steps the **tab** (Sources, FX, Trans), right-bottom steps the **list** (browser, playlist, BG queue, A/B queue). **Knob 1 becomes the cursor**: turn to move, tap to load (a preset or generator goes to the deck the crossfader is moving away from, a BG queue item to Deck BG, a transition to the mixer; in the FX tab it adds to the FX queue), shift + tap to add to the A/B queue. Shift + the side buttons add to the BG queue and step the tab and list backwards.
- **Changing tab** now starts the cursor in that tab's own list (it used to keep the previous tab's selection, which Up/Down then acted on).
- **FX and Trans playlist panes** now take the cursor like the other lists (right-bottom steps into them; knob 1 tap applies an FX item to the crossfader-active deck, or a transition to the mixer).

### Default Pages and a 16-Row Twister Layout (`resources/perform_pages/`, `resources/controllers/midi-fighter-twister.json`)
- **Three new pages** join DECKS and MASTER in the tab strip: **A/B** (Deck A SRC, Deck A FX, Deck B SRC, Deck B FX), **BG/PV** (the same for BG and PV) and **MIXER** (Master MIX, Master FX, Transitions, FX Wet/Dry). Every deck half and both Master halves are pinned rows, so there is nothing to toggle.
- **Twister banks**: bank 1 = A/B, bank 2 = BG/PV, bank 3 = MIXER, bank 4 = MASTER (Clock & Global). Banks 3 and 4 no longer repeat DECKS and MASTER. The screen follows the bank buttons as before.
- **Opening Deep Edit** on a deck from a page that doesn't show it now picks that deck's row from the next page that does (A/B for Decks A and B), so the edit row can be a pinned SRC or FX row.

### Pinned Deck and Master Rows for Perform Pages (`ui/PerfRows.kt`, `PerformanceDeckControls.kt`, `PerformanceMasterControls.kt`)
- **New page rows**: pages can now place just one half of a deck or of Master: `deck.A.src`, `deck.A.fx` (likewise B, BG, PV), `master.mix` and `master.fx`. A pinned row has no SRC/FX (MIX/FX) toggle, only a fixed pill for its half, and the other half of the row stays empty. Row size and knob positions are unchanged.
- **Independent of the toggle rows**: a pinned row ignores the DECKS / MASTER toggles and never changes them, so an A-SRC row and an A-FX row on one page stay put while you flip a normal Deck A row elsewhere.
- **Hardware LEDs**: a pinned FX row's LED is shifted 30 degrees round the colour wheel from its SRC row, so the four LEDs of a page stay different. Master FX shifts the other way to stay clear of FX Wet/Dry.
- **Deep Edit**: opening a deck or Master for editing picks the first row, on the active page and then the following pages, that shows the half you are editing.
- No built-in page uses these yet; add them in `library/perform_pages/*.json`.

### Perform Pages Are Now Data (`ui/PerfPageStore.kt`, `PerfRows.kt`, `resources/perform_pages/`)
- **No visible change**: the DECKS and MASTER tabs are now two built-in *pages*, each four rows picked from a row catalog. Looks, behaviour and Twister banks are the same as before.
- **Page files**: the tab strip lists every page found in the jar and in `library/perform_pages/*.json`. A user file with the same `id` replaces the built-in; a new `id` adds a tab. A page needs exactly 4 rows from the catalog (`deck.A.srcfx`, `master`, `trans`, `wetdry`, `global`, ...); bad files are skipped and the reason is logged. Controller profiles can name a page as `perform.<id>`.
- **Migration**: your last-used tab carries over (the preference is now a page id instead of a tab number).

### Midi Fighter Twister Rings and LEDs Mirror the Screen (`control/ControllerFeedback.kt`, `midi/MidiOutputPorts.kt`, `PerformSurface.kt`)
- **Rings show values, LEDs show rows**: each encoder's ring follows its knob's value, including changes made with the mouse, and its LED takes the row's colour. An empty or bypassed FX slot, or a blank parameter position, goes dark.
- **Connect and go**: the app opens the Twister's output port when it appears (and again after a replug) and writes every ring and LED, then sends only what changes to the bank that is showing. Messages are paced (the Twister drops bursts) and a newer ring value replaces an older one still waiting. Switching banks rewrites that bank a few times, and a short pause after you stop turning re-sends it, because the Twister redraws its stored colours after its own messages.
- **LED colours**: LEDs take the row colour, except Master (red) and Global (violet), whose on-screen greys can't be shown on an RGB LED. Twister banks 3 and 4 now repeat DECKS and MASTER.
- **Tunable**: the colour wheel (which CC value is which hue) and the feedback channels live in the controller profile's `output` section.

### Midi Fighter Twister Works Out of the Box (`control/`, `PerformSurface.kt`, `PerfRows.kt`, `resources/controllers/midi-fighter-twister.json`)
- **No learning needed**: plug in a Midi Fighter Twister and its 16 encoders drive the Performance Matrix's 4x4 knob grid, row by row. A row's encoders follow what the row shows: source knobs, FX Super/Metaknobs, or the focused effect's parameters.
- **Switch gestures**: tap = bypass an FX slot / reset a value; hold + turn = fine adjustment; shift + tap = focus a slot, leave focus, or next parameter page. Fast turns accelerate.
- **Banks pick the page**: Twister bank 1 shows DECKS and bank 2 shows MASTER; the screen follows the bank buttons.
- **Your learned mappings still win** on any channel/CC you have learned. The profile expects the encoders in relative mode (`ENC 3FH/41H` in Midi Fighter Utility); the user guide lists the recommended utility settings and how to write your own controller profile in `library/controllers/`.

### Controller Profiles: Groundwork for Midi Fighter Twister (`control/`, `MidiEngine.kt`, `MidiMappingManager.kt`)
- **Controller profile files**: the app now reads declarative controller profiles from the jar and from `library/controllers/*.json` (a user file with the same `id` replaces the built-in). A built-in `midi-fighter-twister` profile describes its 64 encoders, push switches, side buttons and four hardware banks. The log shows which profile matched when a controller connects.
- **Existing mappings unchanged**: MIDI profiles and MIDI Learn behave as before, including the queue, tap-tempo and crossfader actions, which now run through a shared command registry.

### FX Macro Knobs Are Now Fixed-Mapping (`FxMacroSync.kt`, `FxChainHeader.kt`, `FxMacroSummary.kt`, `MacroPanel.kt`)
- **Mixxx-style layout**: Group mode = Super + 3 slot Metaknobs; Focus mode = the focused slot's Metaknob + its top 3 parameters. FX knobs can no longer be rebound by hand; every sync rewrites them, so a physical knob's meaning is fixed per mode. MIDI/OSC paths (`Macro/<bank>/knob_1..4`) are unchanged.
- **Dry/Wet moved to the header**: in Focus mode the slot's Dry/Wet is a `Wet` slider in the chain header (was Knob 1).
- **Macros tab FX pages**: the knob chips and Binding Inspector are replaced by a read-only knob summary plus each slot's Metaknob targets with a **Rebind** menu.
- **Removed**: the "Resync Knobs" chain menu item (nothing to resync now).
- **Migration**: sessions saved with hand-retargeted FX knobs lose those bindings on load.

### Macros Tab: Four Deck Monitors + Pulsing Edit Frame (`MacroPanel.kt`, `DeckMonitorGrid.kt`, `DeckControlPanel.kt`)
- **See all four decks while editing one**: on the deck and deck-FX pages the single preview is replaced by the Mixer view's 2x2 deck tiles (shared `DeckMonitorGrid`), anchored at the bottom of the panel. The deck being edited has a slow pulsing frame in its deck colour; the other three are dimmed. Clicking a tile switches the edited deck without opening Deep Edit.
- **Master / Transition / Global pages** keep one large monitor, now with the same pulsing frame.
- **Super Link checkboxes removed from the Macros tab**: link toggles remain on the deck FX cells and the Parameters panel (same state).

### Edit Bay Tab Row (`PerformanceDeepEditBay.kt`, `PerformanceBrowseBay.kt`)
- **One tab row instead of Browse / View Params**: the Edit bay now has `Edit | SRC | Chain | FX1 | FX2 | FX3` tabs (`TRANS` replaces `SRC` on Master). Jump straight between editing a deck's parameters and picking its source, FX chain or any single FX slot. The separate Chain/FX1/FX2/FX3 buttons inside FX Browse are gone.

### Edit Row Keeps Its Height (`PerformanceMatrixPanel.kt`)
- **No more taller Edit row**: the open row is the same height as in Perform. The selected knob's highlight box now extends below the row and its **Learn** button sits beside the bay's tab row instead of adding a row of its own height.

### Macro Knob Values Shown in Real Units (`MacroKnobWidget.kt`, `PerformanceMatrixPanel.kt`, `MacroBindingInspector.kt`)
- **One scale for the user**: Knob tooltips and the Deep Edit inspector now show the bound parameter's real value (e.g. Zoom `5.00` on a `0.10 - 5.00` binding) with the normalized position as a percentage, `ZOOM: 5.00 (100%)`. Previously the knob face showed `5` while the tooltip and `Val:` line showed the raw `1.00`. Unbound knobs show the raw 0-1 value.
- **Removed the `Val:` line under Deep Edit knobs**: the knob face now always shows the value while a row is in Deep Edit (hover-only elsewhere), and the row's Deep Edit extra height shrinks by one caption line.

### Reordered Deck SRC & FX Controls, Hybrid Focus Mode & Auto-Switch to FX (`PerformanceDeckControls.kt`, `PerformanceMasterControls.kt`, `FxChainHeader.kt`, `PerfRowLayoutTest.kt`, `DeckRowMetrics`, docs)
- **Symmetric Control Flow**: Reordered the left control blocks on Deck rows to achieve vertical alignment and parallel control layout between Row 1 (Visual Source) and Row 2 (Insert FX):
  - Row 1 (SRC): `[SRC]` mode pill → `[⋮]` kebab → `[source]` badge → `[Save]` → `[◀]` prev → `[▶]` next → `[⏏]` eject.
  - Row 2 (FX Group Mode): `[FX]` mode pill → `[⋮]` kebab → `[chain]` name → `[Save]` → `[◀]` prev → `[▶]` next → `[1][2][3]` slot pills.
- **Auto-Switch to FX on Slot Focus**: Activating slot pills `[1]`, `[2]`, or `[3]` when the row is currently driving Visual Source automatically switches the row to `FX`, instantly binding the 4 macro knobs to the focused effect parameters.
- **Streamlined Hybrid Focus Mode**: Reordered Focus Mode to `[FX]` → `[⋮]` → `[Focused Effect Name ▾]` → `[◀ Px/y ▶]` (multi-page) → `[1][2][3]`. The dedicated `[◀ CHAIN]` button was removed in favor of clicking the active slot pill a second time to exit or pressing `Escape`. Removed the dot (`●`) indicator from focused slot pills in favor of clean blue active pill styling. The focused effect name button dynamically expands to fill freed row space, and clicking it opens inline FX Browse directly for that slot.
- **Removed PlayQueue Status Text & Matched Glyphs**: Removed the middle queue status text (`n/m`) from Row 1 queue navigation and updated previous/next buttons to use unified `◀` and `▶` glyphs matching Row 2.
- **Focus Mode & PV Consistency**: Deck PV's `[PREVIEW]` badge spans `56f` and `calculateFocusedNameWidth` guarantees exact `maxW` matching with zero layout drift.

### Performance Matrix Title Badge Unification & Row Length Alignment (`PerformanceMatrixPanel.kt`, `PerfRowLayoutTest.kt`, `docs/developer/ui.md`)
- **Uniform 42px Title Badge Width**: Standardized all row title badges to a uniform 42px width across both DECKS and MASTER tabs (`masterTabBadgeW = 42f`, matching `deckBadgeW = 42f`).
- **Standardized Badge Labels**: Updated MASTER tab badges to concise, clear acronyms:
  - Master: `"M"` (rendered in `UITheme.FontLevel.H1`)
  - Transitions: `"TR"` (rendered in `UITheme.FontLevel.H1`)
  - Clock: `"CLK"` (rendered in `UITheme.FontLevel.H2`)
  - FX Wet/Dry: `"W/D"` (rendered in `UITheme.FontLevel.H2`)
- **Descriptive Badge Unit Tooltips**: Added informative two-line unit tooltips to all title badges across both tabs explaining their role and controls (e.g. `"Master Unit\nConfigure Master parameters and FX"`, `"Transitions Unit\nConfigure video crossfader and transition shaders"`, `"Clock Unit\nConfigure tempo, BPM, synchronization, and Global macros"`, `"FX Wet/Dry Unit\nConfigure per-deck FX wet/dry send levels"`, and `"$deckLabel Unit\nConfigure $deckLabel video source and FX"`).
- **Master FX and MIX Row Length Alignment**: With identical 42px badges and 6px gap, Master row controls start at the exact same horizontal position (`badgeX + 48f`) as Deck rows. Sized Master controls to `masterRowW = DeckRowMetrics.row1Width(ctrlH, deckComboW)`, ensuring both Master `[FX]` and `[MIX]` rows match the exact length and right-edge horizontal alignment of the deck rows' FX row.
- **Dedicated Transitions Row Width**: Maintained `transRowW = maxOf(deckRow1W, (gridW * 0.38f).coerceAtMost(420f))` specifically for the Transitions crossfader row, preventing crossfader reservations from stretching the Master row.

### Deck FX Row Stepper Arrows Linked to Live FX Queues (`FxChainHeader.kt`, `FxQueueEngine.kt`, `PerformanceDeckControls.kt`, `PerformanceMasterControls.kt`, `PerfRowLayoutTest.kt`, `FXQueueManagerTest.kt`, `docs/user_guide/performance_controls.md`, `DECISIONS.md`)
- **Live FX Queue Navigation**: The `◀` / `▶` stepper arrows on Deck rows now step through the live FX queue (`FXQueueManager` for Decks A & B, `FXBgQueueManager` for Deck BG) instead of traversing disk folders.
- **Deterministic Per-Deck Targeting**: Clicking `◀` or `▶` on Deck A or Deck B applies the queued FX item directly and deterministically to the clicked deck via `explicitTargetDeck`, rather than following the crossfader position.
- **Empty Queue Disabled State**: When the corresponding FX queue is empty, the arrows render disabled (`ImGui.beginDisabled(true)`) with an informative hover tooltip (`"FX Queue is empty. Add items from the Library."` / `"BG FX Queue is empty. Add items from the Library."`).
- **Omitted on PV & Master FX**: Omitted `◀` and `▶` buttons from Deck PV and Master FX rows, allowing the chain name button to expand while keeping row width and kebab button (`⋮`) alignment identical across all decks.

### Standardized Interactive Control Tooltip Formatting & Hierarchy (`TooltipHelper.kt`, `MacroKnobWidget.kt`, `TooltipHelperTest.kt`, `docs/developer/ui.md`, `DECISIONS.md`)
- **Visual Section Chunking**: Separated control tooltips into three clearly delineated semantic tiers using blank lines (`\n\n`) to eliminate run-on sentences:
  1. *Header & Context*: Label, value readout, active status/learning indicators, and parameter routing (`Bound to: ...`).
  2. *Interactive Actions*: Bulleted (`•`) list of user gestures in standard canonical order.
  3. *Integrations*: OSC address and MIDI binding endpoints.
- **Canonical Action Ordering**: Standardized mouse and keyboard interactions into a consistent continuous-to-discrete sequence: `Drag` → `Shift-drag` → `Scroll` → `Left-click` → `Double-click` → `Middle-click` → `Right-click`.
- **`ControlTooltipBuilder` DSL**: Introduced `ControlTooltipBuilder`, `buildControlTooltip { ... }`, and `controlTooltip { ... }` in `TooltipHelper.kt` for type-safe, ergonomic, and consistent tooltip authoring across all UI controls.
- **Macro Knob Tooltip Modernization**: Updated rotary knobs in `MacroKnobWidget.kt` to use the new builder, providing clear vertical line breaks and bullet points for all value-adjustment, inspection, and learn actions.

### Macro Knob DAW Ergonomics: Shift-Drag Fine Tuning, Bipolar/Endless Meter Modes & Direct Numeric Entry (`MacroKnobWidget.kt`, `PerfKnobSpec.kt`, `PerformanceMatrixPanel.kt`, `MacroKnobWidgetTest.kt`, `macros_and_rack.md`)
- **Shift-Drag Fine-Tuning**: Holding Shift while dragging a Macro Knob scales the sweep distance by 6x (`FINE_SWEEP_MULTIPLIER = 6f`, 1200px full sweep vs 200px default) for surgical decimal adjustments. Smoothly re-anchors origin when Shift is pressed or released mid-drag to prevent cursor jump.
- **Bipolar & Endless Meter Modes**: Added `MeterType` support to `MacroKnobWidget`:
  - **Bipolar**: Displays a center notch at 12 o'clock (noon) and sweeps active arc left (negative) or right (positive) from noon. Automatically wires in Focus Mode to focused FX and deck parameters with negative minimums (`param.meterType == MeterType.BIPOLAR`). Middle-clicking resets to 0.5 (neutral center).
  - **Endless**: Continuous 360° circle where 0 and 1 meet at 6 o'clock straight down, rendering a continuous rim with 360° needle rotation for angle, hue, and rotational parameters (`MeterType.ENDLESS`).
- **Double-Click Direct Numeric Entry**: Double-clicking any macro knob opens an inline text box centered on the knob face. Commits on Enter or click-away and cancels on Escape. Automatically scales entered values to the parameter's actual range when bound (e.g. typing `2.5` for Zoom [0.1..5.0] maps correctly), or normalized 0..1 when unbound.
- **Subtle Center Value Readout**: Displays formatted live parameter values inside the knob face on hover/drag when no authored overlay is active.

### Deck & Transitions Row Randomize Dice Relocated to Right Wing (`PerformanceDeckControls.kt`, `PerformanceTransitionsControls.kt`, `PerformanceMatrixPanel.kt`, `PerfRowLayoutTest.kt`, `docs/developer/ui.md`, `docs/user_guide/macros_and_rack.md`, `DECISIONS.md`)
- **Semantic Affordance Alignment**: Moved the randomize die button (`Icons.DICES`) from the left wing's Visual Source row (Row 1) in Deck rows to the right wing, positioning it on Row 1 directly above the persistent `[BYPASS]` button on Row 2.
- **Transitions Row Parity**: Relocated the Transitions row randomize die button from Line 1 left controls to the right wing at `row1Y` (`width = 56f`), expanding room for the transition picker button and providing uniform right-wing dice placement across all rows.
- **Whole-Deck Randomization Clarity**: Reflects that randomizing a deck affects modulators and base values across both the Visual Generator and Insert FX, rather than only visual source parameters.
- **Vertical Button Symmetry**: Both the randomize die button and BYPASS button share identical width (`56f`) on the right wing, creating a clean stacked two-button column.
- **Left Wing Streamlining**: Removed the die button from Row 1 left controls, transitioning directly from Eject to Queue Navigation (`< N/Total >` / `[PREVIEW]`) and updating `DeckRowMetrics.row1Width`.

### Performance Row Edit Gear Button Inset (`PerformanceMatrixPanel.kt`)
- **Row Border Overlap Clearance**: Inset the icon-only Deep Edit gear disclosure button in performance rows (Decks A, B, BG, PV, Master, Transitions) 2px to the right (`gearShiftX = 2f`). This eliminates visual overlap with the colored 2px outer border of the row box while preserving clean 4px control spacing to the adjacent mode toggle pill.

### FX Chain Dirty State Restricted to FX Changes and Reordering (`FxChain.kt`, `FxChainDirtyAndSteppingTest.kt`, `preset_management.md`, `DECISIONS.md`)
- **Superknob & Parameter Dirty Immunity**: Turning the Superknob or tweaking effect parameters / metaknobs in deck rows no longer marks the FX chain dirty.
- **Structural Dirty Tracking**: `FxChain.computeIsDirty()` now triggers dirty state (`•` dot indicator and alert-colored Save button) only when effects in the chain are added, removed, or replaced, or when their slot order changes.

### Deck Row Left Controls Alignment, FX Row Save Glyph & Expanded Knob Width (`PerformanceDeckControls.kt`, `FxChainHeader.kt`, `PerfRowLayoutTest.kt`, `docs/developer/ui.md`, `DECISIONS.md`)
- **Kebab Alignment (FX & SRC Rows)**: Eliminated trailing growth slack (48px) from `DeckRowMetrics.row1Width` and bound Row 2's FX chain header width directly to Row 1 (`DeckRowMetrics.row1Width(ctrlH, comboW)`), perfectly aligning the kebab (`⋮`) menu buttons of both rows to the same vertical column.
- **FX Row Save Button Glyph**: Replaced the text `"Save"` button (42px) in `FxChainHeader.kt` with a compact `${Icons.SAVE}` icon glyph matching `ctrlH` (24px/21px), mirroring the Save button style and width from the SRC row.
- **Deck PV Badge Alignment**: Deck PV's `[PREVIEW]` badge now expands to match the queue navigation width (`maxOf(queueNavW, PV_BADGE_W)`), ensuring Deck PV's kebab button lines up identically with Decks A, B, and BG.
- **Reclaimed Horizontal Space for Knobs**: Removing the 48px trailing slack from `deckRow1W` reduces `leftW` in `PerfRowGeometry`, expanding the available horizontal width for the knob cluster and allowing the macro knobs to render larger across all performance rows.

### OSC Learn/Clear Menu Parity, Shared Armed-Pulse Border, Movement-Threshold Binding, and Debounced Profile Saves (`TangoPalette.kt`, `OscLearnState.kt`, `OscPreferencesPanel.kt`, `ParametersRenderer.kt`, `CustomRangeSlider.kt`, `BeatDivisionSlider.kt`, `PerformanceDeckControls.kt`, `PerformanceTransitionsControls.kt`, `OscMappingManagerTest.kt`, `performance_controls.md`)
- **"Clear OSC Mapping" Everywhere "Learn OSC" Exists**: Every right-click Learn OSC menu now also offers a matching Clear OSC Mapping item — extended to the deck/BG queue nav buttons (`PerformanceDeckControls.kt`) and the transition queue nav buttons (`PerformanceTransitionsControls.kt`), which previously had no way to remove an OSC binding without opening Preferences. `CustomRangeSlider.kt`'s two context menus (min/max bound labels and the main slider) and `BeatDivisionSlider.kt` gained Clear items for both MIDI and OSC, having previously had neither.
- **Shared Amber "Armed" Pulse Border (`TangoPalette.drawOscLearnPulseBorder`)**: Extracted the pulsing-amber-outline formula duplicated across `CustomRangeSlider.kt` and `BeatDivisionSlider.kt` into a single `TangoPalette` helper, then wired it into every control that previously had no OSC-armed visual feedback: deck/BG queue nav buttons, transition queue nav buttons, the Transitions crossfader and fade-speed badge, and the Parameters grid's VALUE cell (which previously pulsed only for Macro Learn, not OSC Learn).
- **Movement-Threshold OSC Learn Binding**: `OscLearnState` no longer binds to the very first inbound packet while armed. It now records the first-seen (address, value) pair as a baseline and only completes the binding once a later packet from the *same* address moves by ≥0.05 from that baseline — guarding against a TouchOSC page-change/connect-time sync burst or accelerometer noise accidentally claiming the binding. Non-numeric messages (bangs, strings) still bind immediately since there's no value to threshold.
- **Debounced OSC Mapping Profile Saves**: The Min/Max and Slew `dragFloat` controls in the OSC Controls Preferences mapping table were calling `OscMappingManager.saveActiveProfile()` (a synchronous file write) on every render frame during a drag. They now update the in-memory mapping every frame for responsiveness but only persist to disk via `ImGui.isItemDeactivatedAfterEdit()`, i.e. once per drag gesture — matching how the Invert checkbox, Takeover combo, and Trash button already behaved. (`UITheme.kt`, `UIThemeStyler.kt`, `LibraryPanel.kt`, `PerformanceMatrixPanel.kt`, `PerformanceDeckControls.kt`, `PerformanceMasterControls.kt`, `FxChainHeader.kt`, `PreferencesPanel.kt`, `CustomRangeSlider.kt`, `MenuBar.kt`, `Column3HeaderToggle.kt`, `MixerPanel.kt`, `BrowserDeckButtons.kt`, `BrowserRowMoreButton.kt`, `ThemeTest.kt`, `docs/developer/ui.md`)
- **Direct Sunlight & Glare Resistance**: Added `ORANGE_SUNSHINE`, a daytime high-contrast theme engineered for outdoor festival and direct summer sunlight environments where dark themes turn displays into mirrors. Features chalk off-white surfaces (`#F6F7F9` window background, `#FFFFFF` crisp frame wells), high-contrast jet-black typography (`#0F1115` > 14:1 contrast ratio), and solid dark slate borders (`#343A40`) so controls remain sharply delineated under heavy ambient glare and through polarized sunglasses.
- **Tango Orange Accent & Deck Identity Preservation**: Uses Tango Orange (`#F57900` / `#CE5C00`) as its primary active accent for sliders, checkmarks, and active buttons while preserving the exact canonical `TangoPalette` deck colors (Deck A Orange, Deck B Sky Blue, Deck BG Chameleon, Deck PV Plum) across all badges, strips, and monitor outlines.
- **Contrast Remediation Across All UI Elements**: Eliminated dark-mode hardcoded color literals across all primary panels when running under `ORANGE_SUNSHINE`:
  - **FX Slot Focus Pills & Controls (`FxChainHeader.kt`)**: Slot focus buttons `[1] [2] [3]` on each deck's FX row now use light theme buttons with dark slate numbers (focused slots render in vibrant Tango Orange with white text); `[Save]` and chain name dropdowns adopt theme-adaptive colors and contrast.
  - **Preferences Panel (`PreferencesPanel.kt`)**: Left category navigation sidebar buttons (`General`, `Shader Locations`, `Video & Display`, etc.) dynamically render with high-contrast text and bright Tango Orange active tabs with crisp white text; header text, category breadcrumbs, informational captions, and update status readouts use daylight-legible Tango palette tones.
  - **Custom Range Sliders (`CustomRangeSlider.kt`)**: Inactive slider tracks and handles across Preferences (Font Size, FX Swap Fade) and parameter modulation adopt light gray tracks and dark slate handles with bright Tango Orange active ranges.
  - **Library Panel**: Mode toggles (`Sources`, `FX`, `Trans`) adopt theme-aware button and text styling; container child panels render on clean white backgrounds with dark borders.
  - **Performance Matrix Panel**: Replaced low-contrast gray strip knob captions (`WARP`, `SWIRL`, `SPEED`, etc.) and value readouts with theme text tokens (`ImGuiCol.Text` and `ImGuiCol.TextDisabled`); made `[DECKS]` and `[MASTER]` tab buttons theme-adaptive.
  - **Performance Deck Controls & Master Controls**: Generator/preset badges (`+ Source`, `active preset`), Deck PV `[PREVIEW]` badge, and Master `Deck Alphas & Master` badges dynamically adapt to stark white wells with dark slate borders and jet-black text; Eject, Randomize, and 100% Reset buttons adopt theme-adaptive styling.
  - **Menu Bar Telemetry**: Switched CPU, DSP, FPS, and FBO stats to dark Tango status colors (`TangoPalette.ACTIVE.dark`, `ALERT.dark`, `DANGER.normal`, and `NEUTRAL_DARK.dark`) for clear outdoor visibility against the light menu bar.
  - **Column 3 & Mixer**: `[MIXER | MACROS]` header toggle renders crisp slate borders and legible text on unselected states; Mixer crossfader container, track line, and snap badges adopt theme-aware backgrounds and high-contrast tick marks.
  - **Browser Deck Buttons & Menus**: Toolbar queue buttons (`Q`, `BGQ`) and 3-dot row menus use dark charcoal (`#2E3436` / `#555753`) rather than washed-out white.
- **Theme Picker Selection**: Available directly alongside `Grey Acid` in **Preferences → Theme** with seamless hot-reloading on change.

### Button Text Now Stays Legible on Light Backgrounds (`TangoPalette.kt`, `TempoSyncPanel.kt`, `MenuBar.kt`, `FxChainHeader.kt`, `AudioModulatorSection.kt`, `BroadcastPreferencesPanel.kt`, `Lfo2Section.kt`, `MidiModulatorSection.kt`, `MidiPreferencesPanel.kt`, `ModulatorHeaderRow.kt`, `OscPreferencesPanel.kt`, `ParametersTabs.kt`, `PerformanceClockControls.kt`, `PerformanceTransitionsControls.kt`, `PropertiesPanel.kt`, `docs/developer/ui.md`)
- **New `TangoPalette.inkFor(vararg backgrounds)`**: picks near-black or near-white ink from a background's perceptual luminance (0.55 threshold), matching how Mixxx's Tango skin pairs dark text with its light hues rather than outlining labels. Fixed the TAP tempo button's "armed" state (`TempoSyncPanel.kt`) showing white text against increasingly bright Butter-yellow hover/press backgrounds, then swept every other custom `ImGuiCol.Button` color push app-wide (broadcast/link/ISF status pills, MIDI/OSC learn buttons, modulator bypass and source-mode buttons, deck/CV parameter sub-tabs, transitions auto-fade and clock TAP/LINK buttons) for the same class of bug -- any button whose background is switched away from the app's default dark surface now pushes a matching `ImGuiCol.Text` instead of inheriting the global off-white default.

### Performance Matrix Row Title Badge Height Refinement (`PerformanceMatrixPanel.kt`, `docs/developer/ui.md`)
- **Compact Badge Box Height**: Reduced the vertical height of the row title badges (`A`, `B`, `BG`, `PV`, `MASTER`, `TRANS`, `CLOCK`, `WET/DRY`) by ~50% (`badgeH = ((row2YFinal + ctrlH) - boxTopY) * 0.5f`), tightening vertical padding around the label text and creating a clean, compact top-left corner header tab.

### Full Tango Desktop Project Palette Is Now the Single Source for All UI Color (`TangoPalette.kt`, `BrowserDeckButtons.kt`, `PerformanceUiContext.kt`, `UIThemeStyler.kt`, `FxChainHeader.kt`, `FxSlotCell.kt`, `TempoSyncPanel.kt`, `MixerPanel.kt`, `MacroKnobWidget.kt`, `MenuBar.kt`)
- **New `TangoPalette.kt`**: Reproduces the actual Tango Desktop Project palette (8 hues x light/normal/dark — Butter, Orange, Chocolate, Chameleon, Sky Blue, Plum, Scarlet Red, Aluminium 1/2 — plus Mixxx's own sync/link cyan extension) as the single source for every accent and status color in the app. Each hue is assigned to exactly one role so a deck's color and a status meaning never collide.
- **Deck accents corrected to exact Tango hex**: Deck A → Orange `#F57900` (was `#FF7F00`), Deck B → Sky Blue `#3465A4` (was `#0099FF`), Deck BG → Chameleon green `#73D216` (unchanged, matching Mixxx's own Deck 3 -- Chocolate was tried first but reads as near-identical to Orange, the opposite of the goal), Deck PV → Plum `#75507B` (was `#AD7FA8`). `BrowserDeckButtons.kt` and `PerformanceUiContext.kt` remain the two canonical sources of truth for every per-deck accent (badges, monitor tile borders, crossfader snap badges, Deep Edit tab colors, Performance Matrix row accents, macro knob rings, FX slot/param cell strips), now both reading from `TangoPalette`.
- **Status roles unified app-wide**: Chameleon green = active/on/playing (toggle pills, LIVE/connected badges) -- intentionally also Deck BG's accent, judged low-risk since the two rarely appear ambiguously side by side; Butter amber = alert/unsaved/dirty/caution (tap tempo button, FX chain dirty markers, connecting/searching badges); Scarlet red = danger/bypassed/error/clipping (FX bypass, broadcast error, dropped-frame counter); the existing sync cyan = MIDI learn/Ableton Link/focus mode (FX chain focus mode, macro knob learn ring, ISF scan/Link status pills, Performance Matrix Transitions row). The Performance Matrix's FX Wet/Dry row uses Chocolate so it doesn't read as a lighter/darker copy of the cyan Transitions row beside it. Replaces ad hoc, sometimes off-palette RGB literals scattered per-widget (e.g. the Master fader's mint accent, and the FX chain header's orange focus button, which collided with Deck A's color).
- **`ColorTunerPanel.kt` removed**: Was a live dev tool for hand-dialing the 6 now-removed themes' palettes; with only Grey Acid remaining and now fully Tango-sourced, it served no further purpose. Removed the panel, its "Color" menu item, and its tests.

### FFmpeg Hardware Encoder Discovery Probe Optimization (`FFmpegProcessPipe.kt`, `ExportArchitectureTest.kt`)
- **Restricted Hardware Encoder Probes**: Restricted `FFmpegProcessPipe`'s functional hardware encoder probe loop (`isEncoderFunctional`) to strictly candidate hardware encoders actually supported and evaluated by Liquid LSD (`h264_nvenc`, `h264_qsv`, `h264_amf`, `h264_videotoolbox`, `hevc_nvenc`, `hevc_qsv`, `hevc_amf`, `hevc_videotoolbox`) instead of probing every system encoder.
- **25x–30x Test Speedup**: Eliminated over 200 redundant FFmpeg subprocess spawns on audio and subtitle encoders during export startup and architecture testing, reducing `ExportArchitectureTest` runtime from ~31s down to ~2s.

### Grey Acid Is Now the Only Theme (`UITheme.kt`, `UIThemeStyler.kt`)
- **Removed Themes**: Removed `DARK_SOLARIZED`, `LIGHT_SOLARIZED`, `DARK_LUNARIZED`, `LIGHT_LUNARIZED`, `NEON`, and `BORING` (along with the Neon animated background gradient and BORING's slate-teal list/dropdown styling), leaving a single built-in theme. Existing saved preferences referencing a removed theme safely fall back to `GREY_ACID` on load. The theme picker combo in Preferences now shows a single entry.
- **New Grey Acid Theme (new default)**: Added `GREY_ACID`, reproducing the Mixxx Tango theme's charcoal/panel-gray neutrals (`#1A1A1A`, `#2B2B2B`, `#3C3B37`, `#444444`, `#3E3D3A`, `#555753`, `#D3D7CF`, `#888A85`) with the Tango sync/link cyan (`#06AFDF` / `#34E2E2`) as its sole accent for sliders, checkmarks, and active buttons/headers.

### Compact Performance Matrix Title Badges Merged with Row Corner (`PerformanceMatrixPanel.kt`, `PerfRowGeometry.kt`, `PerfRowLayoutTest.kt`, `docs/developer/ui.md`)
- **Top-Left Corner Integration**: Relocated row title badges (`A`, `B`, `BG`, `PV`, `MASTER`, `TRANS`, `CLOCK`, `WET/DRY`) to flush against the row card's top-left corner (`boxX1`, `boxTopY`). The badge's top-left corner matches the row container's 8px rounding (`ImDrawFlags.RoundCornersTopLeft`), and its bottom-right corner has smooth 8px rounding (`ImDrawFlags.RoundCornersBottomRight`) while vertically spanning to the baseline of the row's 2-line controls (`(row2YFinal + ctrlH) - boxTopY`).
- **Reclaimed Horizontal Space**: Reclaimed the 6px outer padding gap on the left and tightened badge widths (deck badges: 54px → 42px; master tab badges: 90px → 78px), saving ~18px of horizontal width per row for expanded controls and knob clusters.
- **Drop Target Alignment**: Updated drag-and-drop targets on Deck, Master, and Transitions badges to accurately match the new top-left corner coordinates and dimensions.
### Persistent EDIT and FX Buttons with Shared SRC/FX Hitbox (`RackUnit.kt`, `FxChainHeader.kt`, `PerformanceDeckControls.kt`, `PerformanceMasterControls.kt`, `PerformanceMatrixPanel.kt`, `PerformanceUiContext.kt`)
- **Persistent `[EDIT]` Button**: Replaced the alternating `[Edit]` / `[Collapse]` button in the top-right corner of rack rows with a persistent `[EDIT]` button. When active (Deep Edit open), it displays a green fill (`#33BF59`) with black text; when inactive (collapsed), it displays a dark neutral fill (`#232833`) with off-white text (`#E0E0E6`).
- **Persistent `[FX]` Button**: Replaced the `[FX ON]` / `[BYPASS]` button on the right side of Deck rows and the Master row with a persistent `[FX]` button, using the identical active green / inactive dark toggle styling.
- **Unified `[SRC]` / `[FX]` Hitbox on Deck Rows**: Unified the left-side `[SRC]` and `[FX]` mode pills into a single combined bounding-box hitbox covering both pills and the vertical gap between them. Clicking anywhere in the combined area toggles between Visual Source (`SRC`) and Insert FX (`FX`). The active mode pill is rendered in green with black text, while the inactive mode pill is rendered in dark neutral with off-white text.
- **Unified `[MIX]` / `[FX]` Hitbox on Master Row**: Applied the same unified hitbox and active/inactive toggle styling to the `[MIX]` and `[FX]` mode pills on the Master row.

### Streamline Mixer Panel: Transition Button, Deck Save/Eject Buttons, and Preset Boxes Removed (`MixerPanel.kt`, `DeckControlPanel.kt`, `MixerLayout.kt`, `UIManager.kt`)
- **Transition Selector Button Removed**: Removed the `Icons.SETTINGS [Transition Name]` button beside Deck B on the crossfader row. Deck B's badge is now aligned flush to the right edge, centering and stretching the crossfader slider symmetrically across the strip between `[A]` and `[B]`. Transitions can be selected via Deep Edit, Performance Transitions Controls, or asset drag-and-drop onto the crossfader track.
- **Deck Save & Eject Buttons Removed**: Removed the top toolbar button row (`drawDeckButtonRow` — Save and Eject) across all four decks (`Deck A`, `Deck B`, `Deck BG`, `Deck PV`). Presets can be saved using `Ctrl+S` / `Cmd+S`, `Ctrl+Shift+S`, or the Gen Browse Save button.
- **Deck Preset Boxes Removed**: Removed the full-width active preset name bars (`drawDeckPresetRow`) from all four decks. Active preset and generator names remain visible in the Deep Edit header and Gen Browse header.
- **Maximized Deck Preview Video Monitors**: Set `DeckTileMetrics.bottomBarHeight` and `deckPreviewNonImageHeight` to `0f`, eliminating non-image vertical chrome and allowing `MixerLayoutCalculator` to render the 2x2 deck video monitors at maximum size.

### Performance Deep Edit Card Background & Scrollbar Margin Refinement (`PerformanceDeepEditBay.kt`)
- **Deck-Colored Card Framing**: Added a deck-colored card background and bounding box behind the Performance Deep Edit Bay header and parameter grid, flushing against the side rail and top tab row to eliminate dead gaps and provide clean visual grouping.
- **Dynamic Scrollbar Margin Calculation**: Updated `deepEditParamsWidth` to dynamically reserve scrollbar width plus a tight breathing margin (`ImGui.getStyle().scrollbarSize + 3.5f`) instead of a fixed margin, avoiding horizontal clipping or excess whitespace.

### Parameter Grid Kebab Repositioned Left of VAL Column (`ParameterGridHeaders.kt`, `ParametersTabs.kt`, `PerformanceDeepEditBay.kt`)
- **Column Settings Kebab Moved**: The `⋮` kebab menu that toggles the `MIDI`/`LFO`/`SEQ`/`AUD` columns and modulator engines now sits immediately left of the `VAL` column header, pixel-aligned with the row kebabs (`BrowserRowMoreButton`) below it, instead of trailing off the right edge of the grid.
- **Narrower Deep Edit Bay**: Removing the trailing kebab margin shrinks Deep Edit's minimum required width by ~20px.
- **Tighter Section Tabs**: Halved the `[SRC]`/`[FX]`/`[CTRL]`/`[TRANS]` section-tab button padding and minimum width so the Mixer tab's three tabs (`CTRL`/`FX`/`TRANS`) still fit cleanly beside the relocated kebab.

### Multi-Select Category Dropdown in Shader & FX Browser (`ShaderPickerPopup.kt`, `PerformanceBrowseBay.kt`)
- **Multi-Select Category Dropdown**: Replaced the horizontal scrolling category chips row in the Performance row Browse bay (`ShaderPickerPopup.kt`) with a compact `ImGui.beginCombo` multi-select dropdown.
- **Top Toolbar Integration**: Positioned the category dropdown directly beside the search bar (`[Search Input] [Category Dropdown ▾] [ ⋮ ]`), reclaiming 32px of vertical space for the shader results table in compact rack bays.
- **Native Checkbox Toggling**: Renders category options with native vector checkboxes (`ImGui.checkbox`) using zero per-frame heap allocations. Features exclusive "All Categories" clearing/fallback, dynamic summary preview (`"All Categories"`, `"Color Adjustment"`, `"N Categories"`), active filter hover tooltip, and clean grouping of `★ Favorites` and `Saved FX` above standard shader categories.

### Parameter Panel & Browse Panels Font Size Harmonization (`UITheme.kt`, `ParametersRenderer.kt`, `PerformanceDeepEditBay.kt`, `ParametersTabs.kt`, `ShaderPickerPopup.kt`, `PerformanceBrowseBay.kt`, `PresetListPanel.kt`, `FXBrowserPanel.kt`, `TransitionBrowserPanel.kt`)
- **Consistent 18px Typography**: Scaled parameter labels in the Parameter Panel (Deep Edit parameter grid) and item rows/controls in the Browse Panels (inline source/FX/transition pickers and Library browser search inputs) to match the **18px** font size used by tooltips and dropdown menus (`UITheme.FONT_TOOLTIP` / `UITheme.FontLevel.TOOLTIP`).
- **Semantic Text Helpers**: Added `session.uiTheme.tooltip(text)` and `tooltipColored(r, g, b, a, text)` to `UITheme.kt` for clean 18px typography rendering.
- **Label Column Widening**: Expanded `PerformanceDeepEditBay.DEEP_EDIT_LABEL_COL_W` from 160px to 185px, ensuring parameter names have comfortable clearance beside row kebab menu buttons and modulator cells without truncation.
- **Browse Panel Scaling**: Wrapped `ShaderPickerPopup.drawInline`, `PerformanceBrowseBay` chain lists and FX tabs, and Library search inputs in `UITheme.FontLevel.TOOLTIP`, providing high legibility and visual continuity between browsing, parameter adjustment, and tooltip inspection.

### Library Multi-Selection Support (`MultiSelectionModel.kt`, `PresetListPanel.kt`, `PlaylistEditorPanel.kt`, `QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`, `BrowserActionToolbar.kt`, `LibraryPanel.kt`, `BrowserPopupHandler.kt`)
- Added complete multi-selection support across the Library browser and playlist/queue panels:
  - **Click Modes**: Standard single-click (selects single item, resets multi-selection), **Ctrl+Click** / **Cmd+Click** (toggles individual item selection), and **Shift+Click** (continuous range selection relative to the lead/anchor item across visible list order).
  - **Batch Queuing**: Pressing `Q` or clicking the toolbar `[ Q ]` button enqueues all selected presets into the A/B Play Queue. Pressing `Shift+Q` or clicking `[ BGQ ]` enqueues all selected presets into the Background Queue.
  - **Multi-Item Drag & Drop**: Dragging any item within a multi-selection carries the full set of selected presets (`\n`-delimited asset payload) into playlist insertion slots, live queues, or background queues.
  - **Context Menu & Batch Deletion**: Context menu reflects multi-selection actions (**Add N Presets to Playlist**, **Add N Presets to Queue**, **Delete N Presets...**). Deletion invokes a consolidated confirmation modal detailing all selected targets and cleanly removing deleted files across all active playlists and queues.
  - **Playlist & Queue Management**: Playlists and Queues support index-based multi-selection with batch removal and slot-drop unpacking.

### Library Toolbar's Deck-Load Buttons Removed (`BrowserActionToolbar.kt`, `LibraryPanel.kt`, `ShortcutManager.kt`)
- Removed the `[A]`/`[B]`/`[BG]`/`[PV]` deck-load buttons and their `1`/`2`/`3`/`4` shortcuts from the Library's menu-bar action toolbar — the inline **Browse** panel on each Performance row now covers picking a generator, FX single, or FX chain straight onto a deck, making the toolbar's duplicate path redundant. The `[Q]`/`[BGQ]` queue buttons and their `Q`/`Shift+Q` shortcuts stay, since queuing to the AutoVJ Play/Background queues has no equivalent in Browse.
- **Quick Audition Latch simplified**: The padlock button no longer lets you cycle its target across Deck A/B/BG via the removed buttons — it always previews to Deck PV, which was already its default target.

### Crossfader Relocated to Transitions Row in Performance Matrix (`PerformanceTransitionsControls.kt`, `PerformanceMasterControls.kt`, `PerformanceMatrixPanel.kt`, `ARCHITECTURE.md`, `DECISIONS.md`, `docs/developer/ui.md`)
- **Semantic Alignment**: The A/B crossfader directly drives transition interpolation between Deck A and Deck B. Relocated the crossfader from the Master row to the Transitions row in the Performance Matrix (`MASTER` tab), grouping transition selection, queuing, and crossfade execution together.
- **Two-Line Transitions Row Layout**:
  - **Line 1 (Selection & Stepping)**: Transition picker badge (`[ ⚙ <Name> * ]` opening inline Browse), Transition Queue stepping (`< [N/Total] >`), and randomize transition button (`[🎲]`).
  - **Line 2 (Crossfader Strip)**: `[A]` snap badge, bipolar slider track with drag-and-drop asset support, center snap reset (`[||]`), live amber modulation dot, `[B]` snap badge, auto-crossfade trigger (`[AUTO]` / `[FADING]`), and fade speed button (`[N.Ns]`).
- **Streamlined Master Row**:
  - Freed from the crossfader, the Master row cleanly aligns `[MIX]` and `[FX]` mode pills with Deck rows.
  - In `[MIX]` mode, Line 1 features the `Deck Alphas & Master` badge (opens deep edit parameters on click, right-click opens reset context menu) and a quick `[100%]` reset button (`levelA`, `levelB`, `levelBG`, and `masterLevel` restored to 1.0).
  - In `[FX]` mode, Line 2 houses the Master FX chain header and preset loader, with chain bypass on the right wing.

### Streamline Title Bar & Menu Bar (`MenuBar.kt`, `docs/developer/ui.md`, `docs/developer/beat_sync.md`)
- **Removed Redundant Clock Menu**: Eliminated the dynamic `Clock: <Source>` dropdown menu from the top menu bar. Timing and clock source selection (`MAN` vs `AUDIO`) are accessible with a single click on the Performance MASTER tab's Clock row, and in depth via `Preferences > Tempo & Sync` (`Ctrl+P`).
- **Telemetry HUD Streamlining**: Removed the `BPM` readout and 4-beat phase meter dots from the top-bar hardware telemetry section. Hardware metrics now focus strictly on performance telemetry (`CPU`, `DSP`, `FPS`, `ms`, `FBO`), resolving the category mismatch between hardware load and musical state.
- **Consolidated Timing Controls**: Musical clock state and actions (clock source toggle, Link status, BPM display, 4-beat bar dots, `[TAP]` with MIDI learn, `[RESYNC]`, `[/2]`, `[x2]`, and `[-]` / `[+]` nudges) are unified on the Performance MASTER tab's Clock row, with global keyboard tap tempo (`T`) remaining active application-wide.

### Context-Aware Monitor Clicks & Non-Sticky Edit/Browse Bay (`ParametersState.kt`, `DeckControlPanel.kt`, `MacroPanel.kt`, `MixerPanel.kt`, `PerformanceDeckControls.kt`, `RackUnit.kt`, `PerformanceDeepEditBay.kt`)
- **De-Stickified Bay Mode**: Replaced the per-deck `rackSectionMode` map with a unified global bay mode. Opening a source or FX browser on one deck no longer permanently leaves that deck stuck in Browse mode.
- **Context-Aware Monitor Clicks (`ParametersState.openFromMonitor`)**:
  - When the rack bay is **collapsed**, clicking any confidence monitor (Deck A, B, BG, PV) or preview monitor always opens the **Editor** (`PARAMS`).
  - When the rack bay is **already open**, clicking another deck's monitor **preserves the active mode**: if currently editing, it stays in `PARAMS`; if currently browsing, it stays in `BROWSE` and carries over the active browse target type (`Gen` vs. `FxChain`), enabling rapid multi-deck preset and effect auditioning.
- **Predictable `[Edit]` Button**: Expanding a collapsed rack unit via its `[Edit]` button explicitly opens the parameter editor. Side-tab navigation within Deep Edit stays within Deep Edit.

### External Video Streams Excluded from Presets with Disabled Save UI (`DeckControlPanel.kt`, `PerformanceBrowseBay.kt`, `ParametersKeyboard.kt`, `DeckPresetController.kt`, `PresetManager.kt`, `PresetRepository.kt`, `TooltipHelper.kt`)
- Saving `.lsd` deck presets is now completely disabled when a deck's visual source is an external video stream (`ExternalVideoSource` via Spout2, Syphon, or PipeWire). Live video streams have 0 procedural shader parameters and saving ephemeral server handles can produce dead "ghost" presets. Direct live selection in the Universal Shader Picker remains the recommended live workflow.
- **Visual Button State & Tooltips**: The floppy-disk Save button in both the Deck Control Panel and Gen Browse is visibly dimmed and disabled when an external video stream is active. Hovering the disabled button shows a helpful tooltip: `External video streams (<source name>) cannot be saved as presets.` (implemented via new `allowWhenDisabled` support in `TooltipHelper`).
- **Shortcut & Dirty-Guard Suppression**: Keyboard shortcuts (`Ctrl+S`, `Ctrl+Shift+S`, `Cmd+S`, `Cmd+Shift+S`) ignore external video decks. `PresetManager.isDeckDirty` unconditionally returns `false` for external video streams, preventing spurious "Unsaved Preset Changes" prompt modals when ejecting or switching sources.

### UI Terminology Standardization to Source / SRC (`LibraryPanel.kt`, `PresetListPanel.kt`, `PerformanceDeckControls.kt`, `DeckSourcePicker.kt`, `ParametersTabs.kt`, `ParametersState.kt`)
- Settle on **"Source"** / **"SRC"** as the primary terminology for visual inputs across the application (Library, Performance deck rows, launchpad, subtabs, and documentation), while preserving **"Generators"** and **"External Sources"** as distinct category filters within the Source Picker.
- Library mode toggle changed from `[ Generators ]` to `[ Sources ]`, and PresetListPanel column header updated from "Generators" to "Sources".
- Performance deck row pill and subtabs standardized on `[SRC]`, with tooltips and empty-deck launchpad prompts aligned to refer to visual sources rather than generators.
- Disambiguates visual inputs from audio/CV modulation generators (LFOs, clock generators) and accurately accommodates live external streams (webcams, Spout/Syphon, NDI feeds).

### Deck Row's Generator Badge and Preset Combo Merged Into One Control (`ShaderPickerPopup.kt`, `PerformanceBrowseBay.kt`, `PerformanceDeckControls.kt`, `BrowserPopupHandler.kt`, `LibraryPanel.kt`, `UIManager.kt`)
- A preset is just a generator with its parameter values saved under a name, so a deck row no longer shows two redundant boxes for it. The generator badge and the separate searchable preset dropdown are now a single badge: it shows the active preset's name (or the generator's own name when nothing's been saved), and clicking it opens Gen Browse listing stock generator types **and** saved presets together, always both — the same merge the Library's Generators panel already does.
- Saved-preset rows in Gen Browse get a "⋮" menu (Rename/Edit Tags, Duplicate, Delete), reusing the same `BrowserPopupHandler` actions the Library's Generators panel uses — no more dropping into Library just to rename or delete a preset.
- A floppy-disk **Save / Save As** button now sits at the top of Gen Browse, wired to the same `DeckPresetController.handleSaveDeck` flow already bound to the Mixer's own Save button and Ctrl+Shift+S — saving a preset no longer requires leaving the row.
- `DeckRowMetrics.genBadgeW` absorbs the pixel width the old separate preset combo used to occupy, so the deck row's total reserved width (`row1Width`) is unchanged — merging the two controls didn't shift anything else in the row.
- Fixed a latent bug this surfaced: preset deletion's confirmation modal used to only be drawn from inside `LibraryPanel`, which is skipped entirely while any row is in Deep Edit (Edit view) — exactly when Gen Browse's new Delete action needs it. `BrowserPopupHandler.drawDeleteAssetConfirmationPopup()` now self-triggers and is drawn unconditionally once per frame from `UIManager`, like `SavePresetModal` already was.

### Inline Browse Replaces Modal Shader/FX Chain/Transition Pickers (`PerformanceBrowseBay.kt`, `ShaderPickerPopup.kt`, `PerformanceDeepEditBay.kt`, `FxChainHeader.kt`, `FxSlotCell.kt`, `DeckSourcePicker.kt`, `ParametersState.kt`, `PerformanceDeckControls.kt`, `PerformanceMasterControls.kt`, `PerformanceMatrixPanel.kt`, `PerformanceTransitionsControls.kt`, `ParametersTabs.kt`, `MixerPanel.kt`)
- Clicking a deck's generator badge, an FX chain's name, an FX slot's name, or the active transition's name no longer pops a full-screen modal over the mixer. Each now opens **Browse** content inline in that row's Edit bay — the same place Deep Edit's parameter grid shows, collapsing the other rows exactly like Deep Edit already does, so the mixer and monitors stay visible and interactive the whole time.
- Picking something applies it **immediately and leaves the list open**, so trying several generators, effects, or chains back-to-back doesn't mean reopening a picker each time; Ctrl+Z undoes any one of them individually. Deck source swaps still go through the existing dirty-preset confirmation when applicable.
- A new **Browse ↔ Params** toggle at the top of the bay flips between the picker and that row's normal parameter editor without closing anything — pick a generator, then immediately check its parameters, without leaving the row.
- FX Chain Browse adds **Chain / FX1 / FX2 / FX3** sub-tabs: Chain lists and loads saved whole `.lsdfxchain` files (the same search-and-load list that used to live in a small popup under the chain name), and FX1–FX3 are the per-slot effect pickers, each defaulting to its slot's usual category (e.g. FX1 opens on Color Adjustment).
- `ShaderPickerPopup` is no longer a modal popup; it now draws its search/category-pill/results content inline wherever it's told to (`PerformanceBrowseBay`), reusable across all four Browse targets (deck source, 3 FX slots, transitions).

### Presets Column Renamed to Generators, with Stock Generator Support (`PresetListPanel.kt`, `AssetType.kt`, `LibraryPanel.kt`, `DeckControlPanel.kt`, `PerformanceMatrixPanel.kt`, `UIManager.kt`)
- Library's `[ Presets ]` mode is now `[ Generators ]`. Column 1 merges the 8 bundled stock visual sources (Mandala, Dynamic Spiral, Icosa H3, Domain Warp Fluid, Gyroid Hyperspace, Celestial Engine, Hyper Slice, Chladni Cymatics) alongside saved `.lsd` presets in one filterable list, with a kebab (`[⋮]`) tier filter (**Stock Generators / Saved Presets**) — the same pattern FX and Transitions already use.
- Stock generators load straight to any deck: double-click loads to the inactive deck, right-click offers **Load to Deck A/B/BG/PV**, and dragging onto a deck monitor or the Performance Matrix deck row works too (new `AssetType.SOURCE_STOCK`, a dedicated `PAYLOAD_STOCK_SOURCE` drag payload, routed through `DeckPresetController.changeVisualSourceSafely` so dirty-deck confirmation still applies).
- Unlike stock transitions, stock generators are **not** addable to playlists or the live/background queues — their default parameter values and Metaknob auto-bindings haven't been individually audited yet, so a queued raw generator could silently apply an untested default with no one watching. Loading straight to a deck is fine because the performer is present and can dial it in immediately. The queue restriction lifts once the existing **ISF Binding Audit** roadmap item (`ROADMAP.md`) verifies sensible defaults/bindings for every bundled generator.

### Preferences Transition to Docked 2/3 Workspace Panel (`PreferencesPanel.kt`, `UIManager.kt`, `MenuBar.kt`)
- **Docked Workspace Panel**: Preferences has been transitioned from a floating modal overlay dialog into a docked workspace panel occupying the left ~2/3 of the interface, leaving the Mixer column (Decks A/B, preview monitor, crossfader, and master audio meters) fully visible and interactive on the right.
- **Header Navigation & Shortcuts**: Added a top header bar with breadcrumb navigation (`Preferences › Category`) and an explicit `[✕ Close (Esc)]` button. Integrated into the global `Esc` key hierarchy and `Ctrl+P` toggle.
- **Live Performance Safety**: Performers can configure hardware, audio buffers, tempo sync, and MIDI/OSC mappings while keeping continuous visual feedback of their live show and full manual control over the Mixer.

### Performance Row Knobs Keep Their Size and Position in Every Mode (`PerfRowGeometry.kt`, `PerfKnobSpec.kt`, `PerformanceMatrixPanel.kt`, `PerformanceDeckControls.kt`)
- Switching any Deck row between `[SRC]`, `[FX]` and FX Focus Mode (or the Master row between `[MIX]` and `[FX]`) no longer resizes the knobs on every row of the tab or shifts the switched row's knobs up or down. The layout used to reserve different amounts of space under a knob per mode, and knob size was the minimum across rows in their *current* modes.
- Knob positions now come from one mode-independent `PerfRowGeometry`. Every knob has the same fixed line underneath it, which holds its caption or its FX slot/parameter cell. Captions are drawn at 14px like the FX cells, so text sits at the same height in every mode. Long names end in `…`, with the full name in the tooltip. What each knob shows is resolved separately by `PerfKnobResolver`.
- The deck row's left controls were drawn about 13px wider than the space reserved for them and crowded the first knob. Both now read their widths from `DeckRowMetrics`.
- At 1280×720, knobs settle between the old sizes: a few px smaller than the old all-`[SRC]` size and a few px larger than the old `[FX]` size. They no longer flip between the two.
- New `PerfRowLayoutTest` guards the layout contract. See docs/developer/ui.md §6c.

### Optimized Mixer Monitor Layout & Padding Reduction (`MixerLayout.kt`, `MixerPanel.kt`)
- Reduced side window padding and inter-deck column padding (from 16px to 8px) across the mixer panel.
- All 5 monitors (main master output and 4 deck previews) are now significantly wider and taller, fully utilizing previously unused vertical space at the bottom of the mixer panel while preserving 16:9 aspect ratios.

### Deck Toolbar Split Into Button Row + Preset-Name Row (`DeckControlPanel.kt`, `MixerLayout.kt`)
- Each deck's monitor toolbar previously crammed the Save/Eject buttons and the active preset name into a single shared row. Split into two stacked rows directly above the monitor image: a button row (`drawDeckButtonRow`, with room for more buttons later) and a full-width preset-name row (`drawDeckPresetRow`), using previously-unused vertical space in the mixer strip.
- `MixerLayoutCalculator` now budgets height for both rows per deck, so decks still resize and clamp to the minimum height the same way as before.

### Unified Transition Browser Replaces Stock/Preset Split Columns (`TransitionBrowserPanel.kt`, `LibraryPanel.kt`, `AssetType.kt`, `BrowserPopupHandler.kt`)
- `[ Trans ]` mode's Library Column 1 previously split stock ISF transition shaders and saved `.lsdtrans` presets into two separate side-by-side panels (`StockTransitionListPanel`, `TransitionPresetListPanel`) — the same split `[ FX ]` mode used before its own stock/single/chain unification on 2026-09-18, but never revisited when `[ Trans ]` mode was built four days earlier. The two panels carried independent selection state and duplicated most of their row/search/context-menu logic.
- Merged both into a single filterable `TransitionBrowserPanel` with a kebab (`[⋮]`) tier filter (**Stock Shaders / Saved Presets**), mirroring the FX Browser's pattern. Unlike stock FX filters (load-only), stock transitions retain full parity with saved presets — Apply to Mixer, Add to Live Queue, and Add to Playlist all work on both, since a stock transition has no per-slot state to lose; only Rename/Clone/Delete (file lifecycle) are preset-only.
- **Column layout now matches Presets/FX modes for consistency**: Column 1 is the unified browser, Column 2 is the Transition Playlists Editor (moved from Column 3), Column 3 is the Live Transition Queue (moved from Column 4). Column 4 is left reserved/blank, since Transitions — unlike FX's separate A/B and BG queues — only need one live queue.
- Added `AssetType.TRANSITION_STOCK` and removed the now-redundant `LibraryPanel.SelectionSource.STOCK_TRANSITIONS` / `TRANSITION_PRESETS` (both collapse into the shared `PRESETS` source, same as FX).

### Multi-Select Category Pills in the Shader/FX Picker (`ShaderPickerPopup.kt`)
- The category pill row in the Source, FX slot, and Transition picker popups now supports selecting multiple pills at once (OR-combined) instead of only one at a time. Clicking `All` clears the rest; clicking any other pill toggles it on/off, and deselecting the last active pill falls back to `All`.
- The `★ Favorites` and `Saved FX` pills now compose with tag pills in FX pickers — e.g. `Distortion` + `Saved FX` shows stock Distortion filters alongside every saved single-FX preset.

### Mixxx-Inspired List & Dropdown Readability Redesign (BORING theme) (`UIThemeStyler.kt`, `DropdownStyleHelper.kt`)
- Combo dropdowns, the FX chain browser popup, and every preset/playlist/queue list panel (FX, BG, Transitions, decks) now use a Mixxx-style slate-teal highlight instead of dull dark gray, a taller 26px row height with roomier padding, and crisp white text on the selected row against a softer silver-gray for unselected rows. This is scoped to the BORING theme for now; other themes are unchanged.

### Relative Knob Dragging & Cursor Locking / Restoration (`MacroKnobWidget.kt`, `UIManager.kt`, `Main.kt`, `PreferencesPanel.kt`)
- **Relative Pointer Locking (`GLFW_CURSOR_DISABLED`)**: Dragging a rotary knob now hides the cursor and locks relative mouse motion once motion exceeds a 3px deadzone. Performers can sweep knobs continuously without hitting display boundaries or wandering onto external monitors.
- **Immediate Shift-Drag Locking & Transparent Cursor Masking**: Holding Shift for fine-tuning immediately engages pointer locking and hides the cursor without requiring 3px of travel. Paired `GLFW_CURSOR_DISABLED` with an explicit `ImGui.setMouseCursor(ImGuiMouseCursor.None)` and a transparent 16x16 GLFW cursor buffer, guaranteeing that the cursor image is completely hidden across all Wayland compositors and X11 window managers rather than obscuring the changing value on the knob face.
- **Wayland-Safe Origin Restoration**: On mouse release, the cursor is restored to its exact starting click position. Restoration uses position hints while still in relative mode prior to releasing confinement, guaranteeing compatibility with Linux Wayland compositors (`zwp_pointer_constraints_v1`) as well as X11, macOS, and Windows.
- **Fail-Safe & Interruption Recovery**: If window focus is lost or mouse release occurs outside widget rendering, dragging cleanly aborts and normal cursor mode is forcefully restored.
- **Configurable Preference**: Added a toggle under **Preferences > General > Features** (`Lock cursor to knob while dragging`, enabled by default) with automatic bypass when the performance touch console is active.

### Dedicated Tooltip Font Level & Balanced Font Pushing (`UITheme.kt`, `TooltipHelper.kt`)
- Added `FontLevel.TOOLTIP` (`FONT_BODY + 4f`) to `UITheme` and updated `TooltipHelper` to automatically push the tooltip font (with explicit legacy font size) and style properties before rendering item and general tooltips. Tooltip text now renders crisply at an enhanced scale that stands out clearly from surrounding body text, and pops fonts/styles cleanly.

### Fix: Custom Title Bar Window Controls Right Alignment & Missing FBO Telemetry (`MenuBar.kt`, `WindowLayoutSafetyTest.kt`)
- In frameless mode, the custom window control decorations (Minimize, Maximize/Restore, Close) previously sat with a ~146px gap before the right edge of the screen. This gap occurred because `FBO: N (XMB)` GPU memory telemetry text was included in the right-side total width reservation (`fullLabel`), but its rendering call was inadvertently omitted, and the window control buttons width calculation had an additional 8px discrepancy.
- Custom window control buttons are now pinned directly to `contentRightX`, guaranteeing that the Close button is flush with the right boundary of the title bar across all resolutions.
- Rendered the missing `FBO: %d (%.0fMB)` GPU framebuffer allocation and VRAM estimate in the menu bar telemetry HUD with contextual hover tooltips, and added unit test `testTitleBarDecorationsRightAlignment` in `WindowLayoutSafetyTest.kt`.

### Clean Two-Row Macro Panel Bank Selector Tabs (`MacroPanel.kt`)
- Column 3's MACROS panel bank selector buttons previously crammed all 12 tabs (`A`, `B`, `BG`, `PV`, `TRANS`, `MST`, `A FX`, `B FX`, `BG FX`, `PV FX`, `MST FX`, `GLB`) into a single row, causing severe button squishing and text truncation. The tabs are now arranged into two cleanly aligned rows using a 7-column layout:
  - **Row 1**: `A`, `B`, `BG`, `PV`, `MSTR`, `TRAN`, `GLBL`
  - **Row 2**: `A FX`, `B FX`, `BG FX`, `PV FX`, `MSTR FX`
  Each insert FX button is positioned directly and precisely underneath its corresponding visual generator deck or composite channel. Text renders crisply using the Caption font with compact horizontal padding, eliminating clipping.

### Macro Knob Multi-Axis Drag Support: Vertical and Horizontal (`MacroKnobWidget.kt`, `MacroKnobWidgetTest.kt`)
- In `MacroKnobWidget`, knob value adjustment now supports both vertical and horizontal dragging (dragging up or right increases value, dragging down or left decreases value). This allows knobs positioned near the top of the screen or display edges to be easily adjusted without running out of screen travel.

### Fix: Cascading Indentation of FX Chain Macro Rows in Parameter Editor (`FXChainMacroStrip.kt`, `ParametersRenderer.kt`)
- In the Parameter Editor under **Chain Macro**, the second effect was previously indented to the right of the first effect, and the third effect was indented even further. Because the slot Link checkbox prefix widget moved the ImGui cursor horizontally before `ParametersRenderer.drawParamRow()`, the row's terminal cursor reset inherited the post-checkbox horizontal offset across successive iterations. `FXChainMacroStrip` and `ParametersRenderer` now track and restore `rowStartX` across all effect rows, ensuring all effects render directly underneath each other with consistent alignment.

### Fix: Preferences & Video Export Modals Not Opening from Menus (`PreferencesPanel.kt`, `VideoExportModal.kt`, `UIManager.kt`)
- **Root ID-Stack Popup Deferral**: Fixed an issue where selecting **Clock → Configure Tempo & Link...** (as well as clicking the Ableton Link status pill, beat phase dots, BPM right-click menu, or File → Export Video) failed to open the modal popup. In Dear ImGui, `openPopup()` called from inside menu or child window hierarchies registers the popup under that specific window's ID stack rather than the root window where `beginPopupModal()` evaluates. `PreferencesPanel` and `VideoExportModal` now buffer opening requests via an internal `pendingOpen` latch that invokes `ImGui.openPopup()` directly within `draw()` at the root window level.

### FX Wet/Dry row knobs relabeled to Deck A, Deck B, Deck BG, Deck PV (`MacroEngine.kt`, `SessionSerializer.kt`)
- In the Performance Matrix (`MASTER` tab), the 4 knobs on the `WET/DRY` row are now labeled **Deck A**, **Deck B**, **Deck BG**, and **Deck PV**, replacing legacy names (`SEND A`, `SEND B`, `SEND BG`, `SEND PV`) to clearly indicate the insert FX chain each knob controls. Existing sessions with legacy labels are automatically migrated on restore.

### Clearer Deep Edit controls: `[Edit]` / `[Collapse]` replace the chevron; toolbar `[Close Edit]` removed (`PerformanceMatrixPanel.kt`, `RackUnit.kt`)
- **`[Edit]` / `[Collapse]`**: each row's top-right toggle is now a labeled button reading `Edit` when collapsed and `Collapse` when in Deep Edit, replacing the small `v`/`^` chevron glyph and the separate `▲ Collapse` button that used to sit beside it. One clear control instead of two overlapping ones.
- **Removed the header bar's `[Close Edit]` button**: closing Deep Edit is still available via the row's own `Collapse` button, **Esc**, or **View → Close Deep Edit**.

### Fix: Mandala listed twice in the source picker (`VisualSourceRegistry.kt`)
- The generator picker showed Mandala under General / Root and again as "Shader" in a separate Mandala folder. The second entry was a broken copy: the ISF folder scan picked up Mandala's own `shader.frag` file. The scan now skips shader files inside a source folder that has a `meta.json`, so Mandala appears once.

### Fix: FX slot name double-click and drag (`FxSlotCell.kt`)
- Double-clicking an FX slot's name now enters or exits Focus Mode, and dragging the name onto another slot's name now swaps them. Before, the first click opened the FX picker right away, which blocked both. The picker now opens a moment after a single click, once it's clear the click isn't a double-click or a drag.
- The slot name's tooltip now says what to double-click and drag: the name itself.

### FX slot bypass moves beside the knob; longer FX names (`FxSlotCell.kt`, `PerformanceMatrixPanel.kt`)
- **Bypass beside the knob**: each FX slot's on/off switch is now a power button stacked under the Link button, to the left of the slot's knob. It's row-coloured when on and red when bypassed, and is bigger and easier to hit than the old dot. In Focus Mode the focused slot's bypass sits beside knob 1.
- **Longer effect names**: the slot cell under each knob is now just the effect name. The `◀` / `▶` arrows appear only while you hover the cell, so names get about 48px more room. The mouse wheel over the name still steps through the FX Shortlist, and the right-click menu has new **Previous / Next in Shortlist** items.

### Fix: Uniform Deck Macro Knob Spacing between SRC and FX (`PerformanceMatrixPanel.kt`)
- Toggling a Deck row between `[SRC]` (Visual Generator macros) and `[FX]` (insert FX chain macros) previously caused the macro knobs to jump between a tight center cluster (72–96px) in SRC and full column pitch (`maxColW`) in FX. SRC mode now uses the same column pitch spacing as FX mode, keeping knob positions and column alignments identical across all rows when switching modes.

### Fix: Library FX list empty on first open (`FXBrowserPanel.kt`)
- The Library's FX column showed nothing until you typed in its search box. It now lists every FX as soon as you open it. FX you save and ISF filters that finish loading later also show up right away, without editing the search.

### Row title badges; crossfader moves onto the Master row's [MIX] line (`PerformanceMatrixPanel.kt`, `PerformanceMasterControls.kt`, `PerformanceTransitionsControls.kt`, `PerformanceClockControls.kt`, `PerformanceFxSendsControls.kt`)
- **Same layout for every row**: every Performance row now starts with a title badge spanning both control lines. Deck rows show a large **A**, **B**, **BG** or **PV**, replacing "DECK / A" and "A FX" (the `[SRC]`/`[FX]` pills already show the mode). MASTER-tab rows show **MASTER**, **TRANS**, **WET/DRY** and **CLOCK**. These MASTER-tab titles are a first pass.
- **No more header bars on the MASTER tab**: the Master, Transitions and Clock rows no longer have a full-width bar above their knobs, so MASTER-tab knobs are now the same size as deck knobs. At 1280×720 that's about 44px, up from 20px.
- **Master row**: the crossfader (A/B snaps, track, AUTO, fade time) is now on the `[MIX]` line, left of the knobs, with `[FX]` + the Master FX chain below. The track is shorter, about 150px at 1280 wide. Drop a `.lsdfxchain` on the `MASTER` badge to load Master FX.
- **Transitions row**: the picker and queue navigation sit beside the `TRANS` badge. Drop transition presets or shaders on the picker button.
- **Clock row**: MAN/AUDIO, Link, BPM and beat dots are on the first line; TAP, RESYNC, /2, x2 and −/+ on the second.
- **FX Wet/Dry row**: the separate `FX SENDS` badge is gone, and its tooltip moved to the `WET/DRY` badge. Resync now lines up with the deck rows' FX ON button.
- **Fix**: the Master row's chevron no longer overlaps the fade-time badge.

### FX rows and icon fixes (`PerformanceMatrixPanel.kt`, `MacroKnobWidget.kt`, `FxParamCell.kt`, `FxChainHeader.kt`, `SavePresetModal.kt`, `Icons.kt`)
- **No more `META` under FX knobs**: on a deck or Master row in FX mode, the three slot knobs no longer show a `META` caption. The slot cell right under each knob already names the effect, so the cell moves up into the caption's place. Rows in FX mode need about 17px less height, so knobs can be larger. Focus mode keeps its captions, which are parameter names.
- **Fix: `?` buttons**: the FX focus-mode reset button and the chain operations (`⋮`) button showed `?`, because their symbols weren't in the app's fonts. They now use Lucide icons (rotate-ccw and ellipsis-vertical). The Save Preset overwrite warning's `⚠` had the same problem and now uses the alert icon.
- **Glyph check**: a new test fails the build if any UI text uses a character the fonts can't draw.

### Three workspace views: Perform, Edit, Library (`UIManager.kt`, `LibraryPanel.kt`, `ParametersState.kt`, `PerformanceMatrixPanel.kt`, `MenuBar.kt`, `UITheme.kt`)
- **Perform**: the Performance rows on top, the Library in the lower half. The split can still be dragged, and double-clicking the Library title bar resets it to 50/50.
- **Edit**: opening a row's Deep Edit now hides the Library completely, title bar included, so the row and its parameters get the whole column. Swap sources and FX from the row's own controls. Esc, **Close Edit**, or collapsing the row brings the Library back.
- **Library**: the Library fills the column, the same as before.
- **Removed: Docked Library.** The minimize button, **View → Library Drawer → Hide**, and dragging the Library down to a bar are gone. Full-height rows weren't easier to use, and the docked bar's buttons did nothing without the list. If Docked was your saved setting, the Library opens at Half.
- **Shortcuts**: `Space` switches the Library between Half and Full. In Edit view, `Space`, `Ctrl+F` and `/` close Deep Edit and cancel any armed Learn, then bring the Library back.
- **Edit row matches the four-row view**: in Deep Edit the open row keeps the same knob size and control positions as in Perform. It's one line taller for the value readout and Learn button under the knobs, not the old fixed 175px with larger knobs. The "‹DECK› — DEEP EDIT  Collapse" title above the parameters is gone; collapse with the row's button, **Close Edit** or Esc.
- **Four rows fit at 1280×720**: the Performance panel's vertical padding and the gap under the tab strip are tighter, and the minimum row height is now 68px. With the Library at Half, all four rows fit in the ~688px window a 720p display leaves, without scrolling.
- **Removed: `MULTI` Deep Edit.** Only one row can be in Deep Edit at a time; use the Deep Edit side rail to switch decks. The `[SOLO|MULTI]` toolbar button and **View → Solo Accordion Mode** are gone. `[Collapse All]` is now `[Close Edit]`, and the View menu item is now **Close Deep Edit**. A row pinned open by an armed Learn still stays open.

### Performance Matrix: 4-Row Visibility in Half Library View (`PerformanceMatrixPanel.kt`, `PerformanceMasterControls.kt`, `PerformanceTransitionsControls.kt`, `PerformanceClockControls.kt`)
- **Full 4-Row View in Half Dock**: All four macro rows on both DECKS and MASTER tabs are now fully visible simultaneously when the Library is opened to its default half-height view, eliminating the vertical scrolling that previously concealed 1 ¼ rows.
- **Consolidated Header Bar**: Merged the tab strip (`[DECKS]` / `[MASTER]`), the `[Close Edit]` button, persistent Learn indicator, and `[ALL]` dice into a single compact 26px line, reclaiming ~28px of vertical screen real-estate.
- **Inline Row Titles & Deck Badges**: Moved row titles horizontally inline to the left of their toolbars and header bars. Deck rows feature a Eurorack faceplate style `[DECK / A]` badge beside the two stacked toolbar rows (Row 1 SRC and Row 2 FX), while Master, Transitions, and Clock rows inline their titles on the left of their header bars.
- **Dynamic Knob Scaling & Lower Minimum Row Height**: Lowered `MIN_ROW_H` floor from 112px to 68px and enabled dynamic knob scaling down to ~38px-44px at compact heights with proportional label spacing and 21px compact wing controls.

### Performance Matrix: two tabs, Master [MIX|FX], Clock row and Global knobs (`PerformanceMatrixPanel.kt`, `PerformanceMasterControls.kt`, `PerformanceClockControls.kt`, `PerformanceFxSendsControls.kt`, `PerformanceUiContext.kt`, `ParametersState.kt`, `MacroEngine.kt`, `MacroPanel.kt`)
- **Two tabs: DECKS and MASTER**: LIVE QUAD is now **DECKS** (Deck A, B, BG, PV). MASTER & FX is now **MASTER** (Master, Transitions, FX Wet/Dry, Clock & Global). LIVE CONSOLE and ALL FX are gone. Each deck's FX is on its own row, Master FX is on the Master row, and there are no FX-only rows. If a removed tab was your saved tab, DECKS opens instead.
- **Master row gets `[MIX|FX]`**: The Master row now works like a deck row. `[MIX]` puts its knobs on the deck alphas and master level; `[FX]` puts them on the Master FX chain (Super Knob + 3 Metaknobs, with slot cells and link buttons). The Master FX chain header (`◀ Name ▶ Save ⋮`) sits beside `[FX]`, and the FX bypass button is on the right. The crossfader bar stays on top in both modes. Drop an `.lsdfxchain` on the row title to load it into Master FX.
- **Clock row**: Tempo controls are now on the Performance panel instead of only in Preferences:
  - clock source `[MAN]` / `[AUDIO]`
  - Ableton Link status
  - BPM readout
  - 4 beat dots
  - `[TAP]` (right-click for MIDI Learn)
  - `[RESYNC]`
  - `/2`, `x2`, and `-`/`+` 0.5 BPM nudge
- **Global macro knobs**: The Clock row's 4 knobs are a new **Global** bank that can bind to any parameter on any deck, Master FX or the mixer. One knob can move several decks at once. Edit them in Column 3's new **GLB** MACROS tab. They're saved with your session, not with deck presets, and work with MIDI (`Macro/global/knob_N`) and OSC (`/macro/global/knob/N`).
- **FX Wet/Dry** stays on the MASTER tab. The Deck PV row moved off it (PV is on DECKS).
- **Fix**: Arming Learn on a deck's or Master's FX knob no longer lets opening another Deep Edit collapse that row's Deep Edit.

### Customizable Default Configurations & Macro Bindings for Generators and FX (`GeneratorDefaults.kt`, `GeneratorDefaultModels.kt`, `ISFAutoBindEngine.kt`, `ISFFilter.kt`, `MacroCurve.kt`, `DeckSourcePicker.kt`, `PerformanceDeckControls.kt`, `DeckControlPanel.kt`, `FXChainMacroStrip.kt`)
- **Visual Generator Defaults**: Any visual generator can now have its parameter baselines, `globalAlpha`, and 4-knob macro layout saved as a permanent default ("Save as Default"). When swapping generators on any deck, the generator's default layout is resolved automatically across 3 tiers (user defaults in `library/generator_defaults/<sourceId>.json`, curated defaults for bundled stock generators, and automated heuristic fallback for third-party shaders).
- **Whole-Bank Replacement & Inverse Curve Mapping**: Applying a generator default replaces the deck's 4-knob bank wholesale (identical to preset loading) with deck-agnostic path remapping. Knob values are automatically calculated from target parameter values using `MacroCurve.inverse`, preventing parameter jumps on load.
- **Save and Reset Context Menus**: Right-click any generator badge in Performance Mode to access **Save as Default for <Generator>**, **Apply Default Now**, or **Reset to Factory Default**. The monitor toolbar in Deep Edit also provides **Save as Default**.
- **Explicit ISF FX Defaults**: Removed implicit saving from `ISFFilter.rebindMetaKnob`. Rebinding Metaknobs or tweaking parameters during a live set is now temporary by default. Right-click any Metaknob in the FX strip to explicitly choose **Save as Default for <Filter>** (persisted into `library/isf_overrides/<contentHash>.json` via v2 `FxDefaultDto`) or **Reset to Factory Default**.
- **Hardware MIDI Safety**: Hardware MIDI assignments (`mappedMidiId`) are automatically stripped when saving defaults to prevent duplicate CC mappings across different deck slots.

### MACROS and Deep Edit share one focus (`MacroPanel.kt`, `MacroBindingInspector.kt`, `ParametersState.kt`, `PerformanceDeepEditBay.kt`)
- **MACROS tabs switch Deep Edit**: If Deep Edit is open, picking a tab in Column 3's MACROS panel (e.g. **B FX**) now switches Deep Edit to that deck and section. `SOLO` swaps the bay; `MULTI` opens it next to the others. Before, Deep Edit immediately switched MACROS back, so the tabs seemed to do nothing.
- **MACROS Learn opens Deep Edit**: The **LEARN** button in the MACROS Binding Inspector now opens that deck's Deep Edit if it's closed, the same as a knob's inline `[Learn]` in the Performance Matrix.
- **Opening a Deep Edit focuses it**: Opening any deck's (or the Mixer's) Deep Edit now switches MACROS to it. In `MULTI` mode, Deep Edit no longer grabs the focus back from the deck you last picked.

### Macro Learn binds only within the knob's own deck and section (`MacroLearnState.kt`, `ParametersTabs.kt`, `PerformanceDeepEditBay.kt`, `PerformanceDeckControls.kt`, `MacroPanel.kt`)
- **Section-scoped bindings**: Deck SRC knobs can only bind to their own deck's SRC parameters. Deck FX knobs can only bind to their own deck's FX chain, and Master FX knobs only to the Master FX chain. If you click a parameter outside that section, the banner shows *"Cannot bind…"* and Learn stays armed. Master, Transitions and FX Sends knobs aren't limited this way.
- **Leaving the section cancels Learn**: If Learn is armed and you switch to a different section, Learn is cancelled. This covers Deep Edit's SRC/FX tabs, the Deep Edit side rail, the MACROS tab strip, and a Deck row's `[SRC]`/`[FX]` pills.

### Fix: MACROS jumps from Deck FX back to the Deck tab when Deep Edit opens (`MacroPanel.kt`)
- **FX tab follows the SRC/FX sub-tab**: Column 3's MACROS panel now works out its **A/B/BG/PV/MST FX** tab from the deck's (or Mixer's) SRC|FX sub-tab. That sub-tab is the same state used by Deep Edit and the Performance Deck rows' `[SRC]`/`[FX]` pills. Before, MACROS stored FX as a separate `"B FX"` top tab, and Deep Edit reset that tab to `"Deck B"` on every frame, so you couldn't see or rebind a deck's FX knobs while that deck was open in Deep Edit. Clicking Learn on a Master FX knob now also lands on **MST FX** instead of TRANS.

### Stacked Deck Rows in Performance Matrix Panel (`PerformanceMatrixPanel.kt`, `PerformanceDeckControls.kt`, `macros_and_rack.md`, `ui.md`, `DECISIONS.md`)
- **Stacked Left Wing Controls for Deck Rows**: In `PerformanceMatrixPanel`, Deck rows (A, B, BG, PV) now feature stacked, concurrent rows for visual generator and insert FX controls:
  - **Row 1 (SRC)**: `[SRC]` knob-assign pill, generator source badge (click to choose source), searchable preset dropdown combo, preset eject button (`⏏`), randomize die button (`🎲`, when enabled), and queue navigation (`< 1/4 >` for Deck A/B, BG queue for BG, Preview indicator button for PV).
  - **Row 2 (FX)**: `[FX]` knob-assign pill and full `FxChainHeader` controls (chain stepping `◀` / `▶`, active chain name with dirty dot `•`, `[Save]` button, and kebab menu `[⋮]`).
  - **On-Screen Knob Bank Assignment**: The `[SRC]` and `[FX]` pills now cleanly assign the row's 4 on-screen macro knobs to either the visual generator or the insert FX chain (Super Knob + 3 Metaknobs) without hiding or swapping either set of controls.
  - **Vertical Alignment**: Row 2 is bottom-aligned with the knob face, Row 1 is stacked directly above clamped below the row title, and the right-wing FX bypass button aligns level with Row 2.

### Modularization of PerformanceMatrixPanel (`PerformanceMatrixPanel.kt`, `PerformanceUiContext.kt`, `PerformanceTransitionsControls.kt`, `PerformanceFxControls.kt`, `PerformanceMasterControls.kt`, `PerformanceDeckControls.kt`, `PerformanceDeepEditBay.kt`, `ui.md`, `ARCHITECTURE.md`, `DECISIONS.md`)
- **Decomposed Performance Matrix Architecture**: Decomposed the monolithic 2,714-line `PerformanceMatrixPanel.kt` into dedicated, single-responsibility UI controllers without modifying any layout geometries, labels, tooltips, or ImGui widget IDs:
  - **`PerformanceUiContext.kt`**: Encapsulates shared performance colors (`COLOR_DECK_A/B/BG/PV`, `COLOR_MASTER`, `COLOR_TRANS`, `COLOR_FX`), `deckRowMode` state (`SRC`/`FX`), frame-scoped `deckPresetController`, and deck label/module ID resolvers.
  - **`PerformanceTransitionsControls.kt`**: Modular drawer for the Transitions extra header, transition preset/shader loader, and PlayQueue navigation.
  - **`PerformanceFxControls.kt`**: Modular drawer for FX rows left/right wing controls and FX Sends wet/dry controls.
  - **`PerformanceMasterControls.kt`**: Modular drawer for Master row controls, Deck A/B snap badges, interactive crossfader slider track, AUTO/FADING button, and fade speed widget.
  - **`PerformanceDeckControls.kt`**: Modular drawer for Deck A/B/BG/PV left-wing controls (source picker, mode toggle, preset dropdown combo with instant search, eject, randomize, queue navigation) and right-wing controls (FX bypass button).
  - **`PerformanceDeepEditBay.kt`**: Modular drawer for the Modular Rack accordion bay and 3-column Deep Edit (5-channel side tabs, parameter grid with column headers, properties CV detail editor), managing keyboard focus (`keyboardOwnerModuleId`) and panel minimum width calculation.
  - **`PerformanceMatrixPanel.kt`**: Streamlined from 2,714 to 948 lines, focusing cleanly on 4x4 matrix knob layout, tab strip, and sub-component orchestration.

### Fix: PopStyleVar assertion crash when opening Deck FX controls (`FxChainHeader.kt`)
- **Fix `PopStyleVar` underflow**: Removed a redundant `ImGui.popStyleVar()` call in `FxChainHeader.drawMoreButton` that caused an assertion failure (`Calling PopStyleVar() too many times!`) when rendering FX chain headers in Performance mode deck rows.

### FX Performance Editing: Focus Mode for FX Rows (`FxChain.kt`, `FxMacroSync.kt`, `MacroEngine.kt`, `FxParamCell.kt`, `FxChainHeader.kt`, `FxSlotCell.kt`, `PerformanceMatrixPanel.kt`, `performance_controls.md`, `macros_and_rack.md`, `ARCHITECTURE.md`, `DECISIONS.md`)
- **Single FX Focus Mode (Mixxx / Traktor Style)**: Directly focus on any individual FX slot across all Performance Matrix FX rows (ALL FX, LIVE CONSOLE, and Deck rows in `[FX]` mode) to tweak its parameters hands-on without opening Deep Edit:
  - **1-Click Slot Selector Pills (`[1] [2] [3]`)**: Click any slot pill in the row header to focus that slot; click again or click `[◀ CHAIN]` to exit back to 3-slot Group Mode.
  - **Double-Click & Context Menu**: Double-click any slot cell's effect name or right-click and choose **Focus Mode (Edit Parameters)** to toggle focus.
  - **Knob 1 Retargets to Slot Dry/Wet**: Knob 1 shifts from `SUPER` to individual slot `DRY/WET`. The focused slot's `FxSlotCell` is displayed underneath so mute (`●`), shortlist stepping (`◀ ▶`), and picker access remain directly below the Dry/Wet knob.
  - **Knobs 2–4 Retarget to Top Parameters**: Dynamically re-bound to the focused effect's top shader parameters (e.g. `SPEED`, `INTENSITY`, `COLOR`), with authored min/max clamps and base value normalization.
  - **Parameter Pagination (`[◀ P1/N ▶]`)**: Appears automatically in the header whenever the focused effect has more than 3 parameters to step through 3-knob parameter pages.
  - **Parameter Cells (`FxParamCell`)**: Drawn under Knobs 2–4 with matching 20px height for zero matrix geometry shifts, featuring a `[⟲]` reset-to-default button, formatted value readout, and CV modulation indicator dot.
  - **Hardware Controller Compatibility**: Physical controllers mapped to standard `Macro/<bankId>/knob_1..4` paths immediately drive the focused effect's Dry/Wet and parameters without requiring any MIDI CC remapping.
  - **Engine Link Bypass**: MacroEngine soft-takeover link propagation automatically bypasses focused rows so parameter knob sweeps are never clobbered.

### FX Performance Editing: Slot Cells, Shortlist Stepping, Swap Dip, and Shared Chain Header (`FxSlotCell.kt`, `FxShortlist.kt`, `FxChainHeader.kt`, `FxChain.kt`, `FxOps.kt`, `FxMacroSync.kt`, `ShaderPickerPopup.kt`, `PerformanceMatrixPanel.kt`, `AppPreferences.kt`, `PreferencesPanel.kt`, `SessionSerializer.kt`, `PresetModels.kt`, `performance_controls.md`, `macros_and_rack.md`, `DECISIONS.md`)
- **FX Slot Cells Under Performance Knobs**: Each slot knob (columns 2–4) across all FX rows (ALL FX tab, LIVE CONSOLE FX row, and Deck rows in `[FX]` mode) now displays an interactive slot cell drawer directly underneath:
  - **Mute Pill (`●`)**: Per-slot bypass toggle with muted visual state.
  - **`◀` / `▶` Step Buttons**: Stepping through effects via click or mouse wheel over the cell without opening Deep Edit. Steps through favorited ★ effects in the FX Shortlist, or cycles alphabetically through the current effect's category when not favorited.
  - **Effect Name & Shader Picker**: Truncated effect name. Clicking opens the FX Shader Picker popup with Stock, Saved singles (`.lsdfx`), and ★ Favorites tabs, plus a star toggle to favorite/unfavorite directly.
  - **Drag and Drop**: Drag a cell to reorder or swap with another slot (hold `Ctrl` to duplicate). Accepts stock shaders and `.lsdfx` presets dropped from the Library.
  - **Right-Click Context Menu**: Instant access to Replace, Save Preset, Copy/Paste Slot, Reset Parameters, Clear Slot, Star/Unstar, and jump to Deep Edit.
- **Shared FX Chain Header (`[◀] Name • [▶] [Save] [⋮] ... [BYPASS]`)**: Standardized across all Performance Matrix FX rows:
  - **Chain Stepping (`◀` / `▶`)**: Cycles alphabetically through `.lsdfxchain` presets in the active folder.
  - **Chain Name Button**: Displays active chain with `•` dirty indicator when modified from baseline. Clicking opens the chain browser popup. Accepts `.lsdfxchain` drag-and-drop.
  - **`[Save]` Button**: Quick overwrite to source file (or Save As dialog if untitled).
  - **Header Kebab (`[⋮]`)**: Quick access to Save As, New Chain, Revert to Saved (undoes slot/parameter changes back to the saved file state), Clear All Slots, Copy/Paste Chain, and Resync Knobs.
  - **`[BYPASS]` Toggle**: Top-level chain kill switch with alert state.
- **FX Swap Gain Dip**: Swapping an effect or chain applies a smooth audio/visual gain dip (fade out -> swap -> fade in) to eliminate harsh audio popping or visual glitching. Configurable in **Preferences → General → FX Swap Fade (ms)** (0–1000 ms, default 150 ms; 0 ms for immediate cuts).
- **Slot Knob Labeling**: Slot knobs 2–4 now default to `META` (or the bound parameter name when custom-routed), while knob 1 remains `SUPER`.
- **Session Persistence**: Decks and Master FX preserve their loaded `.lsdfxchain` source file references across session save and restore.

### Master FX Works Like the Decks; FX Loads Are Thread-Safe (`Mixer.kt`, `Renderer.kt`, `FxOps.kt`, `FxMacroSync.kt`, `SessionSerializer.kt`, `PresetModels.kt`, `PerformanceMatrixPanel.kt`, `ParametersTabs.kt`, `FXBrowserPanel.kt`, `MacroPanel.kt`, `performance_controls.md`, `presets_and_library.md`, `macros_and_rack.md`, `docs/developer/preset_management.md`, `ARCHITECTURE.md`, `DECISIONS.md`)
- **Master FX is one chain of 3 slots**, the same as each deck's FX. The Chain 1/2/3 tabs, the separate bank wet/dry and the `.lsdfxbank` format are gone; use saved `.lsdfxchain` files instead. The two chains that only existed inside banks, *Subtle Optical Warmth* (the default Master FX) and *Digital Bitcrush Mosaic*, are now ordinary bundled chains.
- **Load and save Master FX from the FX browser**: right-click menus offer **Load to Master FX** for stock filters, singles and chains, and **`[+]`** can save a slot or chain from Master FX.
- **Fix: FX knobs after Resync / chain loads**: **Resync** on the Master FX row and on deck rows in `[FX]` mode no longer leaves the knobs bound to nothing, and knob labels now update whenever a chain or slot changes, from any panel. They also match the restored chains after relaunching.
- **Fix: FX changes are applied on the render thread**: loading a chain or slot from any panel no longer frees GPU resources from a background thread or swaps effects mid-frame.
- **FX is separate from deck presets again**: loading a deck preset no longer replaces that deck's FX chain, and tweaking FX no longer marks the preset as unsaved. FX chains are saved with your session instead.
- **MIDI learn on any FX row** now defaults to soft takeover, as it already did on Master FX.
- **Existing sessions**: Master FX and deck FX from sessions saved before this change reset to the starter chains once. Knobs bound to old `MFX/...` parameters no longer resolve; press **Resync** on that FX row.

### Classic View Removed — Performance Mode Is the Only View (`UIManager.kt`, `MenuBar.kt`, `UITheme.kt`, `AppPreferences.kt`, `AppPreferencesStore.kt`, `ParameterGridHeaders.kt`, `ParametersTabs.kt`, `PerformanceMatrixPanel.kt`, `PropertiesPanel.kt`, `DeckControlPanel.kt`, `MixerPanel.kt`, `MacroPanel.kt`, `MacroBindingInspector.kt`, `DeckSourcePicker.kt`, `ShortcutManager.kt`, `ShortcutAction.kt`, `PreferencesDefaultsTest.kt`, `WindowLayoutSafetyTest.kt`, `docs/getting_started.md`, `docs/index.md`, `your_workspace.md`, `macros_and_rack.md`, `modulation.md`, `performance_controls.md`, `presets_and_library.md`, `docs/developer/ui.md`, `docs/developer/preset_management.md`, `ARCHITECTURE.md`, `README.md`, `DECISIONS.md`)
- **One view**: The Classic Parameters / Properties panels are gone. Everything they did is in Performance Mode's Deep Edit. `F4`, **View → Classic Deck View / Performance Mode** and the `[ CLASSIC | PERF ]` toolbar pill have been removed.
- **Existing settings**: A saved `workspaceMode=CLASSIC` preference is ignored and removed on the next save. The app always opens in Performance Mode. A custom key bound to the old "Toggle Performance Mode" shortcut is ignored.
- **Clicks that used to focus Parameters now open Deep Edit**: the deck badges under each Mixer monitor and the `PREVIEW` badge on the Deck PV row.
- **Shortcuts preferences**: The "Parameters & Modulation Matrix" group is now "Deep Edit & Modulation Matrix".
- **Docs**: The Getting Started layout diagram, Your Workspace, Modulation and Macro Controls pages now describe the Performance panel and Deep Edit instead of the Parameters and Properties panels.

### Removed the Shared FX1/FX2 Banks (`Mixer.kt`, `SessionSerializer.kt`, `MacroEngine.kt`, `MidiMappingManager.kt`, `PerformanceMatrixPanel.kt`, `ParametersTabs.kt`, `ParametersPanel.kt`, `ParametersState.kt`, `FXBrowserPanel.kt`, `StarterFxAndLegacyBanksTest.kt`, `FxMacroSyncTest.kt`, `FxBankTest.kt`, `MacroEngineTest.kt`, `RackDisclosureTest.kt`, `performance_controls.md`, `presets_and_library.md`, `macros_and_rack.md`, `docs/developer/preset_management.md`, `ARCHITECTURE.md`, `DECISIONS.md`)
- **FX1 / FX2 are gone**: Each deck and Master FX have their own FX chain, so the two leftover shared banks (and Classic mode's `FX1` / `FX2` side tabs) have been removed. They no longer update every frame.
- **Starter deck FX unchanged**: A fresh install still gives each deck the same starter FX chain as before.
- **Old sessions**: New sessions no longer save FX1/FX2. Macro knobs, MIDI and bindings that pointed at FX1/FX2 parameters are ignored.

### Performance Mode: Source Picker, Empty-Deck Launchpad, Shortcuts & Macro Navigation (`DeckSourcePicker.kt`, `PerformanceMatrixPanel.kt`, `ParametersKeyboard.kt`, `MacroBindingInspector.kt`, `UIManager.kt`, `ParametersKeyboardTest.kt`, `MacroBindingNavTest.kt`, `docs/user_guide/macros_and_rack.md`, `docs/user_guide/modulation.md`, `docs/user_guide/your_workspace.md`, `docs/developer/ui.md`, `DECISIONS.md`)
- **Change a deck's source from Performance Mode**: Click the generator badge at the left of any deck row to open the source picker (including external video). Empty decks show `+ Source`.
- **Empty-deck launchpad in Deep Edit**: Opening Deep Edit on an empty deck now shows Add Source / Load Preset / Open Library instead of a text message. Add Source uses the full source picker in both modes.
- **Keyboard shortcuts in Deep Edit**: `Ctrl+C` / `Ctrl+V`, `Delete` / `Backspace`, and `Ctrl+S` / `Shift+Ctrl+S` now work on the Deep Edit you last clicked in. `Ctrl+Z` undo works anywhere in Performance Mode.
- **Macro "go to target" opens Deep Edit**: Clicking a bound parameter in the Binding Inspector opens that deck's or the Mixer's Deep Edit on the right sub-tab with the parameter selected. Deck FX, Transition and Master FX targets now land on their own sub-tabs instead of SRC/CTRL.
- **Learn opens Deep Edit**: Pressing `[Learn]` on a Performance knob opens that row's Deep Edit so there's a parameter to click.
- **Fix: mouse-wheel scrolling in Deep Edit's Properties** stopped working after hovering any slider; it now recovers when the pointer leaves the slider.
- **Mixer column width** in Performance Mode no longer depends on the hidden Classic Parameters panel, so it stops shifting when you switch Deep Edit channels.
- **Docs**: Removed the `Ctrl+Y` redo shortcut from the user guide; the app has never had redo.

### Performance View Feature Parity & Consistency (`PerformanceMatrixPanel.kt`, `PerformanceControlsParityTest.kt`, `docs/user_guide/performance_controls.md`)
- **SuperKnob Link/Unlink Icons in Deck FX Mode**: When switching a deck row (Deck A, B, BG, PV) to `[FX]` mode, slot knobs 1–3 now display clickable SuperKnob link/unlink icons (`Icons.LINK` / `Icons.UNLINK`), allowing direct control over whether each slot's Metaknob follows the SuperKnob.
- **FX Chain Preset Selector on Deck Rows**: Switching a deck row to `[FX]` mode replaces the deck preset combo with an `[ FX Preset v ]` dropdown button, enabling instant loading of `.lsdfxchain` presets or clearing the chain directly from the deck row.
- **Added DECK PV FX to ALL FX Tab**: The `ALL FX` tab now includes `DECK PV FX` (5 rows total: Deck A FX, Deck B FX, Deck BG FX, Deck PV FX, Master FX) with full vertical auto-scrolling support.
- **FX WET/DRY Row Header Badge & Resync Button**: Added an `[ FX SENDS ]` header badge and a `[Resync]` button to the `FX WET/DRY` row in the `MASTER & FX` tab to quickly reset send levels to 100% defaults.
- **Transitions Row Randomize Button**: Added a `[DICES]` die button to the Transitions row header in the `MASTER & FX` tab to randomize transition parameters with full undo support.

### Confidence Monitor Click Opens Deep Edit in Performance Mode (`DeckControlPanel.kt`, `MixerPanel.kt`, `MacroPanel.kt`, `macros_and_rack.md`, `DECISIONS.md`)
- **Direct Deep Edit Navigation from Confidence Monitors**: In Performance View (`WorkspaceMode.RACK`), clicking on any confidence monitor in Column 3 (`Deck A`, `Deck B`, `Deck BG`, `Deck PV`) now immediately expands that deck's **Deep Edit** bay in the Modular Rack.
- **Master & Preview Support**: Clicking the Main Output monitor (or the MACROS tab single-deck confidence preview) expands the `Master` / `Mixer` Deep Edit bay (master crossfader, master FX slots, and transitions).
- **Solo Mode Accordion Integration**: In default Solo mode, clicking a monitor smoothly collapses any previously open module and swaps the Deep Edit bay to the clicked source, mirroring the 1-click tab switching speed of Classic Mode.
- **Dynamic Tooltips**: Updated monitor tooltips across all preview screens to dynamically show `"Click to open Deep Edit"` in Performance Mode versus `"Click to focus Parameters"` in Classic Mode.

### Merge View and SRC Tabs in Parameters Panel (`ParametersTabs.kt`, `RackDisclosureTest.kt`, `visual_sources.md`, `DECISIONS.md`)
- **Unified SRC Tab**: Consolidated the separate `[View]` and `[SRC]` subtabs into a single, cohesive `[SRC]` tab for all decks, reducing deck subtabs to `[SRC]` and `[FX]`.
- **Top-Aligned Gain & 2D Transform Sliders**: Source `Gain` is positioned at row 0 of the `[SRC]` tab. For 2D sources (`!is3D`), universal canvas framing controls (`Zoom` and `Rotate Z`) follow at rows 1 and 2, immediately followed by the active generator's native ISF parameters.
- **Contextual 3D Projection**: Native 3D sources omit non-functional deck-level 2D zoom/rotation sliders and expose the generator's internal camera rotation and zoom directly, preventing duplicate controls.
- **Backward Compatibility**: Parameter paths (`$deckLabel/View/Zoom`, `$deckLabel/View/RotateZ`) are preserved intact so existing presets, MIDI mappings, and modulation connections continue functioning without modification.

### Monitor Dual Overlays: FX Wet/Dry Fader, FX Kill Button & Symmetric Layout (`DeckControlPanel.kt`, `docs/developer/ui.md`)
- **Monitor Dual Overlay Layout**: Added dedicated controls on both sides of each preview monitor (`Deck A`, `Deck B`, `Deck BG`, `Deck PV`):
  - **Left Column**: Vertical Channel Level / Alpha fader (`mixer.levelA`, `levelB`, `levelBG`, `levelPV`) running from the top margin down to the lower-left corner; Deck Badge (`[A]`, `[B]`, `[BG]`, `[PV]`) anchored in the lower-left corner directly below the fader; and Die button (`[🎲]`) positioned beside the badge.
  - **Right Column**: Vertical FX Wet/Dry fader controlling `deck.fxChain.dryWet` running from the top margin down to the lower-right corner, and a square `[FX]` Kill button anchored in the lower-right corner directly below the fader.
- **Symmetric Corner Anchoring & Consistent Orientation**: Standardized all 4 deck monitors to a balanced layout with Deck Name badge in the lower-left corner and `[FX]` Kill button in the lower-right corner, with both vertical faders starting at the top margin and sharing identical vertical height.
- **Square FX Kill Button**: Placed at the lower-right corner directly below the FX fader. Toggles FX chain bypass on click, rendering in the deck's theme color when active and high-visibility alert red (`#992626`) when bypassed.
- **FX Wet/Dry Vertical Fader**: Supports drag, scroll wheel (with Shift fine-step delta), and middle-click to reset (100%). When the deck's FX chain is bypassed/killed, the level bar fill dims automatically to reflect inactive processing.
- **Central Drag/Drop Hitbox Protection**: Adjusted preview interaction bounds (`dragBtnX` and `dragBtnW`) between the left and right overlay strips so dragging to route decks, dropping presets, and clicking to focus tabs remain completely unobstructed.

### Rename FX Sends to FX WET/DRY & Remove Disclosure Chevron (`PerformanceMatrixPanel.kt`, `docs/user_guide/macros_and_rack.md`, `DECISIONS.md`)
- **Renamed to FX WET/DRY**: In the Performance Matrix (`MASTER & FX` tab, Row 3), renamed the row from `FX SENDS` to `FX WET/DRY`, accurately reflecting that these knobs control each deck's insert FX wet/dry ratio rather than auxiliary bus sends.
- **Omitted Disclosure Chevron**: Added `canExpand` to row descriptors and disabled it for `FX WET/DRY`, removing the chevron and preventing expansion into a dead "Deep Edit isn't available" bay.

### Performance Deep Edit 5-Channel Side Rail & Centered FX Subtabs (`ParametersTabs.kt`, `PerformanceMatrixPanel.kt`, `ParametersState.kt`, `RackDisclosureTest.kt`, `DECISIONS.md`, `docs/user_guide/macros_and_rack.md`, `ARCHITECTURE.md`)
- **5-Channel Vertical Side Rail in Deep Edit**: Added a dedicated vertical side rail (`[MIX]`, `[A]`, `[B]`, `[BG]`, `[PV]`) on the left of Performance Mode's Deep Edit bay. Performers can instantly jump between any channel in the app with a single click without collapsing Deep Edit or hunting across matrix tabs.
- **Symmetrical 3-Subtab Hierarchy with Centered FX**: Standardized all 5 channels to a uniform 3-tab layout with `FX` in the center position for intuitive muscle memory:
  - **`MIX`**: `[ CTRL ]  [ FX ]  [ TRANS ]` (Master levels/crossfader, Master FX 4 ISF slots, and Transitions).
  - **`A`**, **`B`**, **`BG`**, **`PV`**: `[ SRC ]  [ FX ]  [ View ]` (Visual generator, insert FX chain, and 3D View/Transform).
- **Macro Row & Parameter Grid Full Sync**: Switching sections via the side rail or toggling between `SRC`/`CTRL` and `FX` immediately updates both the bottom parameter grid and the top 4-knob macro row (`DECK A` ↔ `DECK A (FX)`, `MASTER` ↔ `MASTER FX` ↔ `TRANSITIONS`).
- **Option B Layout Preservation**: The top macro row remains full-width across the panel, protecting knob spacing and wing controls from being squeezed horizontally, while the side rail sits comfortably alongside the parameter and properties editors in the bay below.

### Performance Matrix Row Layout, Minimum Row Height & Knob Highlight (`PerformanceMatrixPanel.kt`, `MacroKnobWidget.kt`, `docs/user_guide/macros_and_rack.md`, `docs/developer/ui.md`)
- **No more title/control overlap on short rows**: Side-wing controls on deck and FX rows are now bottom-aligned with the knobs (and never placed above the row title), so they no longer collide with `DECK A`/`FX: …` titles when the Library dock is at half height.
- **Uniform control height**: The deck preset dropdown now matches the 24px height of every other wing button and badge (new `CTRL_H` constant).
- **Minimum row height + vertical scroll**: Matrix rows stop shrinking at `MIN_ROW_H` (96px); beyond that the matrix scrolls vertically instead of squeezing knobs too small to use. The mouse wheel still adjusts a knob when hovering it and scrolls the matrix elsewhere.
- **Click-drag to scroll**: Click-dragging up/down on empty row space (anywhere outside the knobs and controls, including the row title band) scrolls the matrix, touch-style.
- **Clearer knob hover/drag highlight**: Macro knob bodies tint toward their accent color on hover and more strongly while dragging, instead of relying only on the ring, which shares the arc's color.

### Sync Macro Knob Editor FX Tabs with Performance View (`MacroPanel.kt`, `docs/user_guide/macros_and_rack.md`)
- **Removed stale FX1 / FX2 / MFX tabs from Classic MACROS editor**: The Macro Knob Editor (Column 3 `[ MACROS ]` tab) was still showing three old shared-bank tabs (`FX1`, `FX2`, `MFX`) that no longer match the independent per-deck FX architecture. These have been replaced with the five independent tabs that mirror the Performance Matrix exactly.
- **Added A FX / B FX / BG FX / PV FX / MST FX tabs**: Each maps directly to its `MacroEngine` constant (`DECK_A_FX`, `DECK_B_FX`, `DECK_BG_FX`, `DECK_PV_FX`, `MASTER_FX`) and resolves the correct `FxChain` from the Mixer (`deck.fxChain` for decks, `masterFxBank.activeChain` for Master).
- **Removed multi-chain tab picker from FX Rack view**: Per-deck FX chains are single chains — there is no chain 1/2/3 picker. `drawFxRackView` now accepts `FxChain` directly and routes Super Link sync through `FxMacroSync.syncDeckFx()` (deck tabs) or `syncChain()` (MST FX).
- **Preview monitor follows FX tabs**: Selecting `A FX` shows Deck A's output; `MST FX` shows the master FBO, matching what you'd expect from the corresponding Performance Matrix row.

### Fix Performance Matrix ImGui ID Conflict on Deck FX Mode (`PerformanceMatrixPanel.kt`, `DECISIONS.md`)
- **Resolved Conflicting Widget IDs in Deck FX Mode**: When a deck row was toggled to `FX` mode via `[ SRC | FX ]` (assigning its `bankId` to `DECK_A_FX`), its header drop area collided with the dedicated FX row's drop area on `LIVE CONSOLE` (which was also focused on Deck A FX), triggering Dear ImGui's ID conflict overlay (`2 visible items with conflicting ID: ##perf_fx_drop_deck_a_fx`).
- **Disambiguated Deck Drop vs FX Drop Targets**: `isDeckRow` is now evaluated first and kept strictly distinct from `isFxChainRow`, ensuring deck rows preserve their dual `.lsdfxchain` and deck patch drop handling with deck-specific tags (`##perf_deck_drop_${startRow}_$dropTag`).
- **Unique Row Index Qualification**: Drop target areas and slot link buttons now include the row/startRow index in their ImGui IDs (`##perf_fx_drop_${startRow}_${bankId}`, `##perf_deck_drop_${startRow}_$dropTag`, `##perf_fx_link_${bankId}_${rowIdx}_$slotIdx`), guaranteeing 100% collision-free rendering even when duplicate banks or targets are visible.

### Persist Workspace View Mode & Default to Performance View (`AppPreferences.kt`, `AppPreferencesStore.kt`, `Main.kt`, `PreferencesDefaultsTest.kt`, `DECISIONS.md`)
- **Default to Performance View for New Users**: `AppPreferences.workspaceMode` now defaults to `UITheme.WorkspaceMode.RACK` (Performance View 4×4 macro matrix) for new users, presenting the performance-oriented macro console upon first launch.
- **Persist View Mode Across Shutdown/Startup**: `AppPreferencesStore` now reads and writes `workspaceMode` (and `performanceMatrixTab`) to `lsd-preferences.properties`. Toggling views via `F4`, the titlebar `[ CLASSIC | PERF ]` pill, or the `View` menu is immediately persisted and faithfully restored on next app launch.
- **Save Preferences on Clean Shutdown**: Added an explicit `AppPreferencesStore.savePreferences()` call during application exit in `Main.kt` cleanup to guarantee that whatever view mode or UI preference was active at shutdown is saved to disk.

### Per-Deck Insert FX & Flexible Performance FX Architecture (`Deck.kt`, `Renderer.kt`, `Mixer.kt`, `MacroEngine.kt`, `FxMacroSync.kt`, `FXItemApplier.kt`, `PresetModels.kt`, `SessionSerializer.kt`, `PerformanceMatrixPanel.kt`, `ParametersTabs.kt`, `docs/user_guide/macros_and_rack.md`, `ARCHITECTURE.md`, `DECISIONS.md`)
- **Per-Deck Insert FX Architecture**: Each deck (A, B, BG, PV) now owns its own dedicated 3-slot `FxChain` (`deck.fxChain`), breaking the 2-effect bottleneck across decks. Effects are applied directly to each deck before mixer composite passes with zero-overhead GPU bypass when wet $\le 0$ or slots are inactive.
- **Dedicated Macro Banks for Every Deck FX**: Added canonical macro banks `DECK_A_FX`, `DECK_B_FX`, `DECK_BG_FX`, and `DECK_PV_FX`, maintaining Super Knob (wet/dry master) and 3 Metaknobs (mapped to active effect slots) with automated bidirectional sync and slot link toggles (`[S1]`, `[S2]`, `[S3]`).
- **LIVE CONSOLE Row 4 Target Switcher (Option A)**: Row 4 of LIVE CONSOLE features a dynamic target switcher (`[ A ] [ B ] [ BG ] [ PV ] [ MST ]`) with accent color badges, live preset picker popup (`[ Preset ▾ ]`), and instant bypass/resync, allowing quick single-row control of any deck or master effect chain.
- **In-Row [ SRC | FX ] Mode Toggle (Option B)**: Every deck row header in the Performance Matrix now includes a `[ SRC | FX ]` mode toggle. Performers can flip any deck row between generator macro control and that deck's insert FX macros on the fly, with bypass and resync buttons appearing dynamically in FX mode.
- **Dedicated `ALL FX` Performance Matrix Tab (Option C)**: Added a new `ALL FX` tab to the Performance Matrix displaying Deck A FX, Deck B FX, Deck BG FX, and Master FX simultaneously (16 knobs total) for multi-channel hands-on tactile manipulation.
- **Parameters Panel FX Subtab**: Added an `[FX]` subtab to each deck's parameter group in Classic Mode (`ParametersTabs`), exposing the full 3-slot rack, effect pickers, drag-and-drop `.lsdfx` loading, and parameter sliders directly alongside generator parameters.
- **Drag-and-Drop Preset Loading**: Supports dragging `.lsdfxchain` preset files directly onto Deck rows, FX rows, or Parameters tabs to load full chains with zero configuration.
- **Full Preset & Session Serialization**: Per-deck `FxChain` configurations serialize into `.lsd` session files and `.lsddeck` presets, with backwards-compatible migration for legacy sessions that used shared `fxBank1`/`fxBank2`.

### Live Binding Value Knob in Binding Inspector (`MacroBindingInspector.kt`, `ParametersRenderer.kt`, `docs/user_guide/macros_and_rack.md`, `DECISIONS.md`)
- **Visual Feedback for Target Values**: Added a rotary meter knob to the second row of each target binding in `MacroBindingInspector` (rendered using `ParametersRenderer.drawKnobMeter`, positioned to the left of Min/Max, Link Mode, and Curve).
- **Real-Time Response Curve Feedback**: As the performer adjusts the macro knob from 0 to 1, the binding meter knob immediately visualizes the exact output value produced by that binding's Min, Max, Curve, and Link Mode (such as a Triangle/ramp curve sweeping 0 → 1 → 0).
- **Tooltip Telemetry**: Hovering over the binding meter knob displays a tooltip with the live evaluated value, macro input value, and target range.

### Clean Up Legacy FX Routing & Direct Deck Insert FX Controls (`Deck.kt`, `Mixer.kt`, `PerformanceMatrixPanel.kt`, `ParametersTabs.kt`, `BrowserActionToolbar.kt`, `FXBrowserPanel.kt`, `ARCHITECTURE.md`, `DECISIONS.md`)
- **Direct Deck Row Controls in Performance Matrix**: Replaced the dormant `[FX1]` and `[FX2]` routing buttons on Deck rows in `PerformanceMatrixPanel` with direct `[BYPASS / FX ON]` and `[Resync]` controls that operate on the deck's own dedicated `FxChain`. The controls are always accessible at the right wing of deck rows without requiring mode switching.
- **Removed Dead Context Menus**: Removed `drawFxRoutingContextMenu` and associated dead routing menu items, MIDI learn, and OSC learn targets for `FxRouting`.
- **Cleaned Up `Deck.kt` & `Mixer.kt`**: Removed legacy routing fields (`fxBank1`, `fxBank2`, `fxRouting`, `fxRoutingDefault`, and `assignedFxBank`) from `Deck.kt`, and removed legacy routing assignments from `Mixer.kt`'s initialization.
- **Parameters Tabs Subgroup Cleanup**: Removed the unused "FX Route" parameter row and conditional "FX Send Level" row from `drawDeckViewSubgroup` in `ParametersTabs.kt`.
- **Browser Panel Direct Deck Targeting**: Updated `BrowserActionToolbar.kt` and `FXBrowserPanel.kt` to target each deck's own 3-slot `FxChain` directly (`deck.applyFxSlot`, `deck.applyFxChain`, `deck.fxSlots`, `deck.toFxSlotDto`, `deck.toFxChainDto`) instead of relying on `deck.assignedFxBank`.

### Mixxx-Style Visual Link Buttons & Multi-Parameter FX Metaknob Linking (`LinkModeButton.kt`, `MacroBindingInspector.kt`, `FxMetaBinding.kt`, `ISFFilter.kt`, `FXChainMacroStrip.kt`, `ParametersTabs.kt`, `PresetModels.kt`, `FxChain.kt`, `FxMetaBindingTest.kt`, `docs/user_guide/macros_and_rack.md`)
- **Intuitive Visual Transfer Curve Buttons**: Replaced text dropdowns with compact vector glyph buttons rendered via `ImDrawList`, displaying the exact transfer curve directly on the button face: `[  /  ]` (Full), `[ / ‾ ]` (First Half), `[ _ / ]` (Second Half), `[ /\ ]` (Triangle Peak), `[ \/ ]` (Bipolar Center-0), and `[  —  ]` (Unlinked).
- **Dynamic Inversion (`[±]`)**: Adjacent invert toggle dynamically flips the transfer curve geometry and highlights in Electric Cyan when active.
- **Multi-Parameter FX Metaknob Linking**: An ISF effect slot's Metaknob can now drive multiple parameters of the shader simultaneously, with independent link modes and inversion per parameter (e.g. Cutoff on First Half, Resonance on Triangle Peak, Wet/Delay on Second Half).
- **Focus Mode & Parameter List Controls**: One-click visual link buttons appear directly beside parameter sliders in FX Focus Mode (`FXChainMacroStrip`) and in the expanded slot accordion's parameter menus (`ParametersTabs`).
- **Full Preset Serialization & Backwards Compatibility**: `FXSlotDto` serializes `metaBindings` list while preserving `metaBinding` for 100% backwards compatibility with legacy presets.
### Macro Link Modes: Mixxx-Style Knob-Travel Windowing (`MacroModels.kt`, `MacroCurve.kt`, `MacroBindingInspector.kt`, `MacroCurveTest.kt`, `docs/user_guide/macros_and_rack.md`)
- **New `Link` field per binding**: Each of a knob's up to 4 bindings now independently chooses which zone of the knob's travel it responds to — `Full (0-100%)` (default, unchanged behavior), `1st Half (0-50%)`, `2nd Half (50-100%)`, `Triangle (Peak)`, or `Bipolar (Center-0)` — via `MacroBinding.linkMode` and the new `MacroCurve.window()` transfer function, applied before curve shaping and invert.
- **Split-zone choreography from one knob**: Lets a single macro knob drive multiple targets in sequence or crossfade between them — e.g. bind Target A to `1st Half` and Target B to `2nd Half` so the first half of the turn ramps up A while B stays idle, then the second half ramps up B.
- **Backwards compatible**: `linkMode` defaults to `FULL` (bit-identical to pre-existing behavior), so all existing `.lsd`, `.lsdplay`, and `.knobpreset.json` presets load unchanged.
- **UI**: New `Link` combo in the Binding Inspector, alongside Min/Max/Curve/Invert.

### Performance Matrix Row Reshuffle: Master/Transitions Split, Deck BG on Live Console, Deck PV on Master & FX (`PerformanceMatrixPanel.kt`, `DECISIONS.md`, `docs/user_guide/macros_and_rack.md`)
- **`MASTER & FX` reordered to Master, Transitions, FX Sends, Deck PV**: The crossfader and crossfader-time (Fade Speed) controls now live on the **Master** row alongside the composite alpha/master-level knobs; the transition picker and queue prev/next controls now live on the **Transitions** row, which is no longer 4 dead unbound knobs. Both were previously stuck together on `LIVE CONSOLE`'s single combined "Master / Transitions" row.
- **Removed the dedicated `MASTER FX` row**: it drove the exact same `masterFxBank` that `LIVE CONSOLE`'s FX row already reaches via its `[MFX]` bank selector — a straight duplicate, not a distinct signal path. Master FX is now reached from `LIVE CONSOLE` only.
- **`LIVE CONSOLE` reordered to Deck A, Deck B, Deck BG, FX**: gained a full Deck BG row in the slot the old combined Master/Transitions row vacated.
- **`MASTER & FX` gained a full Deck PV row**: same generator badge, preset combo, eject, randomize, preview badge, and FX send toggles `LIVE QUAD` already shows for Deck PV. `LIVE QUAD` itself is unchanged this pass, but is now a clear "fold into the other tabs" candidate since Deck A/B/BG/PV each live on 2-3 tabs.

### Performance Matrix: Binding Inspector Moved to the Macros Tab; Learn Now Auto-Opens It (`PerformanceMatrixPanel.kt`, `ParametersState.kt`, `RackUnit.kt`, `RackDisclosureTest.kt`, `docs/user_guide/macros_and_rack.md`)
- **Removed the Bay disclosure tier**: The Modular Rack's per-row chevron now toggles only **Faceplate ↔ Deep Edit** (`ParametersState.DisclosureLevel` dropped `BAY`) instead of cycling through three tiers. The full Target Bindings Inspector (rename, target list, Min/Max/Curve/Invert/Enabled) that used to live in the standalone Bay tier has been removed from Performance Mode entirely — it duplicated Classic mode's Column 3 `[ MACROS ]` tab and forced scrolling past Parameters/Properties to reach it.
- **Inline Learn now jumps to the Macros tab**: Pressing a selected knob's inline `[Learn]` button in Performance Mode arms parameter-bind Learn *and* automatically switches Column 3 to `[ MACROS ]`, navigating to the matching deck/bank tab (`PerformanceMatrixPanel.navigateMacroPanelTo`) so the Binding Inspector opens already pointed at that knob — no manual mode switch or re-selecting the knob required.

### Performance Matrix Right-Aligned Row Titles & Elevated Knobs (`PerformanceMatrixPanel.kt`, `docs/user_guide/macros_and_rack.md`, `DECISIONS.md`)
- **Right-Aligned Group Titles**: Moved row group titles (e.g. `DECK A`, `FX: FX Bank 1`, `TRANSITIONS`) from being centered across the row box to the right side above the right-wing UI elements (`[FX1][FX2]`, `[BYPASS][Resync]`), right before the `[Collapse]` and chevron buttons.
- **Elevated Knob Cluster**: Removing the row title from the center column allows the 4-knob cluster to start higher up inside the row box (`boxTopY + boxPad`), freeing ~24px of vertical clearance.
- **Generous Vertical Headroom**: With the title shifted to the right wing, the rotary knobs, labels, `Val: 0.00` readouts, and inline `[Learn]` buttons fit comfortably without vertical cramping.

### Performance Matrix Bay View Direct Knob Selection & Inline Learn (`PerformanceMatrixPanel.kt`, `MacroKnobWidget.kt`, `MacroBindingInspector.kt`, `docs/user_guide/macros_and_rack.md`)
- **Direct UI Knob Selection**: In Modular Rack Bay view, clicking any knob directly in the 4-knob UI selects it for binding inspection. The selected knob is framed with an electric cyan focus card (`#1AB0EB` border and subtle fill), glowing rim, and cyan label.
- **Value Readout (`Val: 0.00`)**: Displays the active numerical value directly below the knob label in the 4-knob UI when the module's bay is open.
- **Inline Parameter Learn Button**: When a module is expanded, the selected knob renders a compact `[Learn]` / `[Cancel]` button directly below its value readout. Performers can arm parameter binding right from the knob face without searching through sub-panels.
- **Deduplicated Bay Inspector**: Removed the redundant 4-knob selectable text list, `KNOB` badge, and duplicate value readout from the Bay inspector, focusing the inspector on the target bindings list and renaming.
- **Faceplate Collapse Button**: Added a direct `[Collapse]` button next to the chevron in the row header so performers can fold the bay back up directly from the row.

### Performance Matrix Vertical Space Optimization & Side-Wing Layout (`PerformanceMatrixPanel.kt`, `docs/user_guide/macros_and_rack.md`)
- **Vertical Space Reclaim**: Removed the separate top header bar from Deck rows (Deck A, Deck B, Deck BG, Deck PV) and the FX row, reclaiming ~31px of vertical height per row and allowing larger, comfortably proportioned rotary knobs without screen crowding.
- **Side-Wing Layout for Deck Rows**: Items from each deck row's top bar have been relocated into flanking side wings around the knobs:
  - **Left Wing**: Generator badge, searchable preset dropdown combo, eject button (`Icons.EJECT`), randomize dice button (`Icons.DICES`), and queue navigation (`< N/Total >` for A/B/BG, or `PREVIEW` focus badge for PV).
  - **Right Wing**: Send routing buttons `[FX1]` and `[FX2]` with full MIDI/OSC Learn support and context menus.
- **Side-Wing Layout for FX Row**: Relocated bank switcher (`[FX1][FX2][MFX]`) and chain switcher (`[C1][C2][C3]`) into the left wing, and bypass (`[BYPASS]`/`[FX ON]`) and `[Resync]` buttons into the right wing.
- **Clustered Knob Spacing & Column Alignment**: Rotary macro knobs are now placed closer together in a focused center cluster rather than spanning wide across the full screen width, with uniform column alignment preserved across all 4 rows in the matrix.
- **Compact Accordion Height**: Reduced `compactRowH` to 175f to give expanded modular rack bays significantly more vertical room.

### Unified Modular Rack: 3-Tier Accordion for the Performance Matrix (`PerformanceMatrixPanel.kt`, `rack/RackUnit.kt`, `ParametersState.kt`, `UIManager.kt`, `MenuBar.kt`, `DECISIONS.md`, `docs/user_guide/macros_and_rack.md`)
- **Chevron disclosure on every row**: Each row group in the 4×4 matrix (Deck A/B/BG/PV, the FX row, Transitions, Master, FX Sends, Master FX) now has a chevron button cycling **Faceplate → Bay → Deep Edit → Faceplate**, without leaving Performance Mode. While any row is expanded, every other still-collapsed row is hidden from the grid entirely (not just left the same size), so the expanded row and its Bay/Deep Edit panel get the freed screen space; collapsing back (or expanding a different row in Solo mode) restores the full 4×4 grid.
- **Deep Edit column headers & side-by-side layout**: Deep Edit's parameter grid now shows the same VAL/MIDI/LFO/SEQ/AUD column headers (and column-visibility kebab menu) Classic mode's Column 1 has, via `ParametersPanel.drawColumnHeaders` reused verbatim, and lays the parameter grid and the per-parameter Properties detail editor out side-by-side — like Classic mode's Columns 1 & 2 — instead of stacked vertically.
- **Bay (Tier 2)**: Opens a scrollable panel below the grid with that row's 4 knobs as a list and the same `MacroBindingInspector` Classic mode's Column 3 MACROS tab uses — rename, arm parameter-bind Learn, and edit Min/Max/Curve/Invert/Enabled, all without switching modes.
- **Deep Edit (Tier 3)**: For Deck rows, the FX row / Master FX, and Transitions/Master, adds the full parameter grid (`ParametersTabs.drawSectionTabs`/`drawDeckGroupContent`/`drawFxBankGroupContent`/`drawMixerGroupContent`) plus the per-parameter CV detail editor (`PropertiesPanel.draw`) below the Bay — the same LFO period/phase/morph/hold/slew, MIDI, SEQ, and AUD controls Classic mode's Parameters/Properties columns show, reused verbatim. Binding a macro knob to an LFO's period now works entirely from Performance Mode. (FX Sends doesn't have Deep Edit content of its own — its per-deck send levels are already reachable via each deck's own Deep Edit.)
- **Disclosure state persists across restarts**: which rows are in Bay/Deep Edit is saved (`UITheme.rackExpandedModules`) alongside the Solo/Multi setting, so your rack layout is exactly as you left it next launch.
- **Solo / Multi accordion**: A `[ SOLO | MULTI ]` toolbar toggle (persisted) controls whether expanding one module auto-collapses the others; a `Collapse All` button and matching View-menu items are also available.
- **Learn-mode pinning**: A module with one of its own knobs armed for Macro Learn is exempt from auto-collapse, and a persistent "Learning: ‹name› — Esc to cancel" indicator stays visible in the toolbar regardless of which module's Bay is open.
- **Esc priority stack**: cancels an armed Macro Learn first; otherwise collapses every expanded Rack module back to Faceplate; guarded so it never fires while a text field has focus.
- Expand/collapse never refocuses the FX row's FX1/FX2/MFX selection or re-runs the Super Knob/Metaknob sync — it's strictly a display change.

### Performance Matrix Deck Controls Parity, Randomize Dice (A, B, BG, PV, ALL) & Fade Speed Control (`PerformanceMatrixPanel.kt`, `DECISIONS.md`)
- **Randomization Dice for All Decks**: Added `[ ALL 🎲 ]` button at the right edge of the performance matrix tab strip for instant whole-rig randomization with undo snapshot, plus dedicated dice buttons (`🎲`) in each deck row header (Deck A, Deck B, Deck BG, Deck PV) for individual deck randomization.
- **Header Controls Parity for Decks BG and PV**: Enabled full header controls for all 4 decks in `LIVE QUAD` (and `LIVE CONSOLE`), including generator source badge, searchable preset dropdown combo (`presetSearchBG`, `presetSearchPV`), eject button (`⏏`) routing through `UIManager.triggerDeckEject(deck)`, and FX routing toggles (`[FX1][FX2]`) with MIDI/OSC learn.
- **Queue Navigation Parity**: Deck BG header connects directly to `BgQueueManager` with `< N/Total >` navigation and MIDI/OSC learn, while Deck PV provides a preview deck indicator and focus button.
- **Crossfader Fade Speed Control**: Added an interactive duration badge widget (`${mixer.xfadeSpeed.baseValue}s`) directly between the `[ AUTO ]` button and Transition Picker button on the Master / Transitions row header. Supports drag scrubbing, mouse scroll wheel, and right-click context menu with quick presets (`0.5s`, `1.0s`, `2.0s`, `4.0s`, `8.0s`), MIDI Learn, and OSC Learn.

### Mixer Shader & Engine Consolidation (`Mixer.kt`, `mixer.frag`, `Renderer.kt`)
- **Removed Legacy Mixer Bloom**: Removed the legacy 9-tap blur bloom from `Mixer` and `mixer.frag` (as well as `web/shaders/mixer.frag`). Bloom is now handled exclusively via the modular ISF `"bloom"` filter or transitions.
- **Consolidated Master Opacity into `masterLevel`**: Retired `mixer.masterAlpha` and `uAlpha` uniform, merging master opacity and gain strictly into `mixer.masterLevel` (`uMasterLevel`). Legacy sessions with `masterAlpha` automatically migrate seamlessly to `masterLevel`.
- **Removed Deprecated Mix Mode**: Deleted `Mixer.mode` and the legacy GLSL branching (`uMode`, `uBalance`, `uTex2`) in `mixer.frag`. Transitions are now 100% shader-driven through the ISF transition framework.
- **Parameters UI Cleanup**: Cleaned up the Mixer controls in `ParametersTabs.kt` and `ValueParamSection.kt` to reflect `Master Level` and eliminate the deprecated mix mode and bloom rows.

### Audio Hardware 5×2 Oscilloscope Grid & VU Meter Consolidation (`AudioEnginePanel.kt`, `docs/developer/ui.md`)
- **Deduplicated Stereo VU Meter**: Removed the redundant duplicate input meter from the left controls column, centralizing stereo input peak monitoring at the top of the right monitoring column.
- **Unified 5×2 Oscilloscope Grid**: Standardized all oscilloscopes to uniform 50 px height and organized them into a 5×2 grid with Raw Buffer on row 0 left directly beside Beat Sine (Oscillator) on row 0 right, followed by the four RMS energy bands (Full Mix, Bass Band, Mid Band, High Band) in the left column paired with their corresponding Flux transient bands (Full Mix Transient, Kick Transient, Snare Transient, Hat Transient) in the right column.

### Reorganized Preferences Category Ordering (`PreferencesPanel.kt`, `UIThemeTest.kt`, `docs/developer/ui.md`)
- **Streamlined Preferences Sidebar Flow**: Reordered the left navigation tabs in Preferences (`PreferencesPanel.kt`) to: **General**, **Shader Locations**, **Video & Display**, **Audio Hardware**, **Tempo & Sync**, **MIDI Controls**, **OSC Controls**, **Keyboard Shortcuts**, and **Web Broadcast**. This places critical assets and display/audio configuration directly beneath General settings.

### Live Console Preset Quick-Search & Header Controls MIDI/OSC Learn (`PerformanceMatrixPanel.kt`, `MidiMappingManager.kt`, `MidiPreferencesPanel.kt`, `docs/user_guide/macros_and_rack.md`)
- **Preset Quick-Search in Deck A/B Headers**: Added an integrated quick-search input field at the top of Deck A and Deck B preset dropdown combos in `LIVE CONSOLE`. Automatically focuses on open, filters scanned presets in real-time, and supports pressing `Escape` to instantly clear the search filter.
- **Right-Click MIDI & OSC Learn on Header Controls**: Right-clicking any interactive header control in `LIVE CONSOLE` now opens a context menu with direct **Learn MIDI**, **Learn OSC**, and clear mapping actions:
  - **Crossfader Track**: Learn MIDI / OSC for `Mixer/crossfade`, reset to center (`0.0`), and snap to Deck A or Deck B.
  - **Deck A & B Snap Badges (`[ A ]`, `[ B ]`)**: Learn MIDI for instant hardware snap triggers (`Global/snapDeckA`, `Global/snapDeckB`).
  - **Auto-Fade Button (`[ AUTO ]`)**: Learn MIDI for crossfader auto-fade triggering (`Global/autoFade`).
  - **PlayQueue Prev (`<`) & Next (`>`)**: Learn MIDI (`Global/queuePrev`, `Global/queueNext`) and Learn OSC (`Mixer/queuePrev`, `Mixer/queueNext`).
  - **Transition Queue Prev (`<`) & Next (`>`)**: Learn MIDI (`Global/transQueuePrev`, `Global/transQueueNext`) and Learn OSC (`Mixer/transQueuePrev`, `Mixer/transQueueNext`).
  - **FX Routing Toggles (`[FX1]`, `[FX2]`)**: Learn MIDI and Learn OSC for deck FX send routing (`$deckLabel/View/FxRouting`), with direct route switching menu items.
- **Visual Armed Indicators & Tooltip Mapping Feedback**: Header controls armed for MIDI learn display a cyan highlight border. Active MIDI channel/CC bindings are automatically appended to control tooltips.
- **New Global Actions in MIDI Subsystem**: Added `Global/autoFade`, `Global/snapDeckA`, and `Global/snapDeckB` with high-edge detection in `MidiMappingManager.processGlobalMidiEvents()` and registered them in the `MidiPreferencesPanel` global actions table.

### Live Console Master & Transitions Performance Header Controls (`PerformanceMatrixPanel.kt`, `docs/user_guide/macros_and_rack.md`, `DECISIONS.md`)
- **Integrated Horizontal Crossfader**: Embedded a full-featured zero-centered bipolar crossfader slider (`-1.0` Deck A to `+1.0` Deck B) into Row 4 (`MASTER / TRANSITIONS`) of the `LIVE CONSOLE` performance matrix tab. Supports left-click-drag scrubbing, mouse scroll wheel with fine/coarse modifiers, middle-click center reset to `0.0`, tick marks at endpoints and quarters, and a live amber indicator dot tracking active CV modulation and automated transitions.
- **Deck A & B Instant Snap Badges**: Added color-coded `[ A ]` (cyan/blue) and `[ B ]` (orange/amber) snap buttons at the ends of the crossfader track. Clicking either badge disarms Auto-VJ, halts active transitions, and immediately snaps the crossfader to -1.0 or +1.0.
- **Auto-Fade Trigger**: Added a dedicated `[ AUTO ]` / `[ FADING ]` button that smoothly fades the crossfader to the opposite deck over the configured `mixer.xfadeSpeed` duration, with instant click-to-cancel support.
- **Transition Picker & Modified Indicator**: Added a transition selector button with settings icon displaying the active transition shader or blend mode name, dirty unsaved marker (`*`), and instant access to `ShaderPickerPopup`. Presets (`.lsdtrans`) and shaders (`.fs`/`.isf`) can also be dropped directly onto the header or slider track.
- **Transition Queue Navigation**: Added Prev (`<`) and Next (`>`) navigation buttons with a status counter (`N/Total` or `"--"`) directly stepping through the active `TransitionQueueManager`.

### Performance Matrix Tab Streamlining: 4-Deck LIVE QUAD & Redundant Tab Removal (`PerformanceMatrixPanel.kt`, `docs/user_guide/macros_and_rack.md`)
- **True 4-Deck LIVE QUAD**: Replaced the 4th row (Transitions) in the `LIVE QUAD` performance tab with Deck PV (Preview), so `LIVE QUAD` now presents all four visual generation decks (Deck A, Deck B, Deck BG, Deck PV) with 4 macro knobs each.
- **Pruned Redundant Tabs**: Removed the legacy `DUAL DECKS` and `PREP & BG` tabs from the Performance Matrix. The Performance view is now streamlined to three purpose-built tabs:
  1. **`LIVE QUAD`**: 4 visual decks (A, B, BG, PV) with 16 knobs total.
  2. **`MASTER & FX`**: Dedicated 8-knob Transition and 8-knob Master performance surface.
  3. **`LIVE CONSOLE`**: Curated live show console pairing Deck A, Deck B, active FX Bank (with in-place chain selection & Super link buttons), and Master/Transitions.

### Fix FX Macro Knob Controls & Performance Console Button Responsiveness (`PerformanceMatrixPanel.kt`, `MacroPanel.kt`, `MacroEngine.kt`, `FxMacroSync.kt`, `Icons.kt`, `MacroEngineTest.kt`, `FontInspectorTest.kt`)
- **Performance Console FX Row Click Occlusion (`PerformanceMatrixPanel.kt`)**: Constrained the FX chain drag-and-drop hit target (`##perf_fx_drop_target`) to the title header area (`afterTitleY - boxTopY`) instead of spanning the entire group box. Prevents the invisible button from capturing mouse events and unblocks the `[FX1][FX2][MFX]`, `[C1][C2][C3]`, `[BYPASS]`, and `[Resync]` buttons and rotary knobs from being click-locked.
- **Clickable Chain Link / Unlink Icons (`PerformanceMatrixPanel.kt`, `Icons.kt`)**: Added standard Lucide `LINK` (`\ue102`) and `UNLINK` (`\ue19c`) chain-link icon buttons directly to the left of each FX slot knob (Slots 1–3) in the Performance Console's FX row. Users can now click the icon directly in Performance Mode to toggle a slot's link to the Super Knob without navigating to the Macro panel.
- **Effect Name Retention for Linked Slots (`FxMacroSync.kt`)**: Replaced the previous `(linked)` label override on macro controls with the slot's actual effect name (e.g. `Colorize`, `Luma Key`, or `FX1`). Knobs now consistently display the effect name under the knob face while the link icon indicates and controls link status.
- **Rotary Knobs in Macro Panel FX Tabs (`MacroPanel.kt`)**: Replaced the compact slider strip in `drawFxRackView` with rotary macro knobs via `drawMacroGrid()`, providing consistent rotary knobs across all tabs with mouse drag, scroll wheel fine-adjust, middle-click reset, selection, and MIDI learn.
- **Chain Switcher & Super Link Toggles in Macro Panel (`MacroPanel.kt`)**: Integrated the `[ Chain 1 ] [ Chain 2 ] [ Chain 3 ]` selector buttons and compact `[x] Slot 1 [x] Slot 2 [x] Slot 3` Super Knob Link checkboxes directly above the rotary knobs in Column 3's FX tabs.
- **Linked FX Slot Visual Knob Tracking (`MacroEngine.kt`)**: Added allocation-free synchronization in `MacroEngine.tick()` so linked FX slot knobs track the active chain's Super Knob / slot Metaknob value in memory, ensuring linked knobs visibly rotate in unison when turning the Super Knob.

### 4-Knob Canonical Bank Standardization, Master Alpha Defaults & MST Macro Tab (`MacroEngine.kt`, `MacroPanel.kt`, `PerformanceMatrixPanel.kt`)
- **4-Knob Standardization Across All Canonical Banks (`MacroEngine.kt`)**: Standardized all canonical macro banks (`DECK_A`, `DECK_B`, `DECK_BG`, `DECK_PV`, `TRANS`, `MASTER`, `FX_BANK_1`, `FX_BANK_2`, `FX_SENDS`, `MASTER_FX`) to exactly 4 knobs. Transitions and Master banks no longer allocate redundant 8 knobs, ensuring uniform 4-knob single-row layout across the entire interface. Older sessions with 8-knob Transition/Master banks automatically clamp to the first 4 knobs upon load.
- **Master Composite Alpha Smart Defaults (`MacroEngine.kt`)**: Initialized default bindings for the `MASTER` macro bank targeting the 4 core composite layers: `ALPHA A` (`Mixer/levelA`), `ALPHA B` (`Mixer/levelB`), `ALPHA BG` (`Mixer/levelBG`), and `MASTER` (`Mixer/masterLevel`).
- **FX Sends Smart Defaults (`MacroEngine.kt`)**: Initialized default bindings for `FX_SENDS` targeting `SEND A`, `SEND B`, `SEND BG`, and `SEND PV` (`$deck/FXChain/DryWet`).
- **Dedicated `MST` Tab in Column 3 Macro Panel (`MacroPanel.kt`)**: Added the `MST` tab button to the macro deck selector (`[ A | B | BG | PV | TRANS | MST | FX1 | FX2 | MFX ]`). Selecting `TRANS` switches to `Mixer` parameters with `TRANS` sub-tab; selecting `MST` switches to `Mixer` parameters with `CTRL` sub-tab. The preview monitor displays `PREVIEW: MASTER` for MST and `PREVIEW: TRANSITION` for TRANS.
- **Performance Matrix `MASTER & FX` Tab Redesign (`PerformanceMatrixPanel.kt`)**: Replaced the previous 2-row duplicate groups with 4 focused, single-row (4-knob) group boxes: `TRANSITIONS` (4 knobs), `MASTER` (4 knobs), `FX SENDS` (4 knobs), and `MASTER FX` (4 knobs).

### Macro Bank Knobs 5-8 Retirement & Clamping on Session Restore (`SessionSerializer.kt`, `SessionStateTest.kt`)
- **Deck Macro Bank Sizing Clamping (`SessionSerializer.kt`)**: When restoring session state (`loadSession`), canonical macro banks are now strictly clamped to `MacroEngine.defaultKnobCountFor(canonicalId)` (4 knobs for Decks A/B/BG/PV, FX banks, and FX sends; 8 knobs for Transitions and Master). Prevents legacy sessions with pre-FX-migration 8-knob deck banks from resurrecting orphaned Knobs 5–8 in Classic Mode's Column 3 MACROS panel.
- **Legacy Session Sanitization**: Cleaned up legacy 8-knob records and residual hardcoded bindings on generator banks in `library/last_session.json` to 4 clean, unbound knobs.

### Fix Font Atlas Build Timing, Corrupted Glyph Fallback & Wayland Platform Logging (`UITheme.kt`, `UIManager.kt`, `Main.kt`, `WindowFrameController.kt`)
- **Synchronous Font Atlas Building (`UITheme.kt`)**: Added immediate `atlas.build()` inside `UITheme.loadFonts(io)` right after adding font memory buffers and glyph ranges. Previously, `atlas.build()` was deferred until the first frame render call. Under ZGC (`-XX:+UseZGC`), the temporary JNI critical array pointers (`MAIN_RANGES`, `ICON_RANGE`) released during `addFontFromMemoryTTF` were subject to memory unpinning/relocation during startup asset and shader loading, leaving Dear ImGui with corrupted glyph ranges that failed to bake Latin characters and caused all UI text to fall back to `?` (Inter) or `◆` (JetBrains Mono).
- **Font Unload Lifecycle Cleanup (`UITheme.kt`, `UIManager.kt`)**: Added `UITheme.unloadFonts()` called during `UIManager.dispose()` to reset `isLoaded = false` when destroying the ImGui context, preventing cross-test state leakage and dangling native pointer crashes (`ImFont::GetFontBaked`) when multiple ImGui contexts run within the same JVM.
- **Wayland Platform Guards (`Main.kt`, `WindowFrameController.kt`)**: Guarded `glfwSetWindowIcon` and `glfwGetWindowPos` / `glfwSetWindowPos` calls when running on Wayland (`GLFW_PLATFORM_WAYLAND`), eliminating repeated `GLFW_FEATURE_UNAVAILABLE` errors logged on Linux Wayland environments.

### Fix OSC Engine Lifecycle Thread Safety & Intermittent Test Failures (`OscEngine.kt`, `OscEngineTest.kt`)
- **Lifecycle Synchronization**: Added `@Synchronized` to `OscEngine.start()` and `OscEngine.stop()`, marked channel and receiver thread references as `@Volatile`, and joined the background receiver thread (`receiverThread?.join(1000L)`) on `stop()` to prevent unjoined, interrupted threads from racing and closing channels created in subsequent sessions.
- **Dedicated Channel Parameter**: Passed the newly bound `DatagramChannel` directly into `receiveLoop(channel: DatagramChannel)` instead of resolving through the global mutable singleton field, preventing race conditions during rapid start/stop sequences.
- **Test Resilience & Retries**: Enhanced loopback test cases in `OscEngineTest.kt` to retry sending UDP datagrams within the `waitUntil` poll loop and added descriptive assertions, eliminating intermittent `Condition not met within 2000ms` failures caused by packet drops or receiver startup timing.

### Hard Consolidation of Transitions & "Elite 8" Curated Transition Suite (`ISFTransitionRegistry.kt`, `default_transitions/`, `Mixer.kt`, `FileSystemManager.kt`, `build.gradle.kts`)
- **Complete Legacy Deprecation**: Removed 10 legacy, simplistic mathematical blend modes and untextured geometric wipes (`additive_blend`, `screen_blend`, `multiply_blend`, `max_blend`, `wipe_horizontal`, `wipe_vertical`, `radial_wipe`, `luma_wipe`, `glitch_transition`, `zoom_fade`).
- **Curated "Elite 8" Transition Suite**:
  - **`linear_crossfade.fs`**: Pristine S-curve dissolve with selectable Perceptual Cosine, Linear, and Equal Power curve modes to prevent mid-crossfade perceptual luminance dips.
  - **`luminous_flash.fs`**: Exponential Gaussian exposure overdrive and bloom flare with tunable color temperature (-1.0 icy strobe to +1.0 warm tungsten) and spread, designed for high-energy drop transitions.
  - **`film_burn.fs`**: 35mm celluloid burn featuring multi-octave procedural fractal noise erosion with intense chromatic glowing combustion contours (Fiery Ember, Electric Violet, Acid Green).
  - **`noise_dissolve.fs`**: Multi-octave domain-warped fractal noise erosion with soft feathered contours and subtle chromatic fringing.
  - **`liquid_displacement.fs`**: Interactive cross-deck vector morphing where Deck A and Deck B dynamically displace each other's UV coordinates based on luminance gradient fields.
  - **`kinetic_zoom.fs`**: High-speed camera crash zoom with multi-tap radial velocity streak blur, edge chromatic dispersion, and exponential acceleration curves.
  - **`vortex_swirl.fs`**: Gravitational singularity twisting Deck A into a spiraling vortex at the frame center, peaking at midpoint, and unwinding into Deck B with chromatic flare.
  - **`cyber_datamosh.fs`**: Video compression breakdown emulating digital I-frame / P-frame corruption, macroblock displacement, horizontal sync tear, and chromatic shear.
- **Factory Transition Presets & Playlists**: Shipped 8 curated `.lsdtrans` presets and the default `festival_elite.lsdtransplay` playlist for `TransitionQueueManager` and AutoVJ.
- **Engine Streamlining**: Cleaned up legacy mode-to-transition switching in `Mixer.kt` and automated transition asset packaging in `build.gradle.kts` and `FileSystemManager.kt`.

### Premier 8-Generator Procedural ISF v2.0 Suite (`VisualSourceRegistry.kt`, `SourceDocRegistry.kt`, `default_sources/`, `library/sources/`, `web/sync_manifest.json`, `VisualSourceManifestTest.kt`)
- **Curated 8-Generator Core Lineup**: Established an elite, high-variety catalogue of built-in pure ISF v2.0 generators:
  - **`mandala`** (Harmonic Curves): 4-arm Lissajous harmonic curve engine with 300+ curated recipes.
  - **`dynamic_spiral`** (Particle Dynamics): High-performance particle streak dynamics with wave frequencies and shear.
  - **`icosa_h3`** (Sacred Polyhedra): Native 3D $H_3$ Coxeter raymarcher with duality morph and stellation CSG.
  - **`domain_warp_fluid`** (Organic Fluid): Multi-scale domain-warped fBm fluid simulation with curl noise, dynamic vorticity, surface specular normals, and 5 color palettes.
  - **`gyroid_hyperspace`** (3D Minimal Surfaces): Native 3D raymarcher rendering Triply Periodic Minimal Surfaces (TPMS) with continuous morphing between Gyroid, Schwarz P, and Neovius minimal surfaces, volumetric internal radiance, and camera flight.
  - **`celestial_engine`** (Sacred Geometry & Op-Art): Multi-symmetry sacred geometry and op-art generator combining Flower of Life overlapping circles, concentric harmonic rings, phase twisting, and moiré fringes.
  - **`hyper_slice`** (Higher Dimensions): Raymarched 3D cross-section MRI scan through 4D 120-cell (600 vertices) and 600-cell (120 vertices) polytopes using the $H_4$ Coxeter reflection group with 4D hyper-rotations ($XW, YW, ZW$) and Wythoff facet morphing.
  - **`chladni_cymatics`** (Physics & Cymatics): Physical 2D acoustic plate resonance simulation computing standing wave nodal harmonics across square and circular boundaries with particle accumulation physics and antinode fluid inversion.
- **Canonical Source Packaging Architecture**: Migrated bundled sources to canonical `src/main/resources/default_sources/`, syncing automatically into `library/sources/` on clean setups via `VisualSourceRegistry.ensureDefaultSources()`.
- **Web Subsystem Parity**: Transpiled all 5 new generators to GLSL ES 3.0 WebGL2 shaders (`web/shaders/`) via `sync_web.py --apply` and added to `web/sync_manifest.json`.
- **Documentation & Manifest Verification**: Registered all source descriptions and parameter tooltips in `SourceDocRegistry.kt`, updated `docs/user_guide/visual_sources.md`, and added comprehensive multi-source validation in `VisualSourceManifestTest.kt`.

### Curated Multi-Chain FX Banks Suite (`library/fx_banks/`, `defaults/fx_banks/`, `build.gradle.kts`, `FileSystemManager.kt`, `FXPresetSerializationTest.kt`, `docs/user_guide/presets_and_library.md`)
- **5 Multi-Chain Performance FX Banks (`.lsdfxbank`)**: Curated and bundled 5 complete 3-chain rack presets (up to 9 serial effects each) ready to load across FX1, FX2, or MFX:
  - `club_master_finishers.lsdfxbank` (MFX): Mastering optical warmth, stage laser anamorphic glare, and drop weapon strobe impact.
  - `psychedelic_warp_and_flow.lsdfxbank` (FX1): Viscous fluid ripple smearing, kaleidoscopic zoom fractal breakdown, and 3D elevation feedback.
  - `analog_tape_and_retro_terminal.lsdfxbank`: Grindhouse VHS tape tracking error, pop-art CMYK halftone rosettes, and cyberpunk CRT terminal.
  - `glitch_strobe_and_tactical_recon.lsdfxbank` (FX2): Audio-reactive beat flash gating, tactical FLIR thermal heat camera, and digital bitcrush mosaic.
  - `liquid_chrome_and_prisms.lsdfxbank`: Raytraced 3D chrome sphere, cellular Voronoi diamond facet refractions, and cosmic accretion vortex swirl.
- **Out-of-the-Box Starter Bank Assignments & Session Persistence**:
  - Automatically initializes `MFX` to **Club Master Finishers**, `FX1` to **Psychedelic Warp and Flow**, and `FX2` to **Liquid Chrome and Prisms** on fresh launch or empty startup, giving users immediate hands-on control over 9 loaded effects across all three banks.
  - Extended `MixerDto` and `SessionSerializer` to save and restore the full 3-bank FX state in `last_session.json`.
- **Distribution & Seeding**: Added `fx_banks` syncing to `SyncDefaultsTask` and `PrepareDefaultAssetsTask` in `build.gradle.kts`, and automatic classpath resource extraction in `FileSystemManager.ensureDefaultLibrary()`.

### Expanded 3-Slot FX Chains Suite (`library/fx_chains/`, `defaults/fx_chains/`)
- **5 New High-Impact FX Chains (14 Total Chains)**:
  - `laser_concert_anamorphic.lsdfxchain`: `anamorphic_streak` → `bloom` → `color_levels`
  - `pop_art_comic_print.lsdfxchain`: `neon_edge` → `halftone` → `gradient_map`
  - `grindhouse_vhs_bootleg.lsdfxchain`: `vhs_glitch` → `retro_crt` → `color_levels`
  - `prismatic_crystal_kaleidoscope.lsdfxchain`: `faceted_glass` → `kaleidoscope` → `rgb_split`
  - `cosmic_black_hole_vortex.lsdfxchain`: `vortex_swirl` → `luma_displace` → `polar_tunnel`

### Phase 4 Curated High-Quality Cleanroom ISF FX Suite (`default_filters/`, `ISFFilterRegistry.kt`, `ISFAutoBindEngine.kt`, `ISFFilterTest.kt`, `docs/licenses/SHADERS_LICENSE.md`)
- **Cleanroom High-Quality ISF FX Suite (Phase 4 - Print, Optics, Glitch & Prisms)**: Added 5 native, permissively licensed (MIT) image filters engineered from scratch for commercial distribution:
  - `halftone.fs` (Option B): 4-plate lithographic CMYK screen angles (15°, 75°, 0°, 45°) with anti-aliased dot rosettes, monochrome newsprint, and paper tint.
  - `anamorphic_streak.fs` (Option B): Concert laser & anamorphic horizontal exponential streak glare with chromatic blue/cyan dispersion and optional starburst cross.
  - `vhs_glitch.fs` (Option B): Magnetic videotape mechanics including horizontal tracking jitter, bottom head-switching bar, Y/C chrominance delay, and RF static dropouts.
  - `vortex_swirl.fs` (Option B): Logarithmic gravitational accretion vortex swirl with smooth cubic Hermite falloff and wavelength-dependent angular refraction.
  - `faceted_glass.fs` (Option B): Dynamic cellular Voronoi crystal gem facets with 3D prism refraction, surface normal glints, and bevel highlights.
- **ISF Metaknob Auto-Bind & Curated Presets**: Added responsive Metaknob defaults in `ISFAutoBindEngine` for all 5 Phase 4 filters (`dotScale`, `streakIntensity`, `trackingJitter`, `twist`, and `refraction`).
- **Bundled Registration & Automated Tests**: Registered in `ISFFilterRegistry.bundledFilters` (26 bundled filters total) and verified in `ISFFilterTest`.
- **Shaders License Audit Log**: Updated `docs/licenses/SHADERS_LICENSE.md` with all 5 Phase 4 filters.

- **9 Resolume-Inspired Curated FX Chains**: Generated and bundled 9 high-impact 3-slot FX chains in `library/fx_chains/` designed for live electronic music, techno, bass music, and club/festival visual performance:
  - `hyperspace_trip.lsdfxchain`: Psychedelic trance warp combining `kaleidoscope` (polyhedral mirror) → `radial_blur` (stochastic dithered zoom) → `color_levels` (filmic Oklab punch).
  - `the_drop_weapon.lsdfxchain`: Bass music / EDM drop impact chaining `directional_blur` (motion streak) → `video_strobe` (rhythmic beat flash gating) → `rgb_split` (spectral chromatic aberration).
  - `cyberpunk_1984.lsdfxchain`: Retro-futuristic cyberpunk terminal chaining `pixelate` (honeycomb crystal mosaic) → `retro_crt` (aperture grille phosphor scanlines) → `gradient_map` (duotone cyber neon grading).
  - `liquid_mercury.lsdfxchain`: Fluid metallic displacement chaining `wave_displace` (concentric ripples) → `fluid_smear` (persistent curl fluid advection) → `luma_displace` (normal refraction).
  - `neon_wireframe.lsdfxchain`: Vector glowing outline aesthetics chaining `neon_edge` (angle-to-hue Sobel) → `pinch_bulge` (spherical optic lens) → `bloom` (high-pass diffusion).
  - `wormhole_flight.lsdfxchain`: Deep space vortex chaining `polar_tunnel` (log-polar warp) → `radial_blur` (high-speed zoom streaks) → `feedback` (recursive rotation trails).
  - `flir_predator_vision.lsdfxchain`: Sci-fi tactical optics chaining `thermal_scanner` (FLIR Ironbow heat camera) → `directional_blur` (sensor streak) → `pixelate` (recon block mosaic).
  - `liquid_chrome_dimension.lsdfxchain`: Surreal reflective chrome dimension chaining `mirror_sphere` (raytraced 3D chrome orb) → `wave_displace` (liquid surface waves) → `color_levels` (high-contrast punch).
  - `2d_to_3d_elevation_with_feedback.lsdfxchain`: Iconic Liquid LSD elevation chaining `3d_elevation` (heightmap 3D mesh) → `feedback` (recursive camera rotation) → `color_levels` (ACES highlight curve).
- **Automated Validation**: Integrated automated generation and roundtrip deserialization verification in `FXPresetSerializationTest.kt`.

### Phase 3 Curated High-Quality Cleanroom ISF FX Suite (`ISFFilterRegistry.kt`, `ISFAutoBindEngine.kt`, `ISFFilterTest.kt`, `default_filters/`, `docs/licenses/SHADERS_LICENSE.md`)
- **Cleanroom High-Quality ISF FX Suite (Phase 3 - Advanced Synthesis & Temporal FX)**: Added 5 native, permissively licensed (MIT) image filters engineered from scratch for commercial distribution, fluid dynamics, and live rhythmic performance:
  - `luma_displace.fs` (Option B): 2D surface normal gradient refraction simulating liquid marbling, oily fluids, and melting glass with multi-spectral chromatic dispersion.
  - `video_strobe.fs` (Option B): Multi-mode rhythmic strobe and persistent 2-pass frame freeze gate with beat flash modes (Black Gate, White Flash, Invert/Negative, Spectral Swap) and duty cycle modulation.
  - `fluid_smear.fs` (Option B): Persistent 2-pass fluid curl-noise advection simulating organic liquid melting, ink diffusion, and viscous paint smearing with gravitational drift.
  - `thermal_scanner.fs` (Option B): Tactical FLIR thermal camera and military night vision optics with heat bloom, sensor noise grain, and optic vignette across 3 false-color sensor modes (FLIR Ironbow, Military Green NVG, Rainbow Heat).
  - `mirror_sphere.fs` (Option B): Raytraced 3D chrome mirror sphere reflecting the visual environment with surface normals, Schlick Fresnel rim glow, specular glints, and chromatic dispersion curvature.
- **ISF Metaknob Auto-Bind & Curated Presets**: Added responsive Metaknob defaults in `ISFAutoBindEngine` for all 5 Phase 3 filters (`refractAmount`, `rate`, `smearAmount`, `intensity`, and `sphereRadius`).
- **Bundled Registration & Automated Tests**: Registered in `ISFFilterRegistry.bundledFilters` and added automated test coverage in `ISFFilterTest`.
- **Shaders License Audit Log**: Updated `docs/licenses/SHADERS_LICENSE.md` with all 5 Phase 3 filters.

### Phase 2 Curated High-Quality Cleanroom ISF FX Suite (`ISFFilterRegistry.kt`, `ISFAutoBindEngine.kt`, `ISFFilterTest.kt`, `default_filters/`, `docs/licenses/SHADERS_LICENSE.md`)
- **Cleanroom High-Quality ISF FX Suite (Phase 2 - Optics, Glitch & Texture)**: Added 6 native, permissively licensed (MIT) image filters engineered from scratch for commercial distribution, zero-compromise visual quality, and high audio-reactivity:
  - `directional_blur.fs` (Option 1b): Stochastic dithered directional motion blur with continuous angle rotation, exponential decay, and bidirectional streak diffusion that eliminates stepping artifacts.
  - `wave_displace.fs` (Option 2b): Dual-mode fluid displacement providing both Cartesian X/Y cross-waves and aspect-corrected concentric liquid droplet ripples with seamless mirror boundary wrapping.
  - `pixelate.fs` (Option 3b): Multi-lattice aspect-preserving pixelation supporting Square Blocks, Diamond / 45-degree Rhombus, and Hexagonal Honeycomb crystal lattices with optional retro color depth quantization.
  - `retro_crt.fs` (Option 4b): Authentic analog CRT monitor simulation with barrel tube curvature, RGB phosphor triad sub-pixel aperture grille, horizontal scanline rasterization, and glass corner vignette.
  - `pinch_bulge.fs` (Option 5b): Aspect-preserving spherical lens deformation with cubic Hermite smoothstep falloff for seamless boundary transitions (positive values bulge/magnify, negative values pinch/funnel).
  - `neon_edge.fs` (Option 6b): Directional Sobel edge detection with edge orientation angle mapped to vibrant glowing neon color palettes (Cyber Rainbow, Electric Cyan/Pink, Toxic Acid Green, Magma Flame) with dark background or overlay compositing.
- **ISF Metaknob Auto-Bind & Curated Presets**: Added responsive Metaknob defaults in `ISFAutoBindEngine` for all 6 Phase 2 filters (`blurAmount`, `amplitude`, `pixelSize`, `scanlineIntensity`, `amount`, and `edgeStrength`).
- **Bundled Registration & Automated Tests**: Registered in `ISFFilterRegistry.bundledFilters` and added automated test coverage in `ISFFilterTest` validating header parsing, inputs, and parameter binding.
- **Shaders License Audit Log**: Updated `docs/licenses/SHADERS_LICENSE.md` with all 6 Phase 2 filters.

### Phase 1 Curated High-Quality Cleanroom ISF FX Suite & Shaders License Audit Log (`ISFFilterRegistry.kt`, `ISFAutoBindEngine.kt`, `ISFFilterTest.kt`, `default_filters/`, `docs/licenses/SHADERS_LICENSE.md`)
- **Cleanroom High-Quality ISF FX Suite (Phase 1)**: Added 6 native, permissively licensed (MIT) image processing filters engineered from scratch for commercial distribution and zero-compromise visual quality:
  - `kaleidoscope.fs` (Option 1b): Multi-axis polyhedral mirror with dynamic aspect-ratio correction, continuous triangle-wave sector reflection, and audio-reactive zoom and rotation.
  - `radial_blur.fs` (Option 2b): Stochastic dithered multi-tap radial zoom burst with screen-space jitter, eliminating concentric stepping rings at large blur radii.
  - `rgb_split.fs` (Option 3a+b Synthesizer): Dual-mode chromatic aberration offering both a fast 3-tap discrete RGB channel glitch and a 12-tap continuous spectral lens dispersion approximating physical Cauchy prism refraction.
  - `polar_tunnel.fs` (Option 4b): Aspect-preserving infinite logarithmic polar tunnel with spiral twist, azimuthal symmetry folding, seamless mirror wrapping, and singularity depth fog.
  - `color_levels.fs` (Option 5b): Mastering-grade perceptual color grading in Oklab color space (preserves hue without saturation blow-out), ACES filmic highlight rolloff shoulder, and anti-banding triangular dither.
  - `gradient_map.fs` (Option 6b): Multi-stop perceptual gradient duotone colorizer with 7 curated filmic palettes (Cyberpunk, Infrared Thermal, Sunset Gold, Acid Green, Vaporwave, Magma Fire, Deep Oceanic), dynamic phase cycling, and YIQ hue rotation.
- **ISF Metaknob Auto-Bind & Curated Presets**: Hand-curated responsive Metaknob defaults in `ISFAutoBindEngine` for all 6 new filters, ensuring each filter has an immediate, expressive physical macro knob upon loading.
- **Bundled Registration & Automated Tests**: Registered in `ISFFilterRegistry.bundledFilters` and added automated test coverage in `ISFFilterTest` validating header parsing, inputs, and parameter binding.
- **Shaders License Audit Log (`docs/licenses/SHADERS_LICENSE.md`)**: Established an explicit licensing audit log tracking origin, author credit, commercial viability, and permissive licensing (MIT / CC0) for all bundled filters and generators.

### Two-Tier FX Macro Knobs (Chain Super Knob + Effect Metaknobs) & ISF Auto-Bind Engine (`FxMetaBinding.kt`, `ISFAutoBindEngine.kt`, `ISFFilter.kt`, `ISFModels.kt`, `FxChain.kt`, `FxBank.kt`, `FXChainMacroStrip.kt`, `MacroPanel.kt`, `ParametersTabs.kt`, `AssetType.kt`, `FileSystemManager.kt`, `FXBrowserPanel.kt`, `ISFAutoBindEngineTest.kt`, `FxChainSuperKnobTest.kt`)
- **ISF Auto-Bind Engine**: Every ISF filter now gets a sensible default Metaknob binding automatically, even shaders never hand-configured — resolved via user override (cached by shader content hash), then a curated table for bundled filters, then a heuristic over the shader's declared `INPUTS` (the new `IDENTITY` property, semantic name matching with automatic exponential curves for time/frequency-like names, single/normalized-float fallback, and a Dry/Wet safety net as a last resort).
- **Chain Super Knob with Soft-Takeover Linking**: Each FX chain now has a Super Knob that drives its 3 slots' Metaknobs when linked. Relinking a slot (or loading a new filter into an already-linked one) arms soft-takeover instead of snapping the Metaknob to the Super Knob's current position — it only starts following once the Super Knob's movement reaches it, mirroring the app's existing MIDI/OSC hardware pickup behavior.
- **FX Rack Performance Strip**: New Traktor/Mixxx-style strip (Super Knob + per-slot Metaknob/Link/Focus controls) in the Parameters panel above each chain's slot accordion, and as a dedicated view replacing the generic knob grid on Column 3's FX1/FX2/MFX tabs. Single FX Focus Mode swaps the 3 knobs to a focused effect's own top parameters. Right-click a Metaknob to rebind it.
- **Library Browser FX Bank Support**: Added `.lsdfxbank` listing/filtering/loading (`Load to FX1/FX2/MFX`) to the FX browser, plus a fix for stock/single/chain FX "Load to Deck" menus that were previously limited to Chain 1 only — they now nest a Chain 1/2/3 selector.
- **Known tradeoff**: hardware MIDI/OSC bindings on FX Rack knobs are per-path (consistent with the rest of the app), so a physical knob bound to a slot's Metaknob in Group Mode does not carry over to that slot's Focus Mode parameter rows — see `docs/user_guide/macros_and_rack.md`.

### 3-Chain FX Banks & Multi-Chain Architecture (`FxBank.kt`, `FxChain.kt`, `Deck.kt`, `Mixer.kt`, `Renderer.kt`, `ParametersTabs.kt`, `ParametersState.kt`, `FXPresetModels.kt`, `PresetRepository.kt`, `FileSystemManager.kt`, `FxBankTest.kt`)
- **Traktor / Mixxx-Style 3-Chain Banks**: Re-architected FX banks (`FX1`, `FX2`, and `MFX`) so each bank hosts 3 serial FX chains (`chain1` → `chain2` → `chain3`), with each chain hosting 3 ISF filter slots. Provides up to 9 effects per bank and up to 27 total effects across the system.
- **Horizontal Subtabs UI**: Added horizontal subtabs `[ Chain 1 ] [ Chain 2 ] [ Chain 3 ]` within the Parameters panel for each FX bank. Each chain provides independent bypass, chain wet/dry (`$bankLabel/C$chainNum/DryWet`), and individual slot accordion sections (`$bankLabel/C$chainNum/FX$slotNum/*`).
- **Master FX (MFX) Parity**: Replaced raw `masterFxSlots` with a full `FxBank("MFX")`, giving the master output full 3-chain capability with identical UI, parameter naming, and preset saving.
- **4-Buffer Ping-Pong GPU Architecture**: Transitioned offscreen rendering to a 4-buffer architecture per deck/mixer (inner scratch pair `fxPingFBO`/`fxPongFBO` for intra-chain slot passes, and outer alternating pair `fxChainOutFBO`/`fxBankOutFBO` for inter-chain progression). Eliminates GPU driver texture feedback loop aliasing.
- **Modulatable Deck Routing**: Added discrete modulatable parameter `View/FxRouting` (0 = None, 1 = FX1, 2 = FX2) to each deck under the View subtab, allowing dynamic CV and MIDI modulation of FX routing.
- **Preset Persistence (`.lsdfxbank`)**: Added `FXBankDto` for bank presets saved in `library/fx_banks/`, added `dryWet` to `FXChainDto`, and extended `PresetRepository` with asynchronous bank save/load methods.

### FX Bank Parameter Path & Dead Code Cleanup (`Mixer.kt`, `MacroEngine.kt`, `Deck.kt`, `FXPresetModels.kt`, `FXBrowserPanel.kt`, `BrowserActionToolbar.kt`, `FXItemApplier.kt`, `FxBankTest.kt`)
- **FX1/FX2 Parameter Path Parity**: Renamed `Mixer`'s internal bank labels from `"Bank 1"`/`"Bank 2"` to `"FX1"`/`"FX2"`, aligning registered parameter paths (`FX1/DryWet`, `FX2/DryWet`) with UI tab labels and `MacroEngine` lookup keys. Updated `MacroEngine.canonicalIdForDeckLabel` to map `"FX1"` and `"FX2"` directly to `FX_BANK_1` and `FX_BANK_2`.
- **Deck FX Dead Code Removal**: Removed legacy slot mutation methods (`toFxSlotDto`, `applyFxSlot`, `clearFxSlot`, `applyFxChain`, `toFxChainDto`) from `Deck.kt` that were allocating throwaway arrays on unassigned decks. Callers in browser toolbars and item appliers now target `deck.assignedFxBank` directly.
- **DTO Documentation Correction**: Corrected stale doc comments in `FXPresetModels.kt` describing `FXChainDto` as 4 slots to reflect the actual 3-slot count.
- **Regression Tests**: Added `testFxBankLabelsAndParameterPaths` and `testMacroEngineCanonicalIdForFxBanks` in `FxBankTest.kt`.

### Parameters Panel FX Tabs Layout & Label Alignment (`ParametersRenderer.kt`, `ParametersTabs.kt`)
- **Indentation for FX Tabs**: Added `PARAM_INDENT` (6f) indentation to `drawFxBankGroupContent` (FX1, FX2 tabs) and `drawMixerFxTab` (MFX tab), ensuring header rows (`FX CHAIN`, `MASTER FX CHAIN`), slot rows, and parameter rows match the standard visual alignment of Deck A, B, BG, PV, and Mixer tabs.
- **Fixed Parameter Label Positioning Over VAL Dial**: In `ParametersRenderer.drawParamRow`, replaced `ImGui.sameLine(cursorStartX)` with `ImGui.setCursorPosX(cursorStartX)`. When rendering unindented or root-aligned rows (`cursorStartX == 0.0f`), ImGui previously fell back to default item spacing after the row's options button, shifting "Wet/Dry" and filter parameter names one column to the right on top of the VAL dial. Parameter names now reliably render in the label column.

### Direct MIDI Control for Modulator Variables & In-Situ MIDI Learn (`ParametersState.kt`, `MidiMappingManager.kt`, `BeatDivisionSlider.kt`, `CustomRangeSlider.kt`, `MidiPreferencesPanel.kt`, `performance_controls.md`)
- **Direct Modulator Variable Addressing**: Extended `MidiMappingManager` to support hierarchical parameter paths (`<parameterPath>:mod/<modulatorIndex>/<propertyName>`, e.g. `Deck A/geometry/zoom:mod/0/subdivision`), enabling direct hardware control of internal LFO speeds/subdivisions, depths, min/max bounds, asymmetry, morphing, and sample & hold without using Macro knobs.
- **Dynamic Modulator Resolution & Allocation-Free Dispatch**: Updated `ResolvedMidiBinding` to delegate reading and writing dynamically to `ModulatorPropertyAccessor` via `getCurrentValue()` and `applyValue()`. Seamlessly handles continuous CCs, relative rotary deltas (Binary Offset, Signed Bit, Two's Complement), discrete buttons/pads (Momentary, Toggle, Step +/-), exponential slew smoothing ($0 \dots 250\,\text{ms}$), and soft takeover (pickup).
- **In-Situ Right-Click "Learn MIDI" Menus**: Added right-click context menus to LFO and modulator sliders (`BeatDivisionSlider`, `CustomRangeSlider`) alongside OSC learn. Armed sliders display a pulsing cyan/blue outline and contextual status tooltip while awaiting controller input.
- **Preferences UI Label Formatting**: The Parameter Mappings table in `MidiPreferencesPanel` now formats modulator paths into clean, readable labels (e.g. `Deck A/geometry/zoom [LFO 1 Speed]`) with full path inspection on hover.
- **Soft Takeover Verification Alignment**: Aligned `isSoftTakeoverActive` in both `MidiMappingManager` and `OscMappingManager` to evaluate pickup state correctly, preventing false "Takeover Synced" displays prior to physical pickup.

### Direct OSC Control for Modulator Variables & In-Situ OSC Learn (`ModulatorPropertyAccessor.kt`, `OscMappingManager.kt`, `OscLearnState.kt`, `BeatDivisionSlider.kt`, `CustomRangeSlider.kt`, `OscPreferencesPanel.kt`, `performance_controls.md`)
- **Direct Modulator Variable Addressing**: Added hierarchical OSC parameter path addressing (`<parameterPath>:mod/<modulatorIndex>/<propertyName>`, e.g. `Deck A/geometry/zoom:mod/0/subdivision`) allowing incoming OSC messages to directly modulate internal LFO speeds/periods, depths, phases, morphing, asymmetry/duty cycle, sample & hold, DC offset, and envelope followers without consuming Macro knobs.
- **Shared Accessor & Mutator (`ModulatorPropertyAccessor`)**: Created an allocation-free utility object to read and write `CvModulator` properties safely and format user-friendly labels. Replaced `MacroEngine`'s private property applicator with this shared implementation.
- **Dynamic Slew & Soft Takeover for Modulators**: Extended `OscMappingManager` target resolution to apply full min/max range scaling, value inversion, exponential slew smoothing ($0 \dots 250\,\text{ms}$), and soft takeover (pickup) to modulator properties dynamically each frame.
- **In-Situ Right-Click "Learn OSC" Menus**: Added right-click context menus on all LFO and modulator sliders (`BeatDivisionSlider`, `CustomRangeSlider`) as well as base value sliders (`ValueParamSection`), allowing immediate click-to-bind OSC learning directly on the control surface. Armed sliders display a pulsing amber outline and contextual status tooltip.
- **Preferences UI Label Formatting**: The Address Mappings table in `OscPreferencesPanel` now formats modulator paths into clean, readable labels (e.g. `Deck A/geometry/zoom [LFO 1 Speed]`) with full path inspection on hover.

### Parameters VAL Cell Modulator Mute Toggle (`ParametersRenderer.kt`, `ParametersPanel.kt`, `ParametersValMuteTest.kt`, `modulation.md`)
- **Toggle Row Modulation via VAL Cell**: Right-clicking (mouse button 1) or middle-clicking (mouse button 2) the VAL cell now toggles mute (bypass) for all modulators on that parameter row instead of destructively clearing them via `param.reset()`.
- **Safe Reset on Empty Modulator Rows**: If no modulators are active on the parameter row, middle-clicking the VAL cell safely resets the base value to factory default.
- **Row Menu Mute/Unmute**: Added "Mute all modulators" / "Unmute all modulators" to the row context menu (`row_menu_$paramKey`).
- **Tooltips & Documentation**: Updated tooltips on the VAL column header and VAL cells, and updated the User Guide shortcuts table to document row-level modulation mute toggling.

### Architectural Compliance & ImGui Widget Hardening (`ValueParamSection.kt`, `Lfo1Section.kt`, `Lfo2Section.kt`, `SeqSection.kt`, `PlaylistManagerTest.kt`, `DECISIONS.md`)
- **Zero-Allocation ImGui Modulator & Parameter Dropdowns**: Pre-allocated reusable `ImInt` singleton fields and static/cached label arrays in `ValueParamSection`, `Lfo1Section`, `Lfo2Section`, and `SeqSection`, eliminating per-frame heap allocations when viewing parameter combos, clock unit selectors, and LFO modulation modes in the Properties panel.
- **Playlist Asset Confinement Test Alignment**: Updated `PlaylistManagerTest` to construct temporary test playlists within `FileSystemManager.getPlaylistsRoot()`, conforming with the path isolation security rules enforced by `isManagedAssetPath`.

### FX Playlists, Live FX Queues & Unified FX Browser (`FXBrowserPanel.kt`, `FXPlaylistEditorPanel.kt`, `FXQueueActionsPanel.kt`, `FXBgQueueActionsPanel.kt`, `FXQueueManager.kt`, `FXBgQueueManager.kt`, `FXItemApplier.kt`, `FXPresetModels.kt`, `LibraryPanel.kt`)
- **Removed Per-Preset FX (Breaking)**: `DeckPresetDto` no longer carries `fxSlot1..4`/`fxChainEnabled`/`fxChainDryWet`. Visual presets (`.lsd`) never touch a deck's FX state on load or save — FX is now exclusively a per-deck concern driven by manual editing, the FX Browser, FX Playlists, and Live FX Queues. Old `.lsd`/session files with embedded FX keys load fine; the keys are silently ignored.
- **Unified FX Browser**: Merged `FXPresetListPanel` and `FXChainListPanel` into a single `FXBrowserPanel` presenting ISF stock filters, saved single presets (.lsdfx), and multi-slot FX chains (.lsdfxchain) with tier badges and filter menu (All / Stock / Singles / Chains). Stock filters only support loading directly to decks, while saved presets and chains can be added to playlists and live queues.
- **FX Playlists (`.lsdfxplay`)**: Introduced curated FX playlist sequences supported by `FXPlaylistDto`, `PresetRepository`, `FileSystemManager`, and `FXPlaylistEditorPanel`. Supports drag-and-drop insertion, reordering, double-click application, and context menus.
- **Deterministic FX Application (`FXItemApplier`)**: Resolves both `.lsdfx` single presets and `.lsdfxchain` multi-slot chains deterministically via `Deck.applyFxChain`, guaranteeing reproducible 4-slot FX state rather than arbitrary vacant-slot allocation.
- **Live FX Queues (A/B and BG)**: Added `FXQueueManager` and `FXBgQueueManager` with volatile RAM queues, repeat, shuffle, history back-stepping, and UI controls in `FXQueueActionsPanel` and `FXBgQueueActionsPanel`. Column 3 (BG) and Column 4 (A/B) in the Library dock swap to FX queues when in FX mode.
- **Export Queue to Playlist**: Enabled instant exporting of live FX queues (A/B and BG) directly to new `.lsdfxplay` playlists.
- **Fixed FX-Mode Keyboard Shortcuts**: `1`–`4` (load to deck) and `Q`/`Shift+Q` (add to queue) previously routed through the visual-preset managers even while browsing `[ FX ]` mode, silently misapplying FX files as `.lsd` presets or queuing them on the wrong manager. `LibraryPanel`'s shortcut handler now dispatches through `BrowserActionToolbar.handleDeckLoad` and `FXQueueManager`/`FXBgQueueManager` when the Library is in FX view mode, matching the toolbar buttons' existing extension-aware behavior.

### Performance Mode 4×4 Macro Matrix — Rack Retired (`PerformanceMatrixPanel.kt`, `MacroEngine.kt`, `MacroKnobWidget.kt`, `UIManager.kt`, `MenuBar.kt`, `AppPreferences.kt`, `UITheme.kt`, `SessionSerializer.kt`)
- **Retired the Modular Video Rack**: The experimental 19" rack chassis UI (patch cables, rear panel, rack unit faceplates) has been removed entirely. All rack module files (`RackPanel`, `RackManager`, `RackPipeline`, `RackPatchBay`, `RackUnit`, `RackUnitType`, `RackChassisRenderer`, etc.) are deleted.
- **Introduced Performance Mode (`PerformanceMatrixPanel`)**: `F4` now switches between Classic Deck View and a new **4×4 Macro Knob Matrix** spanning Columns 1 & 2, with the Mixer and Library dock remaining visible. 16 knobs are arranged in 4 rows × 4 columns, color-coded by deck (blue / orange / amber / mint / violet / crimson). Four tabs — **LIVE QUAD**, **DUAL DECKS**, **PREP & BG**, **MASTER & FX** — offer different row-to-bank mappings for different performance contexts.
- **Performance Panel is read-only**: Dragging a knob adjusts its `MacroControl.value` live; right-click is a no-op. Editing (Learn Mode, binding inspector, Min/Max/Curve) stays in Classic mode's Column 3 `[ MACROS ]` tab. Both surfaces read and write the same underlying `MacroEngine` banks.
- **New `MASTER` canonical bank**: `MacroEngine` now registers six always-resident banks (`DECK_A`, `DECK_B`, `DECK_BG`, `DECK_PV`, `TRANS`, `MASTER`). `canonicalIdForDeckLabel("Master")` routes correctly to `MASTER` instead of falling through to `TRANS`. All six banks start blank — no default bindings.
- **`MacroKnobWidget` accent color**: Added `accentColor: FloatArray?` parameter so the Performance Matrix can tint each row's arc fill, indicator, and hover ring with its deck color. Passing `null` preserves the existing amber style in the Classic `[ MACROS ]` view.
- **Active tab persisted**: `AppPreferences.performanceMatrixTab: Int` stores which of the 4 tabs was last active and restores it on next launch.
- **Knob sizing is height-bounded**: `diameter = min(availW/4 − pad, availH/4 − labelH − pad)` ensures all 16 knobs and their labels remain visible at any window aspect ratio.
- **Toolbar & menu labels updated**: The `[ RACK ]` pill is now `[ PERF ]`; the View menu entry is "Performance Mode"; the F4 tooltip no longer mentions "19\" Modular Video Rack".
- **`SessionSerializer` is now the sole bank registrar**: `RackManager.populateFromSession` was the only other site that called `MacroEngine.registerBank`; it's now deleted. `SessionSerializer.loadSession` and `startEmpty` already handled all six canonical banks independently, so no behavior change occurs.
- **`MacroEngine.unitParameterResolver` removed**: The rack-scoped parameter resolver hook is gone. `resolveControls` always uses `ParameterResolver.findParameterByPath` directly.

### Minimum System Requirements & Startup Diagnostics (`Main.kt`, `README.md`, `docs/getting_started.md`, `ARCHITECTURE.md`)
- **Documented Minimum & Recommended System Requirements**: Formalized comprehensive hardware and software requirements across documentation (`README.md`, `docs/getting_started.md`, `ARCHITECTURE.md`). Explicitly documented that OpenGL 3.3 Core Profile hardware support is mandatory. Added prominent alerts clarifying that legacy architectures like Intel Core 2 Duo / Core 2 Quad and legacy Intel GMA graphics (GMA 3000/X3100/X4500) lack OpenGL 3.3 Core Profile capabilities and cannot run Liquid LSD.
- **Enhanced GLFW Error Diagnostics on Window Creation**: Registered a global `GLFWErrorCallback` before initialization in `Main.kt`. If window creation fails (e.g. on unsupported GPUs or headless environments lacking OpenGL 3.3 Core context creation), the application now queries and displays the exact GLFW error reason along with clear troubleshooting guidance regarding graphics drivers and hardware requirements rather than a generic `Failed to create GLFW window` exception.

### Macro Binding Inspector Navigation & Bound-Parameter Visual Feedback (`MacroBindingInspector.kt`, `ParametersRenderer.kt`, `CustomRangeSlider.kt`, `BeatDivisionSlider.kt`)
- **Binding target name is now a navigation link**: In the Binding Inspector, clicking the target parameter name (e.g. `Deck A/Mandala/L1`) switches Column 1 directly to that deck and sub-tab. Hover reveals a `→ Go to Deck A → SRC` tooltip.
- **Bound Parameter & Modulator Visual Feedback**: When a parameter or modulator property is bound to a Macro Control, it now displays rich visual affordances across Columns 1 and 2:
  - In the Parameters matrix (Column 1), the row is highlighted with an Electric Cyan left border and tint, with an inline badge (e.g. `[K1]` or `[SW2]`) and cyan text.
  - In the Properties and Slider sections (Column 2), an Electric Cyan bounding box and background highlight frames the entire slider row, the track and dynamic indicator dot glow in cyan, and numeric text boxes are set to read-only with a cyan outline.
  - Hovering over bound rows, labels, sliders, or text inputs displays a contextual tooltip identifying the controlling macro (e.g. `"Locked: Driven by Knob 1 (WARP) [K1]"`).
  - Clicking any bound parameter label, badge, or value cell provides bidirectional jump-to-inspect navigation straight into the Column 3 Macro Inspector.

### Full Screen Video & Monitor Alpha Blend Parity (`Main.kt`, `default_filters/feedback.fs`)
- **Fixed Full Screen vs Monitor Alpha Blend Mismatch**: Changed full screen viewport and secondary window rendering in `Main.kt` from `glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA)` to `glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)` to match ImGui's monitor rendering pipeline. Previously, `GL_ONE` caused non-premultiplied decaying alpha pixels (such as feedback trails) to render at 100% RGB intensity on full screen video without alpha attenuation, appearing drastically heavier and thicker than in confidence monitors.
- **Isotropic Aspect-Ratio Corrected Feedback Zoom & Rotation (`feedback.fs`)**: Added aspect-ratio scaling to `default_filters/feedback.fs` (`float aspect = RENDERSIZE.x / RENDERSIZE.y; uv.x *= aspect; ... uv.x /= aspect;`) so zoom and rotation transformations remain circular and isotropic in non-square viewports (e.g. 16:9).

### Column 3 Header Mode Toggle & Macro Controls Layout (`Column3HeaderToggle.kt`, `UIManager.kt`, `MacroPanel.kt`, `MixerLayout.kt`, `MacroBindingInspector.kt`)
- **6-Column Responsive Macro Panel Grid (`MacroPanel.kt`)**: Re-engineered `MacroPanel` to use a unified 6-column x 2-row layout (`cellW = availW / 6`). The 8 macro knobs occupy columns 1–4 across 2 rows, while the 4 macro switches occupy columns 5–6 as a 2x2 side-by-side block.
- **Macro Binding Inspector Row Layout Optimization (`MacroBindingInspector.kt`)**: Consolidated the response curve dropdown ("Curve") onto the same row as travel range bounds ("Min", "Max") and direction inversion ("Invert"), streamlining the macro binding inspector controls.
- **Column 3 Mode Toggle Always Visible**: Extracted `Column3HeaderToggle` to draw the `[ MIXER | MACROS ]` header toggle directly at the top of the Column 3 window in `UIManager.kt`, ensuring the mode switch pill is always visible in both `MIXER` and `MACROS` modes as documented in `docs/user_guide/macros_and_rack.md`.
- **Layout Height Calculation Update**: Updated `MixerLayoutCalculator`'s vertical chrome estimation to incorporate the header toggle height so Column 3 layout auto-sizing stays exact in both modes.

### Automated Screen Capture, Startup CLI Flags & Isolated UI Lab (`CliArgs.kt`, `ScreenshotCapture.kt`, `UiLabPanel.kt`, `Main.kt`, `UIManager.kt`, `build.gradle.kts`)
- **Startup CLI Arguments Parser (`CliArgs.kt`)**: Added command-line option parser supporting `--screenshot-ui=<file.png>`, `--screenshot-after-frames=<N>` (default: 5), `--window=<W>x<H>|maximized`, `--no-audio`, `--ui-lab`, `--help`, and `--version`.
- **Automated Frame Capture & Graceful Exit (`ScreenshotCapture.kt`)**: Implemented framebuffer PNG export with STB Image write and scanline vertical flipping. The render loop monitors the frame settle count and automatically captures the window framebuffer and exits cleanly when `--screenshot-ui` is provided.
- **Isolated UI Lab Component Sandbox (`UiLabPanel.kt`)**: Introduced an isolated sandbox environment displaying theme color swatches, Lucide icons catalog, wave shape selectors, custom range sliders, beat division selectors, and status meters.
- **Gradle Automation Tasks (`build.gradle.kts`)**: Added `./gradlew captureResponsiveApp` (1080p workspace capture) and `./gradlew captureUiLab` (720p UI Lab sandbox capture) tasks.
- **Documentation Updates**: Updated developer docs (`docs/developer/cli_and_screenshot_automation.md`), user guides (`docs/user_guide/cli_usage.md`), system architecture (`ARCHITECTURE.md`), decisions (`DECISIONS.md`), and proposal status record (`docs/developer/screen_capture_and_ui_iteration_proposal.md`).

### Modular Video Rack Phase 9: Unit Consolidation & Rack Layout Finalization (`RackUnit.kt`, `RackManager.kt`, `RackFaceplateGrid.kt`, `RackMicroMonitor.kt`, `RackPanel.kt`, `FBO.kt`, `PerformanceStats.kt`, `MenuBar.kt`)
- **One Rack Unit Per Deck, Not Per Pipeline Stage**: Replaced `DeckGeneratorUnit` + up to four `ISFProcessorUnit`s per deck with a single merged `DeckRackUnit` exposing a flattened parameter namespace (generator params unprefixed, FX params as `"FX1/…"`..`"FX4/…"`) — a deck with 4 active FX slots now shows as 1 rack unit instead of 5. Deleted `FeedbackProcessorUnit` entirely (its knobs were already bound to legacy fields no shader reads).
- **Deck BG Now Has a Rack Column**: The rack now shows three deck columns — Deck A, Deck B, and Deck BG — plus the Master unit. Deck PV remains excluded (preview/audition deck, not part of the live composite).
- **New Queue & Staging Master Unit**: A always-present 3U rack unit with condensed Play Queue / BG Queue / Transition Staging transport controls (prev / play-pause / next + "now → next"), wired directly to the existing queue engines you already use in Classic mode — no new queue behavior, just a rack-native view onto it.
- **Confidence Monitors Now Render at a Shared Preview Resolution**: Each unit's monitor downscales its output to 240×135 before display instead of sampling the full-resolution source texture directly, reducing per-monitor GPU cost.
- **New GPU Telemetry in the Menu Bar**: Added an `FBO: N (XMB)` readout next to FPS/CPU/BPM showing live framebuffer count and estimated GPU memory in use.
- **Fixed a Double-Update Bug in Rack Mode**: Deck FX filters and the Background Queue's dip-to-black fade timer were being ticked twice per frame whenever Rack mode was the visible workspace (once by the main render loop, once again by the rack unit's own `update()`). Both now tick exactly once, regardless of workspace mode.

### Linux ARM64 (`aarch64`) Distribution Restoration — Now Shipping on 5 Platforms (`build.gradle.kts`, `.github/workflows/*`, `utils/NativeLibraryLoader.kt`, `Main.kt`)
- **Restored Linux ARM64 Build Target**: Re-enabled native Linux ARM64 (`aarch64`) support across the build system, JNI library extraction, and CI distribution matrix. Liquid LSD Desktop now ships on **5 platforms**: Linux x64, Linux ARM64, macOS x64, macOS ARM64, and Windows x64.
- **Embedded JNI Library Loader (`NativeLibraryLoader.prepareImGuiNatives()`)**: Automatically extracts embedded `libimgui-java64.so` for Linux ARM64 to a temporary runtime folder and configures `System.setProperty("imgui.library.path", ...)` before ImGui context initialization.
- **Native Binary Sourced from a Dedicated Repo, Not Compiled In-Repo**: Upstream `imgui-java` doesn't publish Linux ARM64 natives, so `libimgui-java64.so` is built once per `imgui-java` version in [`imgui-java-natives-linux-arm64`](https://github.com/greenjon/imgui-java-natives-linux-arm64) and CI downloads the matching release asset by pinned `imguiVersion` (`docs/developer/build_arm64_linux.md`) — decoupling the native build from Liquid LSD's much more frequent release cadence.
- **Adoptium JRE 17 `linux-aarch64` Packaging**: Restored `zipLinuxArm` Gradle task with `run-linux-arm.sh` launcher script and Adoptium JRE 17 bundling.
- **5-Platform CI Verification Matrix**: Added `linux-arm64` matrix jobs to `.github/workflows/smoke-test.yml` and `.github/workflows/release.yml` — verified passing end-to-end in production release CI.

### TouchOSC & Open Sound Control (OSC) Integration (`OscCodec.kt`, `OscEngine.kt`, `OscMappingManager.kt`, `OscPreferences.kt`, `OscPreferencesPanel.kt`, `MacroOscBridge.kt`)
- **Pure Kotlin Zero-Dependency OSC 1.0 Codec (`OscCodec`)**: High-performance binary encoder and decoder for OSC messages and bundles supporting 32-bit floats (`f`), integers (`i`), strings (`s`), booleans (`T`/`F`), and multi-argument vectors, with 4-byte alignment padding and big-endian network byte order.
- **Low-Latency UDP Engine & Bidirectional Feedback (`OscEngine`)**: Dedicated background UDP receiver socket (default incoming port 8000), thread-safe lock-free queue to the render thread, live packet sniffer circular buffer, and outgoing UDP feedback socket (default outgoing port 9000) transmitting parameter updates and toggle states back to TouchOSC clients with remote client auto-learning.
- **TouchOSC Mapping Manager (`OscMappingManager`)**: Address-string-keyed mapping engine compatible out of the box with default TouchOSC layouts (`/1/fader1`–`5`, `/1/rotary1`–`4`, `/1/toggle1`–`4`, `/1/push1`–`4`, `/2/xy`) and custom semantic paths, XY pad multi-float unpacking to indexed parameter components, numerical min/max range clamping, invert, exponential slew smoothing ($0 \dots 250$ ms), soft takeover (pickup), and JSON profile persistence in `library/osc/`.
- **Macro OSC Bridge Integration**: Forwarded `/macro/knob/1..8` and `/macro/switch/1..4` OSC paths directly to `MacroOscBridge` with reciprocal state feedback sent out via `OscEngine`.
- **OSC Controls Preferences UI (`OscPreferencesPanel`)**: Added dedicated "OSC Controls" tab in Preferences featuring server enable/port settings, learned remote client status, real-time packet sniffer monitor log, mapping editor table, profile management, and interactive target parameter OSC Learn.

### Rack & Macro Correctness Pass: Pipeline Wiring, Instance-Id Collisions & Zero-Allocation Hardening (`RackUnit.kt`, `RackManager.kt`, `RackPipeline.kt`, `RackPatchBay.kt`, `RackPanel.kt`, `UIManager.kt`, `MacroEngine.kt`, `MacroBindingInspector.kt`, `MacroPanel.kt`)
- **Wired the Rack Pipeline Into the Live Render Loop**: `RackManager.process()` was implemented and unit-tested in Phases 5-8 but never called from any production code path — every rack unit's `lastOutputTexture` stayed `0` forever, so confidence micro-monitors always showed "NO SIGNAL" and rear-panel LEDs never lit. Threaded a `Renderer` reference through `UIManager.render()` -> `drawLayout()` -> `drawAssetManagementLayout()` -> `RackPanel.draw()`, which now calls `rackManager.process(renderer)` once per frame.
- **Built-in Rack Units Are Now Read-Only Monitors, Not Re-Renderers**: `DeckGeneratorUnit`, `ISFProcessorUnit`, `FeedbackProcessorUnit`, and `MixerTransitionUnit` previously re-invoked `Renderer.render()` / `Renderer.renderMixer()` / `ISFFilter.render()` inside `process()`, which would have double-rendered every deck/filter/mixer pass each frame once wired up, corrupting persistent-history ISF filters (e.g. feedback) and doubling GPU cost. They now read the textures Main.kt's normal render pass already computed this frame (`deck.cleanFBO.texture`, `deck.fxFBOs[slot].texture`, `mixer.masterFBO.texture`) instead. See `DECISIONS.md` for the full rationale, including why patch-cable overrides stay visual-only for these built-in units.
- **Fixed Micro-Monitor FBO Aliasing**: Because built-in units no longer write into `RackPipeline`'s shared `stageFboA`/`stageFboB` ping-pong buffers, chained ISF FX stages can no longer overwrite each other's texture before the confidence monitor samples it.
- **Fixed `unitInstanceId` Collisions on Cloned Units**: `DeckGeneratorUnit`, `ISFProcessorUnit`, `FeedbackProcessorUnit`, and `MixerTransitionUnit` used fixed, type-derived ids (`"deck_a_gen"`, `"master_transition"`, etc.) instead of per-instance UUIDs, so adding a second copy of a unit via "Add Unit" silently overwrote the original's registered `MacroBank` and could delete the wrong unit on removal. All four now default to `BaseRackUnit`'s random UUID.
- **Added Missing Rear Jacks**: `Mask/Sidechain In` and `CV Modulation In` were part of the Phase 8 spec but never implemented. Added to every unit type's rear panel; `getRearPorts()` is now cached once per unit instead of rebuilt every frame.
- **Zero-Allocation Fixes in `MacroEngine`**: `tick()` allocated a fresh `ArrayList` every frame to consume trigger-switch resets; `findBindingsTargeting()` (called every frame per rendered parameter row from three UI panels) allocated on every call even when nothing was bound. Both now avoid allocating in the common per-frame case, per `ARCHITECTURE.md`'s zero-allocation render-loop guarantee.
- **Wired Hardware MIDI Learn for Macro Knobs/Switches**: `MidiMappingManager` already dispatched `Macro/knob_N`/`Macro/switch_N` CC mappings, but no UI could ever construct a `MidiLearnTarget.MacroTarget` to create one. Added a "MIDI Learn" button to `MacroBindingInspector`.
- **Reduced Allocations in Rack Patch-Cable Hot Paths**: `RackPipeline.process()` and `RackPatchBay.findCableInputFor()` replaced per-frame lambda closures and `"$unitId:$portId"` string concatenation with indexed loops and a cached `PatchPort.fullId`.
- **Discovered & Documented (not fixed this pass)**: `FeedbackProcessorUnit`'s curated macro knobs are bound to legacy `Deck.fbGain`/`fbDecay`/etc. fields that no shader reads anymore (pre-dates the ISF feedback migration) — made it an honest passthrough rather than leaving knobs that move but do nothing. Full detail and remaining follow-ups (real patch-cable rerouting for built-in units, OSC transport, minor hardening items) tracked in `ROADMAP.md` Milestone 6 "Known issues to revisit" and `DECISIONS.md`.

### Rear Panel & Virtual Patch Cables (`RackPatchBay.kt`, `RackCableRenderer.kt`, `RackRearChassisRenderer.kt`, `RackPanel.kt`, `RackUnit.kt`, `RackPipeline.kt`, `RackManager.kt`, `MenuBar.kt`, `ShortcutManager.kt`, `RackPatchBayTest.kt`)
- **Rear Panel & Virtual Patch Cables (Milestone 6, Phase 8)**:
  - Added dual-faced 180° rack flip toggle (`Tab` key, top toolbar `[ FRONT | REAR ]` toggle, and `View > Flip Rack (Rear Panel)` menu) to expose rear chassis panels.
  - Implemented industrial rear panel design with heatsink ventilation slots, stenciled regulatory / warning labels, AC power inlet receptacle box, and 1/4" phone jacks with metallic hexagonal nuts.
  - Built bidirectional port signaling LEDs: dim cyan for available inputs, dim amber for available outputs, and vibrant illuminated matching color when cabled.
  - Designed `RackCableRenderer` simulating cubic Bézier catenary curve sag with distance-dependent physics, multi-pass rubber sheath rendering (drop shadow, thick outer casing, highlight specular core), and nickel-plated metal plugs with strain reliefs.
  - Created interactive drag-to-patch cabling workflow: left-click jack to extend elastic cable, drop onto target jack to patch; right-click any connected jack to unplug.
  - Built `RackPatchBay` routing engine enforcing directional validity (`OUTPUT` to `INPUT`), avoiding same-unit loops, and handling automatic input override replacement.
  - Integrated `RackPipeline` override resolution: evaluates chained stages top-to-bottom normalled by default, seamlessly routing the connected upstream unit's texture output when patched via virtual cable.
  - Added comprehensive test suite `RackPatchBayTest.kt`.

### Embedded Confidence Micro-Monitors (`RackMicroMonitor.kt`, `RackUnit.kt`, `RackPipeline.kt`, `RackFaceplateGrid.kt`, `RackMicroMonitorTest.kt`)
- **Embedded Confidence Micro-Monitors (Milestone 6, Phase 7)**:
  - Added dedicated hardware-styled confidence micro-monitors (`RackMicroMonitor.kt`) embedded directly into unit faceplates.
  - Render clean, unadulterated 1:1 texture output true to the generated video without artificial CRT scanlines, barrel distortion, or color tinting.
  - Implemented recessed industrial metallic bezel framing with rounded corners and subtle bevel highlights.
  - Enhanced `RackUnit` and `RackPipeline` to track and expose `lastOutputTexture` per stage with zero additional GL draw passes or FBO overhead.
  - Built state-reactive status overlays: active video blitting, deep solid black for powered-off units (`STANDBY`), dimming with amber badge for bypassed units (`BYPASS`), and awaiting signal badges.
  - Integrated micro-monitors across `DeckGeneratorUnit` (Columns 1 & 2), `FeedbackProcessorUnit` (Columns 1 & 2 optical loop monitor), `ISFProcessorUnit` (Columns 1 & 2 FX monitor), `MixerTransitionUnit` (Master Out confidence monitor), and `GenericRackUnit`.
  - Added comprehensive test suite `RackMicroMonitorTest.kt`.

### Per-Unit Macro Curation (`RackUnit.kt`, `RackManager.kt`, `MacroEngine.kt`, `MacroLearnState.kt`, `RackUnitMacroCuration.kt`, `RackFaceplateGrid.kt`, `RackUnitHeaderRail.kt`, `RackChassisRenderer.kt`, `RackPanel.kt`)
- **Per-Unit Macro Curation (Milestone 6, Phase 6)**:
  - Extended `RackUnit` to own a dedicated, local `MacroBank` (0-8 knobs, 0-4 switches) scoped by `unitInstanceId`.
  - Upgraded `MacroEngine` evaluation with `unitParameterResolver` to locally resolve rack unit parameters (`unitInstanceId`/`parameterId`) without name collisions across duplicate unit instances in the rack bay.
  - Implemented unit front panel curated Macro controls row in `RackFaceplateGrid.kt`, exposing active curated knobs and switches directly on the 19" faceplate for instant live access.
  - Added dedicated `[ MACRO ]` toggle button to `RackUnitHeaderRail.kt` and created `RackUnitMacroCuration.kt` curation drawer with tabbed views for Knobs (1-8) and Switches (1-4), dynamic target parameter selection combo, Min/Max range bounds, curve selectors, and inversion toggles.
  - Integrated `MacroLearnState` auto-scoping for per-unit controls and expanded unit chassis height dynamically in `RackChassisRenderer.kt` when the curation drawer is open.
  - Added comprehensive test suite `RackUnitMacroTest.kt`.

### Modular Video Rack Chassis & Slot Layout System (`RackUnit.kt`, `RackPipeline.kt`, `RackManager.kt`, `RackChassisRenderer.kt`, `RackUnitHeaderRail.kt`, `RackFaceplateGrid.kt`, `RackPanel.kt`, `UIManager.kt`, `UITheme.kt`, `MenuBar.kt`, `ShortcutManager.kt`)
- **19" Rack Bay Chassis & Slot Layout (Milestone 6, Phase 5)**:
  - Introduced the standardized **19" Modular Video Rack Bay** container with industrial dark brushed metal aesthetics, metallic rack ears, and screw heads aligned at 1U modular height increments.
  - Implemented quantized modular height standards ($1\text{U} = 72\text{px}$, $2\text{U} = 144\text{px}$, $3\text{U} = 216\text{px}$) along with an ultra-compact $0.5\text{U}$ ($32\text{px}$) collapsed spine mode.
  - Added standardized **Unit Header Rails** (`RackUnitHeaderRail.kt`) with illuminated Power switches, latching Bypass (`BYP`) buttons, Solo (`SOLO`) triggers, unit type badges (`GEN`, `FX`, `MIX`, `UTIL`), inline editable labels, drag/reorder controls, and collapse buttons.
  - Implemented **Grid-Based Faceplate Layout** (`RackFaceplateGrid.kt`) snapping controls across responsive 8-column slots for Generator synth units, Processor FX units, Feedback loops, and Transition mixer units.
  - Built **Normalled Top-Down Signal Flow Pipeline** (`RackPipeline.kt` & `RackManager.kt`) chaining stages sequentially with zero-overhead bypass passthrough (bypassing GL draw calls completely when bypassed), solo overrides, and headless test support.
  - Added non-destructive **Workspace View Mode** (`WorkspaceMode.CLASSIC` vs `WorkspaceMode.RACK`) accessible via top-bar pill button `[ CLASSIC | RACK ]`, `View > Modular Video Rack` menu, and global `F4` keyboard shortcut, with automatic session bridging from active decks and mixer stages.
  - Added unit test suites: `RackUnitTest.kt`, `RackPipelineTest.kt`, and `RackManagerTest.kt`.

### Macro Controls Interactive Learn Mode, Inspector, Serialization & Hardware Integration (`MacroLearnState.kt`, `MacroBindingInspector.kt`, `MacroBankSerializer.kt`, `MacroOscBridge.kt`, `MidiMappingManager.kt`, `SessionSerializer.kt`, `PresetManager.kt`, `PresetRepository.kt`, `ParametersRenderer.kt`, `ValueParamSection.kt`, `PropertiesPanel.kt`, `MacroPanel.kt`)
- **Interactive Learn Mode & Inspector (Phase 3)**:
  - Added `MacroLearnState.kt` coordinating click-to-bind linking between armed macro controls and target parameters or modulator properties.
  - Implemented field-ownership locking with visual badges and one-click navigation from bound parameters in Columns 1 & 2 directly to the Column 3 Binding Inspector.
  - Added `MacroBindingInspector.kt` collapsible accordion drawer in Column 3 with control renaming, switch behavior selection (`TOGGLE`, `MOMENTARY`, `TRIGGER`), 1-to-many binding management, Min/Max bounds, response curve selection (`LINEAR`, `EXPONENTIAL`, `LOGARITHMIC`, `S_CURVE`, `STEP`), direction inversion, and field-release toggles.
- **Preset Serialization & Hardware MIDI/OSC Integration (Phase 4)**:
  - Added `MacroBankSerializer.kt` supporting standalone `.knobpreset.json` export/import with missing-parameter skipping, and deck-scoped prefix filtering/restoration.
  - Persisted active global macro bank in `SessionStateDto` for full session recovery and added optional deck-scoped `macroBank` to `DeckPresetDto`.
  - Added hardware MIDI CC and note mapping for `Macro/knob_1`..`Macro/knob_8` and `Macro/switch_1`..`Macro/switch_4` in `MidiMappingManager.kt`.
  - Implemented `MacroOscBridge.kt` supporting bidirectional OSC address routing (`/macro/knob/<1..8>` and `/macro/switch/<1..4>`).
  - Added comprehensive test suites: `MacroLearnStateTest.kt`, `MacroBankSerializationTest.kt`, `MacroMidiIntegrationTest.kt`, and `MacroOscBridgeTest.kt`.

### Macro Controls UI & Dual-Mode Column 3 (`MacroKnobWidget.kt`, `MacroPanel.kt`, `UIManager.kt`, `UITheme.kt`, `AppPreferencesStore.kt`, `MacroKnobWidgetTest.kt`)
- **Macro Controls Panel & Rotary Knobs (Phase 2)**:
  - Added custom ImGui rotary knob widget (`MacroKnobWidget.kt`) with sweep math, DAW-style vertical drag scaling, theme hover/active highlight borders, and unit test coverage.
  - Implemented `MacroPanel.kt` featuring a 2x4 knob bank grid, 4 momentary/toggle switches, and an integrated deck preview monitor.
  - Introduced `Column3Mode` (`MIXER` / `MACROS`) header toggle in Column 3 with preferences persistence in `AppPreferencesStore`.

### AppPreferencesStore Extraction (`AppPreferencesStore.kt`, `UITheme.kt`, Panels)
- **Extracted Preferences Persistence**: Extracted preferences loading and saving logic out of `UITheme` into dedicated `AppPreferencesStore` object, decoupling theme styling from disk property persistence and streamlining preferences testability.
- **Updated Panels & Tests**: Refactored all UI panels and unit tests to invoke `AppPreferencesStore.loadPreferences()` and `AppPreferencesStore.savePreferences()` directly.

### Session Serialization Visibility & Test Delegates (`SessionSerializer.kt`, `PresetManager.kt`, `PresetModels.kt`, `SessionStateTest.kt`, `PresetDirtyLoadingTest.kt`)
- **Restored Queue & Session Path Helper Visibility**: Exposed `startEmpty`, `serializeSessionPath`, `resolveSessionPath`, and `resolveRestoredQueue` with `internal` access on `SessionSerializer` and added delegating methods on `PresetManager`.
- **Deck DTO Apply Safety**: Added null-safe fallback when resolving default visual sources during empty deck resets to prevent `NoSuchElementException` when operating on mock deck instances in unit tests.

### ImGui SetCursorPos Un-submitted Bounds & Preferences Child Window Fix (`CustomRangeSlider.kt`, `BeatDivisionSlider.kt`, `OscilloscopeDrawer.kt`, `ParametersPanel.kt`, `PreferencesPanel.kt`)
- **Fix ImGui Assertion Crash on Preferences Modal**: Fixed `Dear ImGui Assertion Failed: (0) && "Code uses SetCursorPos()/SetCursorScreenPos() to extend window/parent boundaries."` caused by `ImGui.setCursorScreenPos(...)` positioning layout cursors without a trailing `ImGui.dummy(0f, 0f)` item submission to reset `DC.IsSetPos` before closing child windows.
- **Adjusted Preset Name Scale Child Height**: Increased `##preset_slider_child` height from `46f` to `52f` with `ImGuiWindowFlags.NoScrollbar` to accommodate theme window padding and custom slider heights cleanly.

### Zero-Allocation MIDI Slew & DSP Refactoring (`MidiMappingManager.kt`, `BeatTrackerEngine.kt`, `CvModulator.kt`, `Lfo1Section.kt`, `Lfo2Section.kt`)
- **Unboxed MIDI Slew State**: Moved target and smoothed parameter values directly onto `ResolvedMidiBinding` unboxed fields, eliminating string-keyed map lookups and GC churn on the hot MIDI update path.
- **Beat Tracker & LFO Constants**: Centralized one-pole EMA smoothing factors (`EMA_RETAIN` / `EMA_UPDATE`) in `BeatTrackerEngine` and frame-subdivision upper bounds (`MAX_FRAME_SUBDIVISION`) in `CvModulator`.

### Zero-Allocation ISF Multipass Optimization (`ISFFilter.kt`, `ISFVisualSource.kt`)
- **Pre-Parsed ISF Pass Dimensions & Array Indexing**: Pre-parse pass dimension expressions (`$WIDTH/2.0`, `$HEIGHT`, bare literals) into compiled `DimExpr` structures at load time. Replaced runtime string substitutions, `split()` calls, map lookups, and `Pair` allocations with fast array indexing and zero-allocation in-place ping-pong slot reference swaps during rendering.

### Transition Library UI & Macro Controls Architecture RFC (`LibraryPanel.kt`, `StockTransitionListPanel.kt`, `TransitionPresetListPanel.kt`, `TransitionPlaylistEditorPanel.kt`, `TransitionQueuePanel.kt`, `MixerPanel.kt`, `macro_controls_and_parameter_linking_proposal.md`)
- **Library Panel `[ Trans ]` Mode**:
  - Added `[ Trans ]` toggle to `LibraryPanel.kt`, enabling VJs to browse Stock ISF Transitions, Transition Presets (`.lsdtrans`), Transition Playlists (`.lsdtransplay`), and the Live Transition Queue.
  - Added drag-and-drop targets on the Mixer Panel transition selector button and crossfader track, allowing direct drag-to-apply of `.lsdtrans` presets and transition shaders.
  - Implemented keyboard navigation, selection management, and export popup handler for Transition Playlists.
- **Macro Controls & Parameter Linking Architecture RFC (`docs/developer/macro_controls_and_parameter_linking_proposal.md`)**:
  - Published comprehensive technical design for 8 Performance Macro Knobs + 4 Macro Switches per session with 1-to-many parameter mapping, curve shapes (Linear, Exp, Log, S-Curve), min/max travel bounds, and modulation matrix integration.

### Phase 2: Transition Presets & Transition Queue Engine (`TransitionPresetDto`, `TransitionPlaylistDto`, `TransitionQueueManager.kt`, `FileSystemManager.kt`, `PresetManager.kt`, `Mixer.kt`, `PlayQueueManager.kt`)
- **Transition Presets (`.lsdtrans`) & Playlists (`.lsdtransplay`)**:
  - Introduced `.lsdtrans` data format for saving and recalling transition parameter states (e.g., customized wipe angle, softness, glitch intensity, and dry/wet blend) stored under `library/transitions/`.
  - Introduced `.lsdtransplay` data format for saving ordered transition setlists stored under `library/transition_playlists/`.
- **High-Performance Transition Queue Engine (`TransitionQueueManager.kt`)**:
  - Volatile queue engine supporting unified stock transition shader IDs and `.lsdtrans` custom preset files.
  - Implemented repeat modes, battle-tested shuffle cycle tracking (`playedIndices`/`playbackHistory`), queue mutation index re-basing (`insertAt`, `removeFromQueue`, `moveItem`), and history back-stepping (`advancePrevious`).
- **Filesystem Scanner Caching & Unified Asset Types (`FileSystemManager.kt`)**:
  - Added scanning support for `.lsdtrans` and `.lsdtransplay` files in `FileSystemManager` with signature-cached recursive directory indexing.
  - Added root directory getters (`getTransitionsRoot()`, `getTransitionPlaylistsRoot()`) and extended `AssetType` with `TRANSITION_PRESET` and `TRANSITION_PLAYLIST`.
- **Auto-Advance Crossfade Integration (`PlayQueueManager.kt`, `Mixer.kt`)**:
  - Added `mixer.applyTransitionPreset(dto)` helper to apply transition presets seamlessly to `mixer.transitionFilter`.
  - Integrated `TransitionQueueManager.advanceOnAutoFade(mixer)` auto-advance hooks into `PlayQueueManager.triggerNext()`, `triggerPrevious()`, and `playIndex()`, staging new transition filters prior to crossfader movement.
- **Session State Persistence (`SessionStateDto` version 6)**:
  - Extended `SessionStateDto` to serialize and restore transition queue items (`transQueue`), active index (`transActiveIndex`), auto-advance (`isTransAutoAdvanceEnabled`), repeat (`isTransRepeatEnabled`), and shuffle (`isTransShuffleEnabled`).

### Phase 1: Master Output FX Pipeline & Mixer Sub-Tabs (`Mixer.kt`, `Renderer.kt`, `PresetModels.kt`, `PresetManager.kt`, `ParametersState.kt`, `ParametersTabs.kt`, `ParametersPanel.kt`)
- **4-Slot Serial Master FX Chain**: Added a 4-slot ISF effect chain to the Master Output stage in `Mixer.kt`, allowing VJs to chain serial post-composite effects (e.g. master bloom, CRT glitch, color adjustment, hue shift, or distortion) across the blended output of Deck A, Deck B, and Deck BG.
- **3-Pass Composite Rendering Pipeline**: Refactored `Renderer.renderMixer()` into a 3-pass GPU architecture: Pass 1 (ISF Transition -> `blendFBO`), Pass 2 (Composite -> `masterCompositeFBO`), and Pass 3 (Serial Master FX chain -> `masterFxFBOs` -> target `masterFBO`). Downstream capture engines (recording, NDI/texture streaming, and display output) continue to consume `masterFBO` seamlessly.
- **Mixer Panel Sub-Tabs (`[ CTRL ]`, `[ TRANS ]`, `[ FX ]`)**: Replaced the monolithic Mixer parameter panel with three structured sub-tabs:
  - **`CTRL` Tab**: Master Alpha, Crossfade, Fade Speed, Bloom, Channel Isolation Levels, Queue & Clock triggers, and Morph triggers.
  - **`TRANS` Tab**: Transition shader selector popup (`MIXER_TRANSITION`), bypass toggle, dry/wet fader, and dynamic transition parameter rows with full CV modulation grid support.
  - **`FX` Tab**: Master FX Chain options (Save/Copy/Paste/Clear), 4 slot expand/collapse chevrons, shader selectors, bypass checkboxes, slot presets (`.lsdfx`), drag-and-drop targets, and dry/wet / parameter rows on the CV grid.
- **Clean `MixerDto` & `SessionStateDto` Version 6**: Refactored session state to cleanly nest all mixer settings, levels, transition filters, and master FX slots into a dedicated `MixerDto`. Bumped `SessionStateDto` version to 6 with automatic graceful fallback on legacy session deserialization.

### 2x2 Grouped Container Layout for Library Panel (`LibraryPanel.kt`, `docs/developer/ui.md`)
- **2x2 Grouped Box Architecture**: The 4 Library columns are now logically organized into two rounded container boxes (`LibraryGroup1` and `LibraryGroup2`) featuring 6 px rounded corners (`ChildRounding`), a subtle dark child background, and border frames (`Border`).
  - **Group 1 (Assets & Setlists)**: Encloses Column 1 (Presets / FX Presets) and Column 2 (Playlist Editor / FX Chains).
  - **Group 2 (Live Play Queues)**: Encloses Column 3 (Background Queue) and Column 4 (Play Queue A/B).
- **Seamless Alignment**: An 8 px horizontal gap (`groupGap`) separates the two rounded group containers, and the top edge of both boxes touches the bottom of the top toolbar menu bar.

### Per-Slot FX Presets & 4-Slot FX Chains (`FXPresetModels.kt`, `ParametersTabs.kt`, `FXPresetListPanel.kt`, `FXChainListPanel.kt`, `LibraryPanel.kt`, `SavePresetModal.kt`, `PresetManager.kt`, `FileSystemManager.kt`)
- **Per-Slot FX Presets (`.lsdfx`)**: Individual slot FX configurations (filter ID, bypass, dry/wet, and parameters) can now be saved into `.lsdfx` files under `library/fx/` and loaded directly onto any deck slot.
- **4-Slot FX Chains (`.lsdfxchain`)**: Full 4-slot FX chains can be captured and saved into `.lsdfxchain` files under `library/fx_chains/` to instantly recall complete effect pipelines.
- **Parameters Panel Kebab Menus & Drag-and-Drop**:
  - **FX Chain Header Bar**: Added a compact header bar above the FX slot list with an options kebab menu (`Save Chain As...`, `Copy Chain`, `Paste Chain`, `Clear All Slots`).
  - **Per-Slot Kebabs**: Each slot features an options kebab menu (`Save Slot Preset As...`, `Copy Slot`, `Paste Slot`, `Reset Slot`).
  - **Drag-and-Drop Targets**: Drag `.lsdfx` or `.lsdfxchain` files directly from the Library onto any slot to update or swap effects with undo support.
- **Library Mode Toggle (`[ Presets ]` / `[ FX ]`)**: Added a segmented mode toggle in the Library menu bar to swap Columns 1 & 2 between Presets/Playlists and FX Presets/FX Chains while anchoring Columns 3 & 4 (BG Queue & Play Queue).
- **Hybrid Toolbar & Smart Overwrite Prompt**: Single FX preset load buttons (`[A]`, `[B]`, `[BG]`, `[PV]`) route into the first vacant slot on a deck, prompting with a slot overwrite selector when all 4 slots are full.

### Fix ImGui 1.92 Icon Font Atlas Glyph Corruption via Inter PUA Cmap Stripping & Dynamic Icon Ranges (`UITheme.kt`, `Icons.kt`, TTF Assets)
- **Inter PUA Cmap Stripping**: Stripped stray Private Use Area (`E000–F8FF`) OpenType stylistic-alternate cmap entries (e.g., `"G.1"`) from bundled Inter TTF font files (`Inter-Regular.ttf`, `Inter-Medium.ttf`, `Inter-Bold.ttf`). Left in place, those entries collided with Lucide merged icon glyphs at the same codepoints, causing icon corruption and glyph aliasing onto unrelated digits in Dear ImGui 1.92.
- **Dynamic Icon Range Generation (`UITheme.kt`)**: Replaced the static full-block `E000–E7FF` (2048 codepoints) range with a dynamic `ICON_RANGE` built via reflection over `Icons.kt` fields, baking only referenced icon codepoints to optimize font atlas memory.
- **Reliable Triangle Chevrons (`Icons.kt`)**: Switched `CHEVRON_UP` and `CHEVRON_DOWN` to standard Unicode triangles (`▲`/`▼`, `U+25B2`/`U+25BC`) baked directly into the base Inter font.

### Removal of Obsolete Legacy Preset Auto-Migration & Preset Loading Test Fix (`PresetModels.kt`, `PresetDirtyLoadingTest.kt`)
- **Removal of Legacy Preset Auto-Migration (`PresetModels.kt`)**: Removed obsolete auto-migration logic in `Deck.applyDto` that conditionally injected legacy feedback and 3D parameters into empty FX slots.
- **Preset Load Test Reliability (`PresetDirtyLoadingTest.kt`)**: Eliminated potential array index out-of-bounds exceptions when loading deck presets on mock decks during automated testing.

### Pure ISF v2.0 Standardization & Removal of Legacy Custom Video Sources (`library/sources/`)
- **ISF v2.0 Shader Migration**: Removed legacy non-ISF custom video source folders (`attractor_feedback`, `chladni`, `colors`, `gyroid`, `hyper_mesh`, `hyper_slice`, and `brick`) relying on proprietary `meta.json` manifests, advancing the system's architecture toward pure ISF v2.0 shader standardization and away from custom video source formats.
- **Native ISF Generator (`dynamic_spiral.fs`)**: Converted Dynamic Spiral from a custom Kotlin class (`DynamicSpiral.kt`) to a standalone ISF v2.0 shader file with an embedded JSON header and standard GLSL 3.30 uniform inputs.
- **GLSL Phase Integration**: Shifted time and shear phase integration to GLSL expressions (`TIME * Speed`), eliminating CPU-side phase accumulators and custom uniform overrides while preserving smooth particle motion and color sweeps.
- **Codebase Clean-up**: Removed `DynamicSpiral.kt`, `meta.json`, and `shader.frag`. Simplified source instantiation logic in `VisualSourceRegistry.kt` and `WebPresetSerializer.kt`.
- **Web Pipeline Parity**: Synchronized WebGL ES 3.0 shader (`web/shaders/dynamic_spiral.frag`) and updated sync manifest hashes (`web/sync_manifest.json`).

### Correct Lucide Icon Font Scoping & Modern ImGui Icon Alignment (`Icons.kt`, `BrowserActionToolbar.kt`, `PresetListPanel.kt`, `PlaylistEditorPanel.kt`, `QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`, `DeckControlPanel.kt`, `MixerPanel.kt`, `ModulatorHeaderRow.kt`, `ParametersTabs.kt`, `CustomRangeSlider.kt`, `BeatDivisionSlider.kt`, `Lfo2Section.kt`)
- **Accurate Lucide PUA Codepoint Mappings (`Icons.kt`)**: Audited and corrected codepoint drift against `lucide.ttf`:
  - `Icons.LOCK`: Switched to `\ue10b` (lock padlock, was loader-2).
  - `Icons.CHEVRON_DOWN`: Switched to `\ue06d` (chevron-down, was checkmark).
  - `Icons.CHEVRON_UP`: Switched to `\ue070` (chevron-up, was chevrons-down).
  - `Icons.DOWNLOAD`: Switched to `\ue0b2` (download, was disc).
  - `Icons.NOTE`: Switched to `\ue1f9` (pencil, was percent).
  - `Icons.ALIGN_CENTER_LINE`: Switched to `\ue43b` (fold-horizontal, was proportions).
  - `Icons.DICES`: Switched to `\ue2c5` (dices, was dice-5).
  - Added `POWER_OFF` (`\ue209`), `VOLUME` (`\ue1a9`), `VOLUME_X` (`\ue1ac`), `FILE_PLUS` (`\ue0c9`), and `FOLDER_PLUS` (`\ue0d9`).
- **Deck Control Button Labels Fixed (`DeckControlPanel.kt`)**: Fixed swapped `id` and `icon` arguments in `drawIconButton()` calls, restoring visibility for Save and Eject buttons on all decks.
- **Dynamic On/Mute Modulator Icon (`ModulatorHeaderRow.kt`, `Lfo2Section.kt`)**: Modulator on/mute buttons now dynamically render `Icons.POWER` when enabled and `Icons.POWER_OFF` when bypassed.
- **Playlist Editor Popup Scoping & Creation Modal (`PlaylistEditorPanel.kt`, `BrowserPopupHandler.kt`, `LibraryPanel.kt`)**: Added `pendingOpenNewPlaylistPopup` so clicking "+ New Playlist" from inside child panels properly triggers the root modal popup in Dear ImGui 1.92.
- **Explicit Font Scoping for UI Icon Buttons**: Ensured all icon-bearing button calls have font levels pushed appropriately so the merged Lucide PUA glyph atlas is active when calculating text metrics and drawing buttons.

### Fix Dear ImGui 1.92 Format String Memory Corruption in Performance Readouts (`MenuBar.kt`, `UITheme.kt`, `TooltipHelper.kt`, `DeckControlPanel.kt`, `MissingItemsPanel.kt`, `PresetListPanel.kt`)
- **Unformatted Telemetry Text Rendering**: Replaced `ImGui.text(...)` calls in `MenuBar.kt` performance readouts (`CPU %`, `BPM`, `DSP latency`, `FPS`, `Frame Time`, and live video recording `dropped frames`) with `ImGui.textUnformatted(...)`. Upstream `imgui-java` 1.92 passes strings directly to native `ImGui::Text(fmt, ...)`, causing `vsnprintf` format string specifier parsing and stack memory corruption whenever a string contains `%` characters.
- **Global Typography Helper Safety**: Switched all semantic text helpers (`h1`, `h2`, `h3`, `body`, `caption`, `code` and their colored variants) in `UITheme.kt` to call `ImGui.textUnformatted(...)`, globally eliminating format string vulnerabilities across all theme typography.
- **Tooltip System Safety**: Updated `itemTooltip(text: String)` and `showTooltip(text: String)` in `TooltipHelper.kt` to use `ImGui.textUnformatted(...)`, preventing garbled rendering when displaying tooltips with percentage symbols or formatted string indicators.
- **Dynamic Asset & File Path Protection**: Updated dynamic text rendering for preset names, missing item paths, and asset names across `DeckControlPanel.kt`, `MissingItemsPanel.kt`, and `PresetListPanel.kt` to use `ImGui.textUnformatted(...)`.
### Restore All 4 Distinct 3D Elevation Projection Modes (`3d_elevation.fs`, `ISFFilter.kt`, `PresetModels.kt`, `ValueParamSection.kt`, `ISFFilterTest.kt`)
- **Restored All 4 Distinct Projection Modes**: Fully restored and calibrated all 4 geometric elevation modes in `3d_elevation.fs`:
  - `Mode 0: Tri-Axial (3 Planes Intersecting)` — 3 orthogonal planes intersecting at origin.
  - `Mode 1: Hex-Planar (6 Planes Intersecting)` — 6 planes intersecting at 60° angles through origin.
  - `Mode 2: Cube Cage (6 Planes as Faces of a Cube)` — 6 planes arranged as the exterior faces of a cube with inward facing normals and distance offset.
  - `Mode 3: Tetrahedral (Kaleidoscope)` — 24-chamber space-folding tetrahedral kaleidoscopic projection.
- **Fixed Parameter Range Clamping in ISF Engine**: Added explicit `"MIN": 0, "MAX": 3` to `mode3D` in `3d_elevation.fs`. Enhanced `ISFFilter.kt` to derive parameter clamp boundaries from `VALUES` when explicit `MIN` and `MAX` are omitted, preventing enum/integer parameters from inadvertently defaulting to `[0.0, 1.0]`.
- **Fixed X-Axis Squishing & Aspect Ratio Distortion**: Resolved an issue where circular 2D sources (e.g. Mandalas) were distorted into ovals squished along the horizontal X-axis by $9/16$ ($1/aspect$). In `3d_elevation.fs`, texture coordinate lookups across all planar modes ($0 \dots 2$) and kaleidoscopic mode ($3$) are now properly aspect-ratio corrected by scaling normalized coordinates by $1 / \max(1.0, aspect)$ horizontally and $1 / \max(1.0, 1.0/aspect)$ vertically, restoring 100% isotropic geometry and exact 1:1 pixel-accurate passthrough at default orientation.
- **Dedicated UI Combo Selector & Readout**: Added a dedicated dropdown combo selector and live mode readout for `mode3D` in `ValueParamSection.kt`, allowing quick and descriptive selection of all 4 projections with informative tooltips.
- **Updated Preset Migration**: Aligned legacy preset auto-migration in `PresetModels.kt` to map legacy mode indices to the newly ordered 0..3 projection modes.

### Consolidate 3D Elevation Under FX Tab & Streamline View Tab (`ParametersTabs.kt`, `Renderer.kt`, `DECISIONS.md`)
- **Eliminated Duplicate 3D Elevation Controls**: Removed the redundant rendering of 3D Elevation sliders (`3D Mode`, `Zoom`, `Rotate X/Y/Z`, `Separation`, `Perspective`, `Depth Dim`, `Blend Mode`, `Roundness`) and the "+ Enable 3D Projection" button from the **View** tab. All `3d_elevation` filter parameters are now cleanly and exclusively managed under the **FX** tab in FX Slot 2.
- **Focused View Tab**: The View tab now focuses purely on canvas framing and camera orientation: universal 2D scaling (`Zoom`) and roll (`Rotate Z`) for 2D sources, and native camera rotation (`Rotate X`, `Rotate Y`, `Rotate Z`, `Zoom`) for 3D generators.
- **Renderer Consistency**: Removed the `has3DElevation` transform bypass in `Renderer.renderDeck()`, ensuring deck-level `Zoom` and `Rotate Z` always scale and orient the 2D source cleanly before it enters the FX filter chain.

### Fix ISF "2D to 3D" Elevation Filter (`3d_elevation.fs`, `Renderer.kt`, `ParametersTabs.kt`, `PresetModels.kt`, `ISFFilterTest.kt`)
- **Restored Exact 1:1 Scale-Normalized Projection**: Corrected screen NDC coordinates to span $[-1, 1]$ directly derived from `(isf_FragNormCoord - 0.5) * 2.0`. Replaced arbitrary `fovScale` with the exact analytic inverse of the original `tri_planar` projection matrix, guaranteeing that at $z = 0$, quad height matches 2D flat mode 1:1 at `Zoom = 1.0`. Perspective cleanly transitions from orthographic parallel rays to perspective without scaling the focal plane.
- **Added `blendMode` Parameter & Dual Compositing**: Added `blendMode` input (defaulting to Additive Luminous with `(1.0 + lum * 0.2)` boost). In Additive mode, planes accumulate luminous energy (`composite.rgb += src.rgb`) matching original `glBlendFunc(GL_ONE, GL_ONE)` behavior. In Alpha mode, fragments composite cleanly via premultiplied alpha back-to-front without squaring edge fades.
- **Double-Transform Prevention**: In `Renderer.renderDeck()`, when 3D elevation is active in either FX slot, the clean 2D source pass bypasses `viewZoom` and `viewRotateZ` to prevent compounding transforms.
- **View Tab Parameter Exposing**: In `ParametersTabs.kt`, the View tab displays and controls all 10 parameters of the active 3D elevation filter directly (`3D Mode`, `Zoom`, `Rotate X`, `Rotate Y`, `Rotate Z`, `Separation`, `3D Persp`, `Depth Dim`, `Blend Mode`, `Roundness`) alongside an instant toggle button. Preset migration in `PresetModels.kt` automatically ports `viewBlendMode`.

### Fix Main Video Output for ISF Transitions in Mixer Compositing Pipeline (`mixer.frag`, `Renderer.kt`, `web/shaders/mixer.frag`, `MixerTransitionTest.kt`)
- **Restored Main Video Output for ISF Transitions**: Fixed an issue where selecting ISF transitions resulted in a black main output while `Deck BG` continued rendering. In `mixer.frag`, implemented pure ISF transition composite mode (`uMode < 0`) that samples `uTex1` (the blended transition FBO) scaled by crossfade-interpolated channel level faders (`mix(uLevelA, uLevelB, uProgress)`), while preserving legacy dual-texture blend modes (`uMode >= 0`) for WebGL and fallback compatibility.
- **Defensive Uniform Initialization**: Added explicit GLSL default initializers (`uLevelA = 1.0`, `uLevelB = 1.0`, `uLevelBG = 1.0`, `uMasterLevel = 1.0`, `uProgress = 0.5`, `uMode = -1`) to guard against uninitialized zero-gain states.
- **Zero-Allocation Fallback Transition Caching**: Cached `fallbackTransition` inside `Renderer.kt` so falling back to linear crossfade when no transition is active does not allocate or dispose `ISFFilter` instances on the render thread.
- **WebGL Parity**: Synchronized `web/shaders/mixer.frag` via `syncWeb` with matching dual-mode composite support.

### Fix Dear ImGui MenuBar Boundary Assertion Crash (`PanelTitleBar.kt`, `ParametersPanel.kt`, `WindowLayoutSafetyTest.kt`)
- **Guarded Title Bar `drawExtra` Lambda**: In `ParametersPanel.kt`, only supply the source tab trailing lambda to `PanelTitleBar.draw` when `activeDeck` is non-null and not empty (`activeDeck != null && !activeDeck.isEmpty`). Passing `null` prevents spurious cursor movements via `ImGui.sameLine()` and `ImGui.setCursorPosY()` when viewing the Mixer tab or an empty deck launchpad.
- **Defensive MenuBar Boundary Dummy**: Added `ImGui.dummy(0f, 0f)` inside `PanelTitleBar.draw()` immediately after invoking `drawExtra()`. This resets ImGui's internal `window->DC.IsSetPos` flag and ensures window boundaries are always closed cleanly, preventing Dear ImGui 1.90+ assertions (`Code uses SetCursorPos()/SetCursorScreenPos() to extend window/parent boundaries`) from triggering inside `ImGui.endMenuBar()`.

### Fix Audio Device Disappearance & WirePlumber Link Negotiation Races (`JavaSoundClient.kt`, `JackClient.kt`, `AudioEngine.kt`, `MidiJackWatchdog.kt`, `AudioEnginePanel.kt`)
- **Suppressed Playback Device Probing Storms**: Screened out playback-only soundcards (HDMI, analog speakers, headphones, digital sinks) before querying JavaSound/ALSA lines in `JavaSoundClient.kt`. This eliminates microsecond `snd_pcm_open`/`close` probes on the internal speaker (`hw:0,0`), preventing WirePlumber link negotiation crashes (`proxy destroyed / link failed`) and avoiding GNOME Settings dropping the laptop speaker.
- **Hardware Device Caching**: Cached discovered input devices in memory; re-probing only occurs when explicitly clicking Refresh in preferences.
- **JACK Mode Isolation**: When running under JACK / PipeWire, `getAvailableInputDevices()` returns a virtual `"JACK System Capture"` representation and suppresses all JavaSound ALSA hardware scans.
- **Coordinated Audio Teardown**: In `JavaSoundClient.stop()`, audio capture is paused and flushed, the reader thread is joined with a timeout (`thread.join(1000)`), and the native handle is closed only once confirmed idle. In `JackClient.stop()`, all active links are disconnected via `jack.disconnect()` before client deactivation and closure.
- **Settling Cooldown & No-Op Switching**: Enforced a 150ms settling cooldown between `stop()` and `startClient()` during audio transitions to allow WirePlumber to finish graph cleanup, and short-circuited no-op device selections.
- **Watchdog Reconnect Throttling**: Limited consecutive automatic audio reconnection attempts in `MidiJackWatchdog.kt` to 3 before pausing to prevent rapid cyclic stream recreation.

### 100% ISF Pipeline Migration — Deprecating Hard-Wired FX & Mixer (`Renderer.kt`, `Deck.kt`, `Mixer.kt`, `ISFFilter.kt`, `ISFTransitionRegistry.kt`, `PresetModels.kt`, `default_filters/`, `default_transitions/`)
- **100% Modular Feedback Effect (`default_filters/feedback.fs`)**: Replaced monolithic hardcoded `feedback.frag` with native ISF multi-pass persistent history buffers. Calibrated with 100% mathematical fidelity to the legacy cubic decay curve ($s \to (1 - s)^3$) and all 9 parameters (`fbDecay`, `fbGain`, `fbZoom`, `fbRotate`, `fbHueShift`, `fbBlur`, `fbChroma`, `fbMode`, `fbKaleido`). Added buffer zeroing on reset to prevent ghosting between presets.
- **Modular 3D Elevation (`default_filters/3d_elevation.fs`, `Renderer.kt`, `ParametersTabs.kt`, `PresetModels.kt`)**: Replaced legacy `tri_planar.*` and `tetra_kaleido.*` geometry shaders with a raymarched ISF shader in FX Slot 2. Engineered exact 1:1 scale-normalized analytic inverse projection where vertical quad bounds match 2D flat mode at $z=0$ under `Zoom = 1.0`, and perspective smoothly transitions from orthographic parallel rays to perspective without scaling the focal plane. Added `blendMode` parameter (defaulting to Additive Luminous with `(1.0 + lum * 0.2)` boost) alongside premultiplied Alpha Over. Bypassed 2D zoom/rotation in `Renderer.renderDeck()` to eliminate double-transforms, exposed full 3D controls under the View tab, and ported `viewBlendMode` in preset migration. Supports Tri-Axial, Cube Cage, Hex-Planar, and 24-Chamber Tetrahedral Coxeter space folding with continuous roundness control.
- **Pure ISF Mixer Transitions**: Migrated mixer transitions to 100% ISF shaders taking `startImage`, `endImage`, and `progress`. Bundled high-performance shaders for `additive_blend.fs`, `screen_blend.fs`, `multiply_blend.fs`, and `max_blend.fs` alongside `linear_crossfade.fs`, wipes, and glitch transitions.
- **Preserved Deck BG Compositing**: Master compositing preserves Deck BG behind the active A/B transition output ($\text{Master Output} = \text{Composite}(\text{Deck BG}, \text{ISF\_Transition}(\text{Deck A}, \text{Deck B}, \text{progress}))$).
- **Reduced GPU Memory Footprint**: Removed obsolete `rawSourceFBO`, `rawSource2DFBO`, `fb1`, and `fb2` ping-pong framebuffers from `Deck.kt`, eliminating 16 full-resolution / square FBO allocations across the 4 decks and saving hundreds of megabytes of VRAM.
- **Automatic Preset Migration**: Existing presets containing legacy 3D modes or feedback parameters automatically map to `3d_elevation` in `fxSlot2` and `feedback` in `fxSlot1` upon loading.

### Modernization Upgrade to Dear ImGui 1.92 (`build.gradle.kts`, `KeyCombination.kt`, `ShortcutManager.kt`, `UIManager.kt`, `UITheme.kt`, `UIThemeStyler.kt`, `ParametersKeyboardTest.kt`)
- **Dear ImGui 1.92.7.1 Upgrade**: Upgraded `io.github.spair:imgui-java` from `1.86.12` to `1.92.7.1`, bringing the desktop UI to the latest ImGui release.
- **New Key & Navigation Input API**: Replaced obsolete `ImGui.getKeyIndex(ImGuiKey.*)` with direct `ImGuiKey` constants and implemented `KeyCombination.glfwKeyToImGuiKey()` to map GLFW keycodes to ImGuiKey codes in `ShortcutManager.isTriggered`. Fixed remaining raw GLFW keycodes in `UIManager.kt`, `LibraryPanel.kt`, and `PreferencesPanel.kt` to prevent `IsNamedKey` assertion failures.
- **64-bit Texture Handles**: Converted OpenGL texture handles passed to `ImGui.image(...)` to `Long` (`.toLong()`) across deck control, mixer, and video export modals.
- **Backend Lifecycle & Font Rebuilding**: Updated backend methods (`dispose()` to `shutdown()`), called `imguiGl3.newFrame()` in frame initialization, and replaced deprecated font update methods with discrete `destroyFontsTexture()` and `createFontsTexture()` calls, along with dynamic font scaling support (`ImGui.pushFont(font, 0f)`).
- **Layout & Style Safety Guards**: Submitted `ImGui.dummy(0f, 0f)` after cursor repositioning in `ParametersPanel.kt` and `MixerPanel.kt` to satisfy Dear ImGui 1.90+ boundary extension rules, and enforced positive clamps (`coerceAtLeast(1.0f)`) on `separatorSize` and `separatorTextBorderSize` in `UIThemeStyler.kt` and `UIManager.kt`.
- **Mixer Initialization Fix (`Mixer.kt`)**: Reordered `init` block after `mode` property declaration to prevent a startup `NullPointerException` during default transition configuration.

### Fix Visual Source Selection Crash, GLSL Relaxed Typing & Clean Startup Logging (`ParametersPanel.kt`, `VisualSourceRegistry.kt`, `DynamicVisualSource.kt`, `ISFParser.kt`, `ISFFilterRegistry.kt`, `ISFTransitionRegistry.kt`)
- **Resolved ImGui Launchpad Assertion Crash**: Fixed a JVM assertion crash (`id != window->ID`) when opening the "Select Visual Source" or "Load Preset" menus from an empty deck launchpad. Empty or blank ISF `DESCRIPTION` fields now fall back to title-cased filenames in `VisualSourceRegistry.kt` and `DynamicVisualSource.kt`, and all launchpad `ImGui.menuItem` calls now enforce `label.ifBlank { id }` and include unique `##` identifiers to avoid empty IDs and label collisions.
- **Relaxed GLSL Typing via GL_ARB_gpu_shader5 (`ISFParser.kt`)**: Injected `#extension GL_ARB_gpu_shader5 : enable` and `#extension GL_EXT_gpu_shader4 : enable` into preprocessed ISF fragment and vertex shaders. Enables implicit type conversions between `int` and `uint`, bitwise shifts, and mixed equality checks, successfully compiling complex shaders such as `Tiny Date Time Overlay.fs` and `Random Characters.fs`.
- **99.7% GL Driver Fragment Compile Rate**: 326 out of 327 fragment shaders in the user library now compile cleanly with zero errors on the Mesa/OpenGL 3.3 driver.
- **Scoped Directory Scanning & Clean Startup Output**: Explicitly restricted `ISFFilterRegistry`, `ISFTransitionRegistry`, and `VisualSourceRegistry` to skip cross-scanning mismatched directory domains (e.g. `library/sources` is skipped during filter/transition scans). User shader compilation failures are now logged as concise, single-line warnings rather than dumping multi-page stack traces into stdout/stderr on startup.

### Fix Properties Panel Disappearing When Library Is Half-Visible (`ShortcutManager.kt`, `LibraryPanel.kt`, `ParametersKeyboard.kt`, `PresetListPanel.kt`, `PlaylistEditorPanel.kt`, `QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`)
- **Fixed Properties Selection Loss**: Resolved an issue where selecting a parameter cell in `ParametersPanel` briefly showed controls in `PropertiesPanel` before immediately disappearing when the Library panel was in half-visible (`HALF`) mode.
- **Root Cause & `ShortcutManager.isTriggered()`**: In `LibraryPanel.kt`, `ShortcutManager.matchesKey("library.load_deck_a", GLFW_KEY_1)` was being invoked without verifying if the key was actually pressed via ImGui. Because `library.load_deck_a` is bound to key `1` by default, `isLoadA` evaluated to `true` on every frame while the Library was visible, repeatedly loading the selected preset into Deck A at 60 FPS. This recreated Deck A's parameters each frame, causing `PropertiesPanel` to detect stale parameter references and reset the selection. Added `ShortcutManager.isTriggered(actionId)` to properly check active ImGui modifier state and `ImGui.isKeyPressed()`.
- **ParametersKeyboard Shortcut Guards**: Updated `parameters.save_deck` and `parameters.save_deck_as` in `ParametersKeyboard.kt` to use `ShortcutManager.isTriggered()` to prevent spurious triggers when modifier keys are held.
- **Child Window Focus Guard**: Guarded ImGui focus-driven auto-selection checks (`ImGui.isItemFocused()`) in all four Library browser panels (`PresetListPanel`, `PlaylistEditorPanel`, `QueueActionsPanel`, `BgQueueActionsPanel`) to verify that the child window itself has active focus (`ImGui.isWindowFocused(ChildWindows)`) and matches `LibraryPanel.activeSelectionSource`.

### Comprehensive Multi-Type MIDI Subsystem, Soft Takeover, Relative Rotary Decoding & Preferences MIDI Controls Manager (`MidiEngine.kt`, `MidiMappingManager.kt`, `PreferencesPanel.kt`, `UIManager.kt`, `CVRegistry.kt`, `MidiModulatorSection.kt`, `ParametersRenderer.kt`)
- **Multi-Message MIDI Engine**: Expanded `MidiEngine` to capture `NOTE_ON`, `NOTE_OFF`, `CONTROL_CHANGE`, and `PITCH_BEND` events. Implemented lock-free atomic array storage for 16 channels of 128 CCs, 16 channels of 128 Notes, and 16 channels of 14-bit Pitch Bend values.
- **Live MIDI Monitor (Sniffer)**: Built a real-time packet monitor and history sniffer displaying incoming timestamps, channels, types, indices, raw values, and normalized progress bars directly in the Preferences UI.
- **Dedicated "MIDI Controls" Tab in Preferences**: Moved MIDI settings out of the Audio Hardware section into a dedicated `Category.MIDI_CONTROLLER` tab in `PreferencesPanel`, complete with hardware status, device enumeration, hotplug rescan, profile management (new/save/delete), global performance action triggers, and a searchable parameter mappings table.
- **Intelligent Signal Classification & Learn Pipeline**: MIDI Learn inspects incoming streams to automatically infer whether a control is a discrete button/pad (`BUTTON_NOTE`), continuous pot/slider (`CONTINUOUS_CC`), endless rotary encoder (`ROTARY_*`), or pitch bend, while allowing full user overrides.
- **Continuous Control Shaping & Slew Filter**: Added editable Min/Max numeric range clamping, Invert boolean, and an exponential Slew smoothing filter ($0 \dots 250\,\text{ms}$) to eliminate 7-bit zipper noise and discrete stepping on shader uniforms.
- **Soft Takeover (Pickup)**: Introduced Soft Takeover mode to eliminate jarring parameter jumps when switching presets. Parameter values remain untouched until the physical control moves across the stored software value, with live telemetry and visual pickup status cues.
- **Relative Rotary Encoders**: Full decoding support for the three dominant endless encoder standards: Binary Offset (64-centric), Signed Bit (1-centric), and Two's Complement (1-centric), with configurable step size scaling.
- **Discrete Trigger Modes**: Added Toggle (latched), Momentary (active only while depressed), Step Increment, and Step Decrement modes for buttons and pads.
- **Modulation Matrix Note Integration**: Expanded `CVRegistry` and `ParametersRenderer` to support `midi_note_<channel>_<note>` modulators alongside `midi_cc_<channel>_<cc>`.
- **Full Backward Compatibility**: All new fields in `MidiControlMapping` default seamlessly, ensuring existing `library/midi/*.json` profile files load without error or data loss.

### Flexible ISF Shader Management, Role Auto-Detection & Folder Hierarchy (`ISFScanner.kt`, `ISFModels.kt`, `ISFParser.kt`, `ISFTextureLoader.kt`, `ISFVisualSource.kt`, `ISFFilter.kt`, `VisualSourceRegistry.kt`, `ISFFilterRegistry.kt`, `ISFTransitionRegistry.kt`, `ShaderPickerPopup.kt`)
- **JSON Input Role Auto-Detection**: Eliminated rigid directory requirements (such as forcing shaders into specific `Generators/`, `Filters/`, or `Transitions/` folders). The scanner inspects the declared `INPUTS` in the shader's JSON header:
  - **0 image inputs** $\to$ Auto-classified as **Generator** (`ISFAssetType.GENERATOR` / `VisualSourceRegistry`).
  - **1 image input** (`inputImage`) $\to$ Auto-classified as **Filter** (`ISFAssetType.FILTER` / `ISFFilterRegistry`).
  - **2+ image inputs** (`startImage`, `endImage`) or presence of a `progress` float $\to$ Auto-classified as **Transition** (`ISFAssetType.TRANSITION` / `ISFTransitionRegistry`).
- **Preserved Folder Hierarchies as Categories**:
  - Automatically captures user subfolder structures (e.g. `Packs/Retro/Noise`) and attaches them to `folderPath` and shader category tags.
  - Recursively scans directory trees without requiring root-level flattening.
- **Hierarchical UI Browser & View Modes**:
  - `ShaderPickerPopup` now provides a dual view mode toggle: **Folders** (`Icons.FOLDER`) and **Flat** (`Icons.LAYOUT_FULL`).
  - **Folders Mode**: Renders collapsible, organized tree nodes (`ImGui.treeNodeEx`) matching the user's filesystem structure, with auto-expansion when searching.
  - **Flat Mode**: Displays a high-density 3-column table with category badges.
- **Relative Asset Resolution for `IMPORTED` Textures (`ISFTextureLoader.kt`)**:
  - Fully parses ISF `IMPORTED` asset declarations in both JSON dictionary and array schemas.
  - Loads referenced local assets (noise textures, lookup tables, image masks) relative to the shader file's original directory using thread-safe STBImage loading on Thread 0.
  - Injects `uniform sampler2D <name>;` into generated GLSL.
  - Binds imported textures across sequential texture units in `ISFVisualSource` and `ISFFilter` with zero per-frame heap allocations during render loops.

### Transition Settings to Preferences Across UI, Storage & Shortcuts (`PreferencesPanel.kt`, `AppPreferences.kt`, `BroadcastPreferences.kt`, `UITheme.kt`, `MenuBar.kt`, `ShortcutManager.kt`)
- **UI Nomenclature**: Standardized all user-facing dialogs, menus, and HUD tooltips from "Settings" to "Preferences". The top menu bar now provides `File > Preferences...` and telemetry quick-launch actions open Preferences categories directly.
- **Dedicated Global Shortcut**: Added `Ctrl+P` (Windows/Linux) and `Cmd+P` (macOS) shortcut (`global.preferences`) to immediately open the Preferences dialog from anywhere in the application.
- **Model & Class Refactoring**:
  - Renamed `AppSettings` to `AppPreferences`, preserving `typealias AppSettings = AppPreferences` for backward compatibility.
  - Renamed `BroadcastSettings` to `BroadcastPreferences`, with `typealias BroadcastSettings = BroadcastPreferences`.
  - Renamed `SettingsPanel` to `PreferencesPanel`, with `typealias SettingsPanel = PreferencesPanel`.
- **Transparent Configuration Migration**:
  - Application configuration is now persisted to `lsd-preferences.properties` instead of `lsd-settings.properties`.
  - Seamless fallback: `loadPreferences()` automatically inspects `lsd-preferences.properties` first, gracefully falling back to legacy `lsd-settings.properties` if present to guarantee no user settings are lost.
  - Preserved deprecated compatibility wrappers `saveSettings()` and `loadSettings()` delegating to `savePreferences()` and `loadPreferences()`.
- **Test Suite Modernization**: Replaced legacy settings tests with `PreferencesDefaultsTest`, `BroadcastPreferencesTest`, and `AudioEnginePreferencesTest`, adding comprehensive tests for `lsd-preferences.properties` persistence and legacy fallback loading.

### Oscilloscope Controls Overlay & Tab Row Live Button Migration (`OscilloscopeDrawer.kt`, `PropertiesPanel.kt`, `ScopeTimebaseTest.kt`)
- **Overlaid Timebase Dropdown**: Moved the timebase selector directly inside the oscilloscope canvas in the top-right corner with semi-transparent frame styling, eliminating the previous controls bar above the oscilloscope and creating a compact, hardware-like oscilloscope layout.
- **Dynamic Auto Timebase Label**: When set to Auto, the dropdown text dynamically displays the active automatically selected time window (e.g. `Auto (10s)`, `Auto (1s)`).
- **Streamlined Canvas Presentation**: Removed the auxiliary division label (`30m/div`) beside the dropdown for minimal, uncluttered visual presentation.
- **Tab Row `[ LIVE ]` / `[ MUTED ]` Button**: Relocated the Master Cell Mute/Live toggle button to the top tab row (`Value`, `MIDI`, `LFO`, `SEQ`, `Audio`), aligned to the right, matching tab height and maintaining consistent button width.
- **Streamlined Tab-to-Scope Header**: Removed the redundant parameter path header row (`Deck A | ...`), the separator line beneath the tab bar, and the separator line beneath the header row, maximizing vertical screen real estate for the oscilloscope and modulator controls.
- **Zero-Allocation Render Path**: Preallocated immutable label arrays across all physical Auto duration tiers (`1s`, `10s`, `100s`, `15m`, `2.5h`, `24h`) in `OscilloscopeDrawer`, avoiding GC string and array allocations during render loops.

### Universal Shader Ecosystem Support — ISF, Shadertoy & GLSLSandbox (`ISFParser.kt`, `ISFVisualSource.kt`, `Renderer.kt`, `AudioTexture.kt`, `VisualSourceRegistry.kt`, `ISFScanner.kt`)
- **Multi-Format Ingestion & Smart Detection**: Shaders across the live visuals ecosystem (**ISF**, **Shadertoy**, and **The Book of Shaders / GLSLSandbox**) are now automatically recognized, normalized, and cataloged without requiring manual code conversion or JSON headers.
- **Legacy GLSL 1.20 Core 3.30 Compatibility**: Injects automatic polyfills for legacy GLSL calls (`texture2D`, `textureCube`, `texture2DRect`, `texture2DProj`) and aliases `gl_FragColor` to modern core outputs.
- **Complete ISF Macro Suite**: Added built-in macros `IMG_THIS_PIXEL`, `IMG_THIS_NORM_PIXEL`, and `IMG_SIZE` alongside existing `IMG_NORM_PIXEL` and `IMG_PIXEL`.
- **Automatic Shadertoy Entry Point Shim**: Shaders featuring `void mainImage(...)` automatically receive entry-point bridging to `void main()` writing to normalized fragment coordinates.
- **Unified Uniform Bridge**: Pre-injects and binds unified uniform sets on every frame in `Renderer.kt`:
  - Resolution: `RENDERSIZE`, `iResolution` (vec3), `u_resolution`, `resolution`
  - Clocks & Time: `TIME`, `iTime`, `u_time`, `time`, `TIMEDELTA`, `iTimeDelta`, `u_delta`
  - Frame & FrameRate: `FRAMEINDEX`, `iFrame`, `u_frame`, `iFrameRate`
  - Calendar / Clock: `DATE`, `iDate` (year, month, day, seconds since midnight)
  - Interactive Mouse: `iMouse` (vec4 with pixel coordinates and click drag status), `u_mouse` / `mouse` (normalized vec2)
  - Audio Scalars: `audioVolume`, `audioBass`, `audioMid`, `audioTreble` from `CVRegistry`
- **Real-Time Audio FFT & Waveform Texture (`AudioTexture.kt`)**: Implemented a dedicated 512x2 floating-point texture (`GL_R32F`) updating live from `AudioEngine` (Row 0: 512 FFT magnitude bins; Row 1: 512 waveform samples) bound to `audioFFT` and `iChannel0` with zero audio thread allocation.
- **Multi-Pass Visual Generators (`ISFVisualSource.kt`)**: Extended full multi-pass ping-pong FBO rendering to visual generators, supporting offscreen pass targets, dimension expressions (`$WIDTH/2.0`, `$HEIGHT/2.0`), persistent history buffers, and 32-bit floating point passes (`FLOAT: true`).

### Properties Panel Title Bar & Typography Synchronization (`PropertiesPanel.kt`, `UIManager.kt`)
- **Synchronized 1.5x Title Bar Height**: Configured the Properties panel window with `NoTitleBar` and `MenuBar` flags wrapped in `PanelTitleBar.withFramePadding(session)`, eliminating the default un-styled window title bar and rendering the synchronized 1.5x scaled title bar (`PanelTitleBar.calculateHeight(session)`) matching the height of the Parameters panel to the left.
- **Consistent H3 Typography**: Aligned the `"Properties"` title text typography to use `UITheme.FontLevel.H3` and optical vertical text centering via `PanelTitleBar.draw(session, "Properties")`, guaranteeing identical font styling, weight, and visual baseline between Parameters and Properties.

### Keyboard Shortcuts Overhaul, Grid Layout, Rebinding & Collision Detection (`SettingsPanel.kt`, `ShortcutManager.kt`, `KeyCombination.kt`, `ShortcutAction.kt`, `Main.kt`, `LibraryPanel.kt`, `ParametersKeyboard.kt`)
- **Centralized `ShortcutManager` Engine**: Decoupled hardcoded GLFW keyboard shortcuts across `Main.kt`, `LibraryPanel.kt`, `ParametersKeyboard.kt`, and `UIManager.kt` into a centralized `ShortcutManager` service with persistent keybindings storage (`~/.liquidlsd/keybindings.json`).
- **Swapped 2-Column Grid Layout in Settings**: Redesigned **Settings → Keyboard Shortcuts** table to place **Action Names & Detailed Descriptions on the Left** and **Shortcut Key Badges & Rebind Controls on the Right**.
- **Live Search & Filtering Bar**: Added search filter bar (`Icons.SEARCH`) allowing instant filtering of shortcuts by action name, description, category, or current keypress combination.
- **Interactive Key Combination Rebinding**: Clicking any shortcut key badge opens an interactive recording modal allowing users to press any custom key combination (with full modifier support: `Ctrl`, `Shift`, `Alt`, `Super`/`Cmd`), cancel (`Esc`), or unbind (`Backspace`/`Delete`).
- **Scope-Aware Collision Detection**: Automatically detects duplicate keybindings across `GLOBAL` and context-specific scopes. Displays amber warning highlights, conflict badges (`Icons.ALERT`), conflict tooltips, and quick resolution options (`Swap` keybindings, `Reset` to default).

### Contextual In-Properties MIDI Learn (`PropertiesPanel.kt`, `MidiModulatorSection.kt`, `ParametersState.kt`, `ParametersRenderer.kt`, `MenuBar.kt`, `UIManager.kt`, `MixerPanel.kt`)
- **Elimination of Global Modal MIDI Map Mode**: Removed the `MIDI Map` toggle item from the main menu bar (`MenuBar.kt`) and removed the global `isMidiLearnMode` boolean state from `ParametersState.kt`.
- **Inline `[ Learn MIDI ]` Controls**:
  - Unbound MIDI cells in the Properties panel (`PropertiesPanel.kt`) now feature a prominent `[ Learn MIDI ]` button alongside explicit instructions.
  - Clicking `Learn MIDI` updates the button locally to `[ ⏳ Waiting for MIDI CC... (Click to Cancel) ]` with Orchid active styling.
  - Automatically disengages after 15 seconds of inactivity or upon selecting a different cell/tab.
- **In-Context Re-Learn & Unbind**: Bound MIDI parameters in `MidiModulatorSection.kt` render `[ Re-Learn MIDI ]` and `[ Unbind MIDI ]` controls directly above DC Offset and Depth sliders.
- **Matrix Target Highlighting**: The active learning parameter cell in the Parameters matrix displays a glowing cyan border outline while listening for incoming MIDI CC messages.

### First-Class External Video Feeds in Universal Shader Picker (`ShaderPickerPopup.kt`, `ParametersTabs.kt`, `ExternalVideoSource.kt`, `ExternalVideoSourceTest.kt`)
- **Direct Stream Selection in Universal Shader Picker**: Discovered external video streams (PipeWire, Spout2, Syphon) are now listed directly within `ShaderPickerPopup` alongside procedural sources under a dedicated `External Sources` category pill positioned immediately beside `All`.
- **Live Stream Visual Distinction**: External stream rows in the picker table are accented in emerald green and badged with the Lucide live activity icon (`Icons.ACTIVITY`), clearly distinguishing live video feeds from compiled GLSL shaders.
- **Dynamic Header Source Button Display**: Selecting an external feed directly updates the deck header button to reflect the stream's name (e.g. `[OBS-Camera ▾]`), providing instant situational awareness during live performances.
- **Elimination of Conditional UI Layout Shifts**: Removed the conditional "Server" combo dropdown that previously appeared inside the Parameters `SRC` tab only for `ExternalVideoSource`, establishing a permanent, non-shifting layout containing only parameter sliders (`Gain`).
- **CV Parameter Routing Stability**: The canonical parameter modulation path remains stable (`Deck A/External Video/Gain`), ensuring existing presets and CV modulation assignments persist cleanly regardless of stream name or server reconnections.

### Menu Bar, Spacer, and Panel Header Height Expansion (`MenuBar.kt`, `UIManager.kt`, `ParametersPanel.kt`, `PropertiesPanel.kt`, `WindowLayoutSafetyTest.kt`)
- **Main Menu Bar 50% Taller**: Dynamically scaled the main menu bar height by 1.5x via `MenuBar.calculateHeight(session)` and `MenuBar.calculateFramePaddingY(session)`. All child elements, recording badges, ISF status pills, Ableton Link pills, drag regions, and window controls are vertically centered.
- **Top Spacer 100% Taller**: Doubled `UIManager.TITLE_BAR_PANEL_GAP` from `1.0f` to `2.0f`, establishing a clean 2 px visual divider separating the top menu bar from the workspace panels.
- **Left Panel (Parameters) & Middle Panel (Properties) Headers 50% Taller**: Expanded the Parameters window menu bar and column header row by 1.5x, and scaled the Properties CV tab buttons (`drawCvTabRow`) by 1.5x for improved touch/click hit targets and visual harmony across the primary workspace columns.
- **Unified Panel Title Bars (`PanelTitleBar.kt`)**: Added shared `PanelTitleBar` helper unifying title bar rendering for `Parameters` and `Properties`. Both panels now share synchronized 1.5x height scaling, window frame padding, `H3` typography, and optical upward vertical text centering (`TEXT_Y_OPTICAL_OFFSET = 3.0f`), guaranteeing visual consistency and zero style drift when future adjustments are made.

### Suite C UI Panel Migration — Phase 3: Parameters Panel (`ParametersPanel.kt`, `ParametersState.kt`, `ParametersRenderer.kt`, `ParametersTabs.kt`, `ParametersKeyboard.kt`, `ParametersUndo.kt`, `UIManager.kt`, `DeckControlPanel.kt`, `DeckPresetController.kt`, `MixerPanel.kt`, `PropertiesPanel.kt`, `LibraryPanel.kt`, `SettingsPanel.kt`)
- **Panel Renaming (`Preset Grid` → `Parameters`)**: Renamed Column 1 (the left parameter matrix, modulation routing grid, and deck/mixer tabs) to **`Parameters`**, completing Phase 3 and the overall migration to the Suite C panel architecture (`Parameters`, `Properties`, `Mixer`, `Library`).
- **Codebase Cleanliness & Zero-Trace Migration**: Renamed all source files, classes, models, and tests:
  - `PresetGridPanel.kt` → `ParametersPanel.kt` (object `ParametersPanel`)
  - `PresetGridState.kt` → `ParametersState.kt` (class `ParametersState`, `ParameterCellId`, `ParametersUndoSnapshot`)
  - `PresetGridRenderer.kt` → `ParametersRenderer.kt` (object `ParametersRenderer`)
  - `PresetGridTabs.kt` → `ParametersTabs.kt` (object `ParametersTabs`)
  - `PresetGridKeyboard.kt` → `ParametersKeyboard.kt` (object `ParametersKeyboard`)
  - `PresetGridUndo.kt` → `ParametersUndo.kt` (object `ParametersUndo`)
  - `PresetGridKeyboardTest.kt` → `ParametersKeyboardTest.kt`
  - `PresetGridClipboardTest.kt` → `ParametersClipboardTest.kt`
  - Updated all caller references, window names (`ImGui.begin("Parameters")`), internal ImGui IDs, tooltips, comments, and variable names with zero remaining references to `PresetGrid`, `PresetCell`, or `Preset Grid` in `src/`.
- **Documentation & User Guides**: Updated `ARCHITECTURE.md`, `docs/developer/ui.md`, `docs/developer/preset_management.md`, `docs/developer/interop_roadmap.md`, `docs/developer/unified_control_mapping.md`, `docs/developer/screen_capture_and_ui_iteration_proposal.md`, `docs/getting_started.md`, `docs/user_guide/your_workspace.md`, `docs/user_guide/modulation.md`, `docs/user_guide/performance_controls.md`, and `docs/user_guide/presets_and_library.md`.

### Suite C UI Panel Migration — Phase 2: Properties Panel (`PropertiesPanel.kt`, `UIManager.kt`, `SettingsPanel.kt`, `PresetGridRenderer.kt`, `Evaluators.kt`)
- **Panel Renaming (`Cell Config` → `Properties`)**: Renamed Column 2 (the center parameter and modulation editor panel) to **`Properties`**, progressing Phase 2 of the Suite C UI simplification.
- **Codebase Cleanliness & Zero-Trace Migration**: Renamed `CellConfigPanel.kt` to `PropertiesPanel.kt` (object `PropertiesPanel`), updated window titles, and replaced all internal references and empty-state captions across the codebase with zero remaining references in `src/`.
- **Documentation & User Guides**: Updated user guides, getting started diagrams, Settings shortcut references, and developer documentation to reflect `Properties`.

### Suite C UI Panel Migration — Phase 1: Mixer Panel (`MixerPanel.kt`, `MixerLayout.kt`, `UIManager.kt`, `MixerLayoutTest.kt`, `WindowLayoutSafetyTest.kt`)
- **Panel Renaming (`Mixer / Monitor` → `Mixer`)**: Renamed Column 3 (the right-hand panel containing master output preview, crossfader, and 4-deck monitors) to **`Mixer`**, initiating Phase 1 of the Suite C UI simplification.
- **Codebase Cleanliness & Zero-Trace Migration**: Renamed `MixerMonitorPanel.kt` to `MixerPanel.kt` (class `MixerPanel`), `MixerMonitorLayout.kt` to `MixerLayout.kt` (`MixerLayoutCalculator`, `MixerLayout`), and updated all references, drawing calls, and unit tests across the codebase.
- **Documentation & User Guides**: Updated `ARCHITECTURE.md`, `docs/developer/ui.md`, `docs/getting_started.md`, `docs/user_guide/your_workspace.md`, and technical architecture documentation to consistently use `Mixer`.

### Coordinate-Space 2D View Transformations (`blit.vert`, `mandala/shader.vert`, `Renderer.kt`, `Shader.kt`)
- **Direct Coordinate-Space Zoom & Roll (`blit.vert`, `Renderer.kt`)**: Re-architected 2D View transformations (`View > Zoom` and `View > Rotate Z`) so scaling and in-plane roll operate in coordinate space during visual source generation, rather than blitting an intermediate 16:9 texture card onto `cleanFBO`.
- **Full-Screen Continuous Evaluation**:
  - For infinite procedural generators (e.g. "Brick Pattern" ISF, fractal noise, plasma), zooming out evaluates equations across a wider coordinate space, filling the entire screen with smaller pattern elements without rectangular borders.
  - For finite visual objects (e.g. Mandala), scaling down renders the centered object cleanly surrounded by transparent black space, allowing downstream feedback loops and spatial effects to expand and fill the entire screen.
  - When rotating in the Z axis (`Rotate Z`), patterns rotate smoothly without revealing spinning rectangular boundaries or cropped corners.
- **Zero Tiling / Quad Borders**: Eliminated texture card wrapping and tiling heuristics. Dynamic 2D sources render directly to `cleanFBO` with `uZoom`, `uRotateZ`, and `uAspectRatio` injected into `blit.vert` and `mandala/shader.vert`.
- **Feedback Zoom Disambiguation (`feedback.frag`, `Renderer.kt`, `web/renderer.js`)**: Disambiguated the feedback zoom uniform from vertex-stage 2D view zoom by renaming it to `uFbZoom`. Resolves a critical bug where setting `FB Zoom` to small positive values (e.g. `0.001`) inadvertently triggered camera zoom in `blit.vert`, instantly shrinking the quad UVs 1000× to a pinprick. Explicitly initialized fullscreen quad passes (`feedbackShader`, `mixerShader`, `blitShader`) with identity vertex uniforms.

### GitHub Actions Automated Release Notes Scoping (`release.yml`, `docs/release_notes.md`, `RELEASE_NOTES.md`, `DECISIONS.md`)
- **Scoped Release Notes Extraction**: Configured automated release note extraction in `release.yml` to extract only the notes added between `prev_tag` and `HEAD` from candidate release notes files via `git diff`. Eliminates historical accumulation where previous release notes persisted into newly published releases.
- **Fallback to Topmost Unreleased Section**: When `prev_tag` is not available, extraction scopes strictly to the first `### ` section under `## [Unreleased]`, preventing unbounded multiversion capture.
- **Release Documentation Consolidation**: Cleanly filed 0.9.1 feature freeze sections (Phase 1–4 Ableton Link & ISF management, PipeWire 0.3 video ingest) under `## Version 0.9.1`, synchronizing `docs/release_notes.md` and `RELEASE_NOTES.md`.

### Architecture Compliance & Zero-Allocation Render Loop Optimizations (`VisualSourceRegistry.kt`, `Main.kt`, `MidiMappingManager.kt`, `ParameterResolver.kt`, `CVRegistry.kt`, `Evaluators.kt`, `Deck.kt`, `PresetManager.kt`)
- **Thread 0 OpenGL Compilation Discipline (`VisualSourceRegistry.kt`, `Main.kt`)**: Added `pendingGlTasks` concurrent queue to `VisualSourceRegistry` and `processPendingGlTasks()` called exclusively on Thread 0 inside `Main.kt` render loop. Background source scans now delegate `Shader(...)` compilation to Thread 0, completely preventing GLFW/GL driver errors on Linux. Initial startup scans default to synchronous (`async = false`) compilation on Thread 0 before entering the render loop.
- **Pre-Resolved Flat Array MIDI CC Updating (`MidiMappingManager.kt`, `Deck.kt`, `PresetManager.kt`)**: Replaced per-frame string parsing and recursive parameter tree traversals in `MidiMappingManager.update(mixer)` with an indexed flat `ResolvedMidiBinding` array. Resolved bindings are invalidated and rebuilt only when MIDI mappings change or when presets/sources are swapped.
- **Concurrent Parameter Path Memoization (`ParameterResolver.kt`)**: Implemented a thread-safe `ConcurrentHashMap` path resolution cache in `ParameterResolver`, eliminating O(N) recursive tree traversals on modulators and MIDI mappings.
- **Indexed CV Updates & Primitive Bit-Packed MIDI CC Keys (`CVRegistry.kt`)**: Maintained active non-audio CV sources in a contiguous `activeNonAudioSources` array traversed with primitive integer index bounds, avoiding per-frame map iterations. Incoming MIDI CC lookups now bit-pack channel and CC values into 64-bit primitives (`(channel.toLong() shl 32) or cc.toLong()`), removing per-frame string splitting.
- **Zero-Allocation Audio Follower Lookup (`Evaluators.kt`)**: Guarded `AudioFollowerTracker.process` with direct state map lookup before falling back to `computeIfAbsent`, eliminating capturing lambda heap allocations in the audio evaluation pipeline.
- **Broadcast Settings Test Determinism (`BroadcastSettings.kt`, `BroadcastSettingsTest.kt`)**: Added `BroadcastSettings.resetDefaults()` and isolated test cases to guarantee that existing user configuration files do not bleed into test assertions.

### Web Broadcast Configuration & Dynamic Menu Visibility (`BroadcastSettings.kt`, `BroadcastEngine.kt`, `SettingsPanel.kt`, `MenuBar.kt`, `Main.kt`)
- **Removed Hardcoded Credentials**: Removed hardcoded default relay server URL (`http://spaz.org/lsd-relay`) and broadcaster secret token (`lsd25`) from `BroadcastSettings.kt`, initializing both as empty strings (`""`).
- **Dynamic Output Menu Item**: Hid the `Output > Web Broadcast` menu item in `MenuBar.kt` when either the relay server URL or broadcaster token is not populated in Settings (`BroadcastSettings.isConfigured`).
- **Safeguarded Broadcast Connection**: Added checks in `BroadcastEngine.startBroadcast()`, `BroadcastEngine.connectAsync()`, `SettingsPanel.kt` (disabling "Go Live" with helpful tooltip when unconfigured), and `Main.kt` startup logic to prevent connection attempts without valid credentials.

### UI Text Formatting & Font Glyph Safety (`UITheme.kt`)
- **Format String Corruption Fix (`UITheme.kt`)**: Replaced calls to native `ImGui.textColored(...)` in semantic text helpers (`bodyColored`, `h1Colored`, `h2Colored`, `h3Colored`, `captionColored`, `codeColored`) with explicit `PushStyleColor(ImGuiCol.Text, ...)` + unformatted `ImGui.text(text)` + `PopStyleColor()`. `ImGui.textColored` passes text strings as printf format strings (`fmt`), which caused arbitrary memory reads and corrupted text whenever strings contained `%` characters (such as the Beat Tracker confidence percentage readout `"$confPercent%"`).
- **Caption Text Safety (`UITheme.kt`)**: Implemented `UITheme.caption(...)` via `PushStyleColor(ImGuiCol.Text, getColorU32(ImGuiCol.TextDisabled))` + `ImGui.text(text)` + `PopStyleColor()`, removing vulnerable `ImGui.textDisabled(text)` format string handling.
- **Lucide Icon Support in H1 / H2 Headers (`UITheme.kt`)**: Enabled `withIcons = true` when loading `fontH1` and `fontH2` in `UITheme.loadFonts()`, resolving missing glyph `?` placeholders when rendering headers containing `Icons.*` (such as `theme.h2("${Icons.SETTINGS} Beat Clock Mode")`).

### Ableton Link & Master Tempo Deck Architecture (`TempoSyncPanel.kt`, `LinkSyncManager.kt`, `BeatTrackToLinkDamping.kt`, `AudioEngine.kt`, `AudioEnginePanel.kt`, `MenuBar.kt`, `SettingsPanel.kt`, `UITheme.kt`)
- **Resolume-Inspired Master Tempo Deck (`TempoSyncPanel.kt`)**: Extracted timing and tempo controls into a dedicated "Tempo & Sync" settings category with intuitive transport controls: large BPM readout with visual beat-flash indicator, 4-beat bar progress dots, tap tempo button, manual ±0.1 / ±1.0 BPM nudging, downbeat resync, and clock source selection (`AUDIO_TRACKER`, `ABLETON_LINK`, `MANUAL_TAP`).
- **Clean Separation of Concerns**: Streamlined `AudioEnginePanel` to focus purely on hardware devices, backends (JACK / Java Sound), stereo channel routing, gain/volume, and audio signal/CV oscilloscopes, while moving high-level timing and network sync to `TempoSyncPanel`.
- **Enhanced MenuBar Tempo Navigation**: Right-clicking the BPM indicator or clicking the 4-beat phase dots now directly opens the dedicated Tempo & Sync settings deck, with new quick-access menu items for toggling Ableton Link and opening configuration.
- **Eliminated `SyncMode` State Machine**: Removed the redundant `SyncMode` enum (`DISABLED`, `LINK_FOLLOWER`, `AUDIO_BROADCAST`), mode transition lock, background coroutine jobs, and `AudioTempoEventSink` delegation interface.
- **Direct Ableton Link State Integration**: Ableton Link synchronization is now governed directly by `AbletonLinkEngine.isEnabled`. When enabled, audio beat tracker tempo/phase updates pass through `BeatTrackToLinkDamping` signal filtering (lambda callbacks `onTempoCommitted` and `onBeatAligned`) directly to `AbletonLinkEngine`.
- **Streamlined UI & Menus**: Removed `SyncMode` radio button controls and transmission status badges from `AudioEnginePanel`, and simplified the header status pill in `MenuBar` to clean `LINK [peers]` state indicators.

### Settings & UI Controls (`SettingsPanel.kt`, `AudioEnginePanel.kt`, `Main.kt`, `MenuBar.kt`, `UITheme.kt`, `AppSettings.kt`, `BrowserRowMoreButton.kt`)
- **Audio Engine & General Settings Layout Refinement (`AudioEnginePanel.kt`, `SettingsPanel.kt`)**:
  - Moved the MIDI detection hardware status readout from `AudioEnginePanel` to `SettingsPanel > General`, positioning it inline to the right of the "Enable MIDI" checkbox.
  - Placed dropdown combo boxes for Audio Backend, Input Hardware Device, and Channel Routing inline on the same line as their text labels in `AudioEnginePanel`.
  - Moved Input Gain and System Volume sliders from the right column to the left column directly below Channel Routing.
  - Replaced the standalone "Driver: [Backend]" section with colored status badges ("Jack active", "Java Sound Active", or "Audio Inactive") positioned inline to the right of the "Enable Audio Engine" checkbox.
  - Commented out the "Switch to JACK Audio" reconnect button with `// TODO: make this button less annoying`.
- **Settings Modal Closure Fix**: Fixed an issue where toggling "Enable MIDI" in Settings > General would immediately close the Settings modal window. Row context buttons (`BrowserRowMoreButton` and Preset Grid column kebab) now inspect ImGui widget hover states (`ImGui.isItemHovered()`) rather than raw mouse screen coordinates, preventing clicks inside modal windows from erroneously firing background row popups and closing active modals.
- **Settings Layout & Categories Redesign**: Reorganized the Settings modal interface to promote **General** as the primary first tab. Moved parameter randomization, step sequencer, MIDI settings (and CC mappings), frameless window toggle, and SCS.3m trackpad console controls into a unified **Features** section on the General tab.
- **Video & Display Settings Streamlining (`SettingsPanel.kt`)**: Refined the layout under **Settings > Video & Display**:
  - Moved the "Internal render resolution..." caption inline to the right of the "Render Resolution" section header (`h2`).
  - Set the resolution preset dropdown width to 0.4x content width, removed its redundant text label, and configured popup height to display all items without scrollbars.
  - Removed the active size text readout line below the resolution dropdown.
  - Set the Display Scaling dropdown width to 0.4x content width and removed its redundant text label ("Output Scaling").
  - Moved the recording framerate dropdown inline to the right of the "Recording Framerate:" text label with 0.6x width.
- **Minimum Settings Modal Width (1000px)**: Updated `SettingsPanel` window size constraints and default sizing to enforce a minimum modal width of `1000px`.
- **Inline Trackpad Status**: Positioned the SCS.3m touchpad status readout and Polkit permission installer button inline to the right of the Enable Trackpad Console checkbox.
- **Startup & AutoVJ Dropdown Width Expansion**: Expanded the width of the **Startup Behavior** and **AutoVJ Dirty Behavior** dropdown combo boxes under Settings > General back to 1/3rd of panel content width (min 160px) for optimal readability.
- **Preset Size Slider Read-Only & Clean Layout**: Removed label text to the left of the Library Preset Name Size slider and marked its value text box as read-only (`ImGuiInputTextFlags.ReadOnly`) so it acts cleanly as a value display indicator driven by the slider.
- **Hardcoded Tap Tempo Key (`T`)**: Hardcoded global keyboard tap tempo to `T` in `Main.kt`, removing the `tapKeyTrigger` setting, enum, and UI toggle from Settings entirely.
- **Queue Key Trigger Toggle Deprecation**: Removed the `queueKeyTrigger` dropdown combo box from the MIDI & Controls settings panel pending future UI redesign, and updated the Keyboard Shortcuts cheatsheet table accordingly.

### Test Suite Isolation & Real-Time Audio Teardown (`AudioEngineTest.kt`, `CvModulatorTest.kt`)
- **AudioEngine Teardown & Lifecycle Isolation**: Added `@AfterTest` lifecycle teardown and `try-finally` safety in `AudioEngineTest` to immediately invoke `AudioEngine.stop()`, reset audio parameters, and close active JACK / Java Sound client threads when tests complete. Prevents background real-time audio callback threads from leaking into subsequent test suites and asynchronously clobbering CVRegistry audio signals (`audio_amp`, `audio_bass`, etc.).
- **CV Modulator Audio Test Isolation**: Guaranteed `AudioEngine.stop()` and `AudioFollowerTracker.reset()` are called during unipolar and audio follower modulator tests in `CvModulatorTest` for test determinism.

### ISF GLSL Uniform Deduplication & Directory Registry Scoping (`ISFParser.kt`, `ISFFilterRegistry.kt`, `ISFTransitionRegistry.kt`, `VisualSourceRegistry.kt`, `ISFParserTest.kt`)
- **Automatic Standard Uniform Deduplication**: Updated `ISFParser.buildGLSLFragmentShader()` to automatically detect and strip preexisting standard uniform declarations (`TIME`, `uAlpha`, `RENDERSIZE`, `TIMEDELTA`, `FRAMEINDEX`, `DATE`, `PASSINDEX`) from shader source bodies while declaring them safely at global scope at the top. Prevents GLSL 3.30 compilation errors (`redeclared`) when shaders explicitly declare built-in uniforms.
- **Directory & Asset Registry Separation**: Restricted `ISFFilterRegistry`, `ISFTransitionRegistry`, and `VisualSourceRegistry` from cross-scanning mismatched directory types (e.g. generator sources in `library/sources` are no longer parsed as filters or transitions, and filters/transitions in `library/filters` or `library/transitions` are not loaded as visual sources).
- **Filter & Transition Classification Guard**: `ISFFilterRegistry` verifies shaders have image inputs (`inputImage`) and are not generators before compilation; `ISFTransitionRegistry` ensures shaders declare transition categories, `progress` inputs, or transition directory paths before registering them.

### Stereo Audio Pipeline, Channel Selector & Visual VU Input Metering (`AudioEngine.kt`, `JackClient.kt`, `JavaSoundClient.kt`, `AudioEnginePanel.kt`, `AppSettings.kt`, `UITheme.kt`)
- **Dual-Channel Audio Ingestion (Stereo Capture)**: Upgraded both `JackClient` (Linux JACK/PipeWire dual input ports `lsd:input_1` and `lsd:input_2`) and `JavaSoundClient` (cross-platform 16-bit stereo 44.1kHz/48kHz capture with zero-allocation PCM deinterleaving and mono-fallback mirroring) to feed true stereo audio into the DSP engine.
- **Channel Routing Selector (Mix, Left Only, Right Only)**: Added `AudioChannelRouting` with options:
  - `Mix (L + R)` (Default): Standard DJ/broadcast -6dB arithmetic downmix ($s[i] = 0.5 \cdot (L[i] + R[i])$) guaranteeing zero digital clipping on coherent in-phase material while matching unity gain when switching from single-channel mono.
  - `Left Only`: Routes Left channel at full level.
  - `Right Only`: Routes Right channel at full level (or silence if no right channel present).
- **Real-Time 2-Channel Visual VU Peak Meter**: Implemented a responsive stereo peak/RMS input meter in the Audio Engine settings panel. Includes fast-attack / exponential decay ballistics, 1.2s peak-hold tick indicators, multi-segment color thresholds (-12 dB green, -3 dB amber/yellow, 0 dB red), instant `CLIP` LED badge, and visual `[Bypassed]` badge highlighting when a channel is bypassed by routing.
- **Settings Persistence**: Serialized `audioChannelRouting` property in `lsd-settings.properties` through `UITheme` and `AppSettings`.
- **Zero-Allocation Callback Safety**: All stereo metering, channel routing, and pre-allocated buffer transfers adhere strictly to JACK real-time callback safety constraints without heap allocations.

### Code Audit Fixes — Beta 57–62 Surface (post-beta.62)

**Real-time safety:**
- **`BeatTrackToLinkDamping` — removed `ReentrantLock` from JACK audio thread path** (#AUDIT-RT-01): `processRawBpm` and `processBeatOnset` are now lock-free and allocation-free. Internal ring-buffer/EMA state is single-writer (audio thread only) — no synchronization needed. The two `@Volatile` public properties provide visibility to the UI thread without locks. Logger calls are now deferred via `AtomicReference<String?>` and drained by the render thread from inside `AbletonLinkEngine.updateClockAnchor()` (GL thread, once per frame).
- **`BeatTrackToLinkDamping.calculateMedian()` — pre-allocated sort scratch buffer**: `DoubleArray(historyCount)` was re-allocated each call inside `processRawBpm`. Now uses a class-level `sortScratch: DoubleArray(16)` reused across frames — zero allocation on the hot path.
- **`PipeWireReceiverImpl.update()` — removed `pw_thread_loop_lock` from GL render thread** (#AUDIT-RT-02): `pw_stream_dequeue_buffer` / `pw_stream_queue_buffer` are safe to call from the consumer thread without the loop lock; the loop lock is only required when modifying stream topology (which happens in `start()`).
- **`PipeWireBridge.publishFrameBuffer()` — removed `pw_thread_loop_lock` from GL render thread + fixed blank frames** (#AUDIT-RT-02, #AUDIT-FUNC-01): The old code locked the PW loop on every rendered frame AND never copied pixel data into the buffer (immediate enqueue with no data). Now uses a lock-free `AtomicReference<ByteBuffer?>` staging slot (`pendingFrame`). The GL thread deposits the buffer reference atomically; the PW event-loop thread drains it via `drainPendingFrame()`, copies the RGBA pixels into the SPA buffer data pointer, then queues it. This simultaneously fixes the GL-thread blocking AND the blank-output bug.
- **`AbletonLinkEngine.shutdown()` — use-after-free safety** (#AUDIT-LINK-03): `shutdown()` now sets `isEnabled = false` before calling `activeBackend.close()`. Since `updateClockAnchor()` (called from the render thread) guards with `if (!isEnabled) return`, any concurrent call returns immediately without touching the native handle being destroyed. Closes the shutdown race window.

**Rendering performance:**
- **`Renderer.kt` fbDecay cubic curve**: `Math.pow((1.0f - s).toDouble(), 3.0).toFloat()` → `val invS = 1.0f - s; invS * invS * invS`.
- **`ISFVisualSource.setupUniforms()` — zero-allocation DATE uniform**: Replaced `LocalDateTime.now()` / `LocalTime.now()` per-frame with pure primitive epoch arithmetic. Month lookup uses two constant `IntArray` tables (`MONTH_STARTS_NORMAL` / `MONTH_STARTS_LEAP`) in the companion object.
- **`ISFVisualSource.setupUniforms()` — `forEach` → indexed loop**: `header.INPUTS.forEach` allocated an `Iterator` each frame. Replaced with `for (i in 0 until inputs.size)` — allocation-free.
- **`ISFLibraryRegistry.allAssets` — cached sorted snapshot**: The getter previously called `.toList().sortedBy {}` on every access (every render frame while the library panel is visible). Now rebuilt once per scan into `@Volatile cachedAssets`. The render thread reads from the pre-sorted stable list — zero allocation.
- **`SpoutReceiverImpl.update()` — eliminate per-frame `ByteArray`/`IntArray`**: Promoted `ByteArray(256)` + `IntArray(1)` locals to class-level `recvNameBuf`/`recvWBuf`/`recvHBuf` fields reused across frames.
- **`SpoutReceiverImpl.start()` — release receiver & texture handles on sender switch**: Ensured `start()` cleans up previous native receiver handles (`ReleaseReceiver`, `ReleaseSpout`) and GL textures before connecting to a new sender.
- **`PipeWireReceiverImpl.update()` — zero-allocation SPA buffer ingest**: Pre-allocated reusable `SpaData` structure via `bindMemory(datasPtr)` and passed raw native memory address directly to `glTexSubImage2D`/`glTexImage2D`, completely eliminating per-frame `SpaData` and `ByteBuffer` wrapper heap allocations on Thread 0.
- **`PipeWireBridge` — background frame draining worker & SPA buffer mapping**: Wired `drainPendingFrame()` to a dedicated background IO coroutine worker so that frames deposited via `publishFrameBuffer()` are reliably drained and published to PipeWire consumers without blocking Thread 0. Fixed SPA buffer data pointer resolution using `reusableSpaData.bindMemory(datasPtr)` to properly map pixel buffer offsets.
- **`SyphonBridge.textureSizeForImage()` — eliminated per-frame `IntArray` allocation**: Replaced per-call `intArrayOf(0, 0)` with a class-level reusable buffer.
- **`SyphonBridge.publishTexture()` — eliminate per-frame anonymous JNA `Structure` objects**: Replaced with named inner classes `NSSize` / `NSRect` whose instances are created once and mutated in-place. Fields use `Double` (matching `CGFloat` on Apple Silicon LP64 ABI), fixing silent coordinate corruption on ARM64 macOS.
- **`ExternalVideoDiscovery.kt` — cached Spout library & zero-allocation polling**: Cached `SpoutLibrary` JNA bindings across polling cycles and eliminated per-poll string allocations when sender count is 0 or unchanged.
- **`TextureStreamer.kt` / `VideoOutputSettings.kt` — Spout sender name clamping**: Enforced `.take(255)` on Spout sender identifier strings before JNA calls to prevent native C-string buffer overflows.
- **`SettingsPanel` shader location actions — non-blocking async rescan**: All four ISF scan-triggering actions (Add Folder, Rescan Now, Remove, enable/disable toggle) now call `scanLibraryAsync()` instead of `scanLibrary()`. Disk I/O no longer blocks the ImGui render thread.

**Link/audio correctness:**
- **`AbletonLinkEngine.updateClockAnchor()` — capture-and-commit atomicity** (#AUDIT-LINK-01): Now uses a single `timeUs` snapshot for both `getTempo()` and `getBeatAtTime()` queries, ensuring tempo and beat phase are always coherent.

**UI performance:**
- **`ShaderPickerPopup` — `joinToString` per row per frame**: Category string now cached in `ShaderItem.categoriesLabel` at `updateItems()` time — zero allocation during table rendering.
- **`ShaderPickerPopup` — `categories.toList()` defensive copy**: Removed unnecessary copy; the list is only mutated from the same ImGui thread.
- **`PresetListPanel.kt` — zero-allocation search filter cache**: Search query filtering over preset assets previously reallocated `List`, iterators, and lambdas every frame at 60 FPS. Now caches `cachedFiltered` and only re-filters when `query` or the underlying `allPresets` list changes — zero per-frame allocation on the hot path.
- **Startup Asynchrony & ISF Scanning UI Progress Indicator (`Main.kt`, `VisualSourceRegistry.kt`, `ISFLibraryRegistry.kt`, `MenuBar.kt`)**: Decoupled bundled source initialization from directory scanning during startup. Bundled generators and defaults load synchronously on Thread 0 so decks and mandala initialization complete instantly, while recursive directory scanning runs asynchronously in the background. Exposed `isScanning`, `scanProgress`, and `scanCurrentPath` telemetry on `ISFLibraryRegistry`, rendering a non-intrusive status pill in `MenuBar` with live percentage and tooltip diagnostics during background indexing.
- **Comprehensive Session Missing Items Accumulation (`PresetManager.kt`, `MissingItemsPanel.kt`)**: Refactored `resolveRestoredQueue` to return `unresolvedPaths` without prematurely overwriting `sessionState.unresolvedItems`. Unified missing item accumulation across main play queue, background queue, transition filters, deck visual sources, and FX slot filters so earlier missing items are never erased. Enhanced `MissingItemsPanel` to render missing shader/filter diagnostics cleanly while restricting file browser re-linking to missing queue files.

**Serialization & Protocol Safety:**
- **`WebPresetSerializer.kt` — numeric formatting & scientific notation avoidance**: Enhanced `round4` to clamp sub-micro near-zero floats to `0.0f` to ensure standard decimal notation without scientific exponential notation for WebGL2 TV clients.

---

## Version 0.9.1

> [!NOTE]
> **Release 0.9.1** marks the official stable transition from `1.0.0-beta.x` to the `0.9.x` production release line. It bundles all feature-frozen capabilities including Ableton Link beat/phase/tempo synchronization, PipeWire 0.3 Linux live video sharing, ISF v2.0 visual source generator and mixer transition shaders, Spout/Syphon live video ingest, modular post-processing FX slots, multi-touch trackpad performance console, and robust automated 5-platform CI/CD packaging and smoke-testing.

### 🌟 Key Stable Features & Architecture Highlights
- **Authoritative Semantic Versioning & 0.9.x Pipeline**: Transitioned project build, runtime versioning (`AppVersion.kt`), and GitHub Actions release automation (`release.yml`) to authoritative `0.9.x` production releases.
- **Ableton Link & Carabiner Peer Sync**: Multi-backend Ableton Link (`linux-x64`, `windows-x64`, `macos-x64`, `macos-arm64`) and TCP Carabiner synchronization with Phase 1-4 audio-to-link damping and broadcast engines.
- **Interactive Shader Format (ISF v2.0) & Mixxx-Style Management**: Full ISF generator, transition, and effect support with background async directory scanner (`ISFScanner`), file watcher live reload (`ISFFileWatcher`), and path precedence resolution.
- **Cross-Platform Live Video Ingest & Broadcast**: PipeWire 0.3 DMA-BUF / MemFd ingest on Linux, Spout2 on Windows, Syphon on macOS, and live WebSocket broadcasting.
- **Modular Post-Processing & Audio Reactivity**: Dual modular FX slots, ISF multi-pass support, LFO/audio follower min/max bounds conversion, and CapLock multi-touch trackpad performance console.
- **Automated Multi-Platform Verification**: Comprehensive 5-platform CI/CD binary packaging and smoke testing ensuring 100% reliability across Linux, macOS, and Windows.

### Phase 4: Mixxx-Style ISF Library Management, Asynchronous Scanner, File Watcher Live Reload & Preferences Pane (`ISFDirectoryModels.kt`, `ISFDirectoryManager.kt`, `ISFScanner.kt`, `ISFLibraryRegistry.kt`, `ISFFileWatcher.kt`, `SettingsPanel.kt`)
- **Platform-Standard ISF Search Locations**: Pre-populates default search directories for macOS (`/Library/Graphics/ISF/`, `~/Library/Graphics/ISF/`), Windows (`%ProgramData%\ISF\`, `%LOCALAPPDATA%\ISF/`), Linux (`/usr/share/isf/`, `/usr/local/share/isf/`, `$XDG_DATA_HOME/isf/`), and internal application asset bundles.
- **Robust Path Expansion & Variable Resolution**: Automatically expands `~`, Windows `%ENV_VAR%`, and Unix `$ENV_VAR` / `${ENV_VAR}` variables into absolute canonical paths.
- **Directory Lifecycle & Status Tracking (`DirectoryStatus`)**: Real-time evaluation of path accessibility (`Active`, `Missing`, `Unreadable`). Unplugged external SSDs are marked as `Missing` and retained in user configuration without being purged.
- **Persistent JSON Configuration**: Serializes user directory paths and active toggle states into `library/isf_directories.json`.
- **Asynchronous Scanner & Safe Header Parser (`ISFScanner.kt`, `ISFLibraryRegistry.kt`)**: Non-blocking background recursive scanner indexing generators, filters, and transitions with robust exception resilience for malformed or truncated ISF JSON headers.
- **Precedence Collision Resolution**: Deterministic collision handling when unique shader IDs collide, honoring source priority: `Custom` (4) > `UserStandard` (3) > `SystemStandard` (2) > `BuiltIn` (1).
- **Cross-Platform File Watcher & Live Reload (`ISFFileWatcher.kt`)**: Background directory monitoring via Java NIO `WatchService` with a 250ms debounce mechanism preventing compiler errors during external editor saves.
- **Mixxx-Style "Shader Locations" Preferences Pane (`SettingsPanel.kt`)**: Settings UI displaying origin badges, enable/disable checkboxes, drive status indicators, "Add Folder", "Remove Folder" (with built-in path protection), and "Rescan Now" controls.
- **Comprehensive Unit & Integration Test Suite**: Added thorough test coverage in `ISFDirectoryManagerTest.kt`, `ISFLibraryRegistryTest.kt`, and `ISFFileWatcherTest.kt`.

### Phase 3: Carabiner TCP Command Integration & UI State (`CarabinerTcpLinkBackend.kt`, `LinkSyncManager.kt`, `AudioEnginePanel.kt`, `MenuBar.kt`, `CarabinerTcpLinkBackendTest.kt`)
- **Asynchronous Carabiner Outbound Command Queue**: Refactored `CarabinerTcpLinkBackend` to use a lock-free `ConcurrentLinkedQueue<String>`, ensuring network socket writes never block the audio processing or UI rendering threads.
- **Carabiner Protocol Integration & Formatting**: Formatted outbound commands using `Locale.US` for `bpm <val>` tempo updates and timestamped `beat <val> [timeUs] [quantum]` phase alignment.
- **Automatic Socket Reconnection & Recovery**: Isolated all socket I/O to a background daemon thread (`CarabinerTcpClient`) with a 3-second auto-reconnect loop upon socket disconnection or Carabiner daemon restarts.
- **Observable Link UI State**: Exposed `activeBpm` (formatted to 1 decimal place), `confidence` (beat tracking stability metric), and `isTransmitting` (`SyncMode.AUDIO_BROADCAST` active & connected).
- **UI Status Controls & Badges**: Integrated `SyncMode` radio controls, `[TRANSMITTING]` / `[STANDBY]` status indicators, Beat Tracker confidence stability progress bar, and header menu bar status pill in `AudioEnginePanel.kt` and `MenuBar.kt`.
- **Comprehensive Unit Test Suite**: Created `CarabinerTcpLinkBackendTest.kt` with a mock Carabiner server verifying non-blocking command queuing, protocol parsing, auto-reconnection, and transmission state.

### Phase 2: Audio Beat Tracker to Link Signal Conditioning & Damping Bridge (`BeatTrackToLinkDamping.kt`, `LinkSyncManager.kt`, `AppSettings.kt`, `UITheme.kt`, `BeatTrackToLinkDampingTest.kt`)
- **`BeatTrackToLinkDamping` Signal Conditioner**: Created signal conditioner to filter raw audio beat tracking micro-fluctuations before network transmission.
- **Sanity Bounds & Trajectory Smoothing**: Filters raw BPM outside 60–200 BPM, applying a 7-sample rolling median filter to discard onset outliers followed by alpha Exponential Moving Average (EMA) smoothing.
- **Quantization & Hysteresis**: Prevents peer timeline warping by requiring a >= 0.5 BPM divergence sustained for at least 4 consecutive beats before committing outbound tempo changes to Carabiner.
- **Major Phase Error Realignment**: Measures beat onset phase error against Carabiner's timeline clock, only publishing beat realignments when phase error exceeds >= 0.5 beats (half-beat) to eliminate acoustic onset jitter stutter.
- **Settings Persistence & Unit Testing**: Integrated damping parameters into `AppSettings` and `UITheme`, backed by a unit test suite (`BeatTrackToLinkDampingTest.kt`) verifying median/EMA smoothing, hysteresis counters, and phase error thresholding.

### Phase 1: Ableton Link Master & Audio Broadcast Architecture (`SyncMode.kt`, `LinkSyncManager.kt`, `AudioEngine.kt`, `AppSettings.kt`, `UITheme.kt`, `LinkSyncManagerTest.kt`)
- **Tri-State Sync Mode State Machine**: Created `SyncMode` enum (`DISABLED`, `LINK_FOLLOWER`, `AUDIO_BROADCAST`) to cleanly separate follower and broadcast responsibilities.
- **`LinkSyncManager` Orchestration**: Created central thread-safe manager for mode transitions, active coroutine job cancellation to break echo loops, and status telemetry (`isLinked`, `peersCount`, `currentMode`, `activeBpm`).
- **`AudioTempoEventSink` Interface**: Added callback interface with `onTempoCommitted(bpm)` and `onBeatAligned(beatTime, microsecondTimestamp, quantum)` for emitting audio beat tracker tempo and downbeat events in `AUDIO_BROADCAST` mode.
- **Audio Thread Lock-Free Dispatch**: Updated `AudioEngine` to publish audio beat tracker tempo and beat alignment events to `LinkSyncManager` without heap allocations or thread blocking.
- **Performer Gig Guardrail**: Enforced safety rule where app launch always defaults to `SyncMode.DISABLED` (sanitizing any saved `AUDIO_BROADCAST` state) to prevent accidental live network timeline takeovers.
- **Comprehensive Unit Testing**: Added `LinkSyncManagerTest.kt` verifying state transitions, event sink dispatching, thread-safe concurrent toggling, and startup safety sanitization.

### Zero-Copy Linux Video Sharing & Ingest via PipeWire 0.3 (`PipeWireLibrary.kt`, `PipeWireBridge.kt`, `TextureReceiver.kt`, `ExternalVideoDiscovery.kt`, `ExternalVideoSource.kt`, `TextureStreamer.kt`, `SettingsPanel.kt`)
- **Native PipeWire 0.3 JNA Bindings**: Implemented `PipeWireLibrary.kt` to dynamically bind `libpipewire-0.3.so` functions (`pw_init`, `pw_thread_loop_*`, `pw_context_*`, `pw_stream_*`) and SPA video parameters without hard compile-time dependencies.
- **PipeWire Bridge & Stream Lifecycle**: Implemented `PipeWireBridge.kt` managing native thread loop initialization, stream creation, and format negotiation with PipeWire consumers (OBS Studio, Wayland compositors, qpwgraph, WirePlumber).
- **Native Linux Video Ingest (`PipeWireReceiverImpl` & `fetchPipeWireStreams`)**: Created `PipeWireReceiverImpl` in `TextureReceiver.kt` to ingest external live PipeWire video feeds into OpenGL textures, and `fetchPipeWireStreams()` in `ExternalVideoDiscovery.kt` to auto-discover active PipeWire video nodes (`pw-dump` / `pw-cli`).
- **Asynchronous PBO DMA Readback**: Updated `LinuxTextureBridge` in `TextureStreamer.kt` with `PboReadbackPipeline` async GPU-to-CPU buffer transfers, avoiding main-thread OpenGL stalls.
- **GPU DMA-BUF Export & MemFd Fallback**: Automatically exports GPU DMA-BUF buffers when Mesa/EGL drivers are present, with graceful fallback to PipeWire shared memory (`SPA_DATA_MemFd`) and `NullTextureStreamer` when PipeWire is absent.
- **Settings Telemetry & Driver Status**: Added active video driver readout (`PipeWire 0.3 (Linux)`, `Spout2 (Windows)`, `Syphon (macOS)`) and hover tooltips in `SettingsPanel.kt`.

---

## Version 1.0.0-beta.62

> [!NOTE]
> **Release 1.0.0-beta.62** introduces Ableton Link peer-to-peer beat, phase, and tempo synchronization across local networks with a tri-state clock source engine, ISF mixer transition shaders with full fallback and composite preservation, Spout and Syphon live video ingest with dynamic server discovery, and dual modular FX slots with multi-pass ISF and spatial distortion.

### Phase 3: Musical Timing — Ableton Link Integration (`ClockSource.kt`, `AbletonLinkEngine.kt`, `LinkBackend.kt`, `NativeJniLinkBackend.kt`, `CarabinerTcpLinkBackend.kt`, `NativeLibraryLoader.kt`, `MenuBar.kt`, `AudioEnginePanel.kt`, `SettingsPanel.kt`, `AppSettings.kt`, `UITheme.kt`, `AbletonLinkEngineTest.kt`)
- **Tri-State Clock Source Core**: Integrated `ClockSource` enum (`AUDIO_TRACKER` for audio beat tracker FFT onset engine, `ABLETON_LINK` for network peer sync, `MANUAL_TAP` for internal fixed tempo & VJ tap tempo).
- **Multi-Backend Ableton Link Architecture**:
  - Native JNI C++ bridge (`link_jni` embedding `ableton::Link`) for sample-accurate peer-to-peer beat, phase, and tempo sync across `linux-x64`, `windows-x64`, `macos-x64`, and `macos-arm64`.
  - Carabiner TCP socket backend (`CarabinerTcpLinkBackend`) connecting to local Carabiner Link daemon (`127.0.0.1:17000`).
  - Graceful `NoOpLinkBackend` fallback when Link is inactive.
- **Top MenuBar Telemetry & HUD Pill**: Added `LINK [N peers]` status pill, quantum bar phase ring, active driver readout, and clock source dropdown selector (`[AUDIO]`, `[LINK]`, `[MANUAL]`).
- **Audio Engine & Settings Controls**: Added dedicated Ableton Link configuration card in `AudioEnginePanel` with quantum selector (1, 4, 8, 16 beats) and start/stop transport sync support.
- **Settings Persistence & Unit Tests**: Full persistence of clock source and Link configuration in `AppSettings` / `UITheme`, with unit test suite in `AbletonLinkEngineTest.kt`.

### Phase 2.3: ISF Mixer Transitions & Fallback Architecture (`ISFTransitionRegistry.kt`, `ISFFilter.kt`, `Mixer.kt`, `Renderer.kt`, `ShaderPickerPopup.kt`, `MixerMonitorPanel.kt`, `PresetGridPanel.kt`, `PresetModels.kt`, `PresetManager.kt`, `WebPresetSerializer.kt`)
- **Extensible ISF Transition Engine**: Integrated shader-based crossfader transitions accepting `startImage` (Deck A), `endImage` (Deck B), and `progress` ($0.0 \dots 1.0$).
- **Fallback Non-ISF Mixer**: Guaranteed seamless fallback to built-in non-ISF `mixer.frag` blend modes (`ADD`, `SCREEN`, `MULT`, `MAX`, `XFADE`) when `transitionFilter == null`.
- **Composite Chain Preserved**: Transition output is composited in `mixer.frag` with Deck BG (`uTexBG`), channel gain multipliers, master bloom, and master alpha.
- **Shader Picker Integration**: Reused `ShaderPickerPopup` (`PickerType.MIXER_TRANSITION`) for instant fuzzy search, category pill filtering, and transition detaching.
- **Modulatable Transition Parameters**: Transition shader inputs (e.g. wipe direction, softness, glitch intensity) register in the Preset Grid Mix tab for LFO, audio reactivity, and MIDI modulation.
- **Session Serialization & Web Broadcast**: Full persistence of `transitionSlot` in `SessionStateDto` and JSON broadcast serialization for web clients.
- **Bundled Transitions**: Shipped default transition shaders: `linear_crossfade.fs`, `wipe_horizontal.fs`, `wipe_vertical.fs`, `radial_wipe.fs`, `glitch_transition.fs`, `luma_wipe.fs`, and `zoom_fade.fs`.

### Phase 4: Video Processing — Spout, Syphon & PipeWire Input (`TextureReceiver.kt`, `TextureStreamer.kt`, `ExternalVideoDiscovery.kt`, `ExternalVideoSource.kt`, `Renderer.kt`, `VisualSourceRegistry.kt`, `PresetGridTabs.kt`, `PresetModels.kt`, `ExternalVideoSourceTest.kt`, `Main.kt`)
- **Native Live Video Ingest**: Ingest live video feeds from external applications (webcams, OBS, Resolume, TouchDesigner) via Spout2 on Windows (`SpoutReceiverImpl`), Syphon on macOS (`SyphonReceiverImpl`), and PipeWire 0.3 on Linux (`PipeWireReceiverImpl`).
- **Complete Rendering Pipeline Integration**: Integrated `renderExternalVideoSource` in `Renderer.kt`, blitting incoming video textures (`currentTextureId`) directly into deck framebuffers (`rawSource2DFBO` / `rawSourceFBO`) with full downstream 2D/3D transformations, feedback loops, and dual ISF post-processing slots.
- **Dynamic Server Discovery**: Integrated background polling (`ExternalVideoDiscovery`) to automatically detect launched or closed external video servers and PipeWire video streams across the system (`fetchPipeWireStreams`).
- **Native Visual Source Integration & Registry Cleanup**: Added `ExternalVideoSource` to `VisualSourceRegistry` with single-instance guard checks, making external video feeds selectable visual generators within Decks.
- **UI Server Selector**: Implemented a dynamic server combo selector in `PresetGridTabs` for picking live external servers and PipeWire video streams.
- **Preset Serialization & Unit Tests**: Persisted `serverName` selection in `DeckPresetDto` for seamless connection restore on preset load, with full unit test coverage in `ExternalVideoSourceTest.kt` and `PipeWireBridgeTest.kt`.
- **Platform Scope**: Windows (Spout2), macOS (Syphon), and Linux (PipeWire 0.3 via `PipeWireReceiverImpl`) active across all platforms.

### Phase 2.2.2: Multi-Pass ISF Engine, Dual FX Slots & Universal Shader Picker (`ShaderPickerPopup.kt`, `ISFParser.kt`, `ISFFilter.kt`, `Deck.kt`, `Renderer.kt`, `PresetModels.kt`, `PresetGridTabs.kt`, `ISFMultiPassTest.kt`)
- **Dual FX Architecture**: Added a second serialized FX slot (**Slot 2: Spatial / Distortion**) to each Deck pipeline (`Visual Source` $\rightarrow$ `2D/3D Transform` $\rightarrow$ `cleanFBO` $\rightarrow$ `[Slot 1: Color / Degradation]` $\rightarrow$ `[Slot 2: Spatial / Distortion]` $\rightarrow$ `feedback.frag`).
- **Multi-Pass ISF Shader Processing**: Full support for multi-pass ISF shaders (`PASSES` array) with intermediate target FBOs and custom pass dimensions (e.g. `$WIDTH/2.0`, `$HEIGHT/2.0`).
- **Persistent Ping-Pong History Buffers**: Temporal feedback accumulation (`PERSISTENT: true`) using ping-pong FBO pairs without GPU read/write feedback hazards.
- **Universal Searchable Category Shader Picker**: Replaced flat dropdowns with `ShaderPickerPopup`, a zero-allocation modal dialog supporting instant fuzzy search and category filtering for Visual Sources and both FX Slots.
- **Dual FX Preset Serialization**: Full round-trip serialization of both FX slots (`fxSlot1` and `fxSlot2`) in `DeckPresetDto`, maintaining 100% backward compatibility for existing presets.
- **Bundled Multi-Pass & Spatial Filters**: Shipped default filters including `3d_elevation.fs` (unified 3D plane projection across Tri-Axial, Cube Cage, and Hex-Planar modes), `bloom.fs` (multi-pass bloom), `feedback.fs` (full ISF feedback loop with zoom, rotate, kaleidoscope, hue shift, chroma aberration, blur & mode blend), `feedback_trails.fs` (persistent temporal decay), `glitch.fs` (chromatic aberration and scanline dislocation), and `mirror.fs` (coordinate space folding).

---

## Version 1.0.0-beta.60

> [!NOTE]
> **Release 1.0.0-beta.60** introduces Phase 2.2.1 modular post-processing FX Slot 1 with native single-pass ISF filter engine integration across Deck pipelines, hardware dry/wet signal blending via `glBlendColor`, bundled creative filters, FX tab parameter controls, and preset serialization.

### Phase 2.2.1: Single-Pass ISF Filter Engine & Deck Pipeline Integration (`VisualEffect.kt`, `ISFFilter.kt`, `ISFFilterRegistry.kt`, `Deck.kt`, `Renderer.kt`, `PresetModels.kt`, `PresetGridTabs.kt`)
- **Modular FX Slot 1**: Integrated a dedicated post-processing FX slot into each Deck's rendering pipeline.
- **ISF Filter Support**: Native support for single-pass ISF (Interactive Shader Format) image filters with automatic parameter mapping.
- **Hardware Dry/Wet Blending**: Efficient signal blending using `glBlendColor` for minimal GPU overhead.
- **Bundled Filters**: Includes Invert, Hue Shift, Posterize, Luma Key, and Edge Detect filters.
- **Preset Grid Controls**: Added filter selection and parameter modulation controls to the FX tab.
- **Serialization**: Full preset serialization and round-trip support for FX slot configurations.

---

## Version 1.0.0-beta.59

> [!NOTE]
> **Release 1.0.0-beta.59** introduces native, first-class Interactive Shader Format (ISF v2.0) visual source support without requiring companion `meta.json` sidecar files, automatic GLSL 3.30 boilerplate injection, support for standalone `.fs`/`.isf` sources, and dual-format manifest testing.

### First-Class ISF Visual Source Support (`ISFModels.kt`, `ISFParser.kt`, `ISFVisualSource.kt`, `VisualSourceRegistry.kt`, `Renderer.kt`, `VisualSourceManifestTest.kt`, `Source3DModeTest.kt`)
- **First-Class ISF Source Format**: Visual source discovery and manifest verification now support standalone ISF files (`.fs`, `.isf`) and folder-based shaders without requiring an accompanying `meta.json` file.
- **ISF GLSL Preprocessor & Code Synthesis**: Added `ISFParser.buildGLSLFragmentShader()` which automatically injects GLSL 3.30 `#version` directives, fragment output mapping (`gl_FragColor`), normalized coordinates (`isf_FragNormCoord`), standard uniforms (`RENDERSIZE`, `TIME`, `TIMEDELTA`, `FRAMEINDEX`, `DATE`, `PASSINDEX`), and input uniforms into the shader source prior to compilation.
- **Support for Vector & Scalar MIN/MAX Schemas**: Enhanced parameter parsing to accept either scalar or vector array bounds for `point2D` and complex inputs.
- **Dual-Format Test Validation**: Updated `VisualSourceManifestTest` and `Source3DModeTest` to inspect either legacy `meta.json` or embedded ISF headers (`/*{ ... }*/`), allowing new visual sources to be pure ISF shaders.
- **ISF 3D Mode & Feedback Flags**: Added `is3D` and `feedback` metadata support to `ISFHeader` and automatic 3D mode classification based on `Rotate X` and `Rotate Y` parameter detection.
- **Colors Source Parity**: Preserved all 7 parameters (`Style`, `Hue`, `Sat`, `Val`, `Sweep`, `Speed`, `Zoom`) and restored full backwards compatibility.

---

## Version 1.0.0-beta.58

> [!NOTE]
> **Release 1.0.0-beta.58** introduces a multi-endpoint video sharing matrix allowing Decks and Master to be streamed simultaneously over GPU shared memory (Spout2 on Windows, native JNA Objective-C Runtime Syphon on macOS, Linux Texture Bridge) with per-endpoint resolution overrides and scaling modes.

### Multi-Endpoint Video Sharing Matrix (`VideoOutputSettings.kt`, `TextureStreamer.kt`, `SettingsPanel.kt`, `UITheme.kt`, `AppSettings.kt`, `Renderer.kt`, `Main.kt`)
- **Video Output Matrix**: Added configuration UI and pipeline routing for streaming individual Deck outputs (Deck A, Deck B, Deck BG, Deck PV) alongside Master output via Spout (Windows), Syphon (macOS), and Linux texture sharing bridges.
- **Native Syphon Bridge (macOS)**: Replaced legacy JNI-based Syphon wrappers with a modern, high-performance Objective-C Runtime bridge using JNA pointers. Supports Intel and Apple Silicon (ARM64) natively.
- **Native Spout2 Bridge (Windows)**: Integrated zero-copy GPU texture sharing using JNA bindings for `SpoutLibrary.dll`.
- **Independent Resolution & Scaling**: Added per-endpoint resolution overrides (`Sync to Master`, `4K UHD`, `1080p`, `720p`, `540p`) and scaling modes (`Fit`, `Fill`, `Stretch`).
- **GPU Rescaling Pipeline**: Implemented blit shader rescaling pass in `Renderer.kt` and `TextureStreamerManager` to dynamically resize and reformat textures to destination FBOs prior to broadcasting.
- **Settings Persistence**: Serialized multi-stream video output configurations into `lsd-settings.properties` using JSON mapping.

---

## Version 1.0.0-beta.57

> [!NOTE]
> **Release 1.0.0-beta.57** improves Cell Config panel responsiveness with a guaranteed minimum layout width, optimizes numeric input box sizing across modulators and audio engine settings, and introduces 100% default depth ergonomics for Step Sequencer and LFO 2.

### UI Layout & Space Optimization (`UIManager.kt`, `CustomRangeSlider.kt`, `AudioEnginePanel.kt`)
- **Cell Config Minimum Width**: Enforced a minimum width of 450px for the Cell Config panel. The Mixer Monitor now scales down to accommodate this space when necessary, ensuring configuration controls remain accessible even at lower resolutions or with all Preset Grid columns visible.
- **Improved Input Box Efficiency**: Optimized the width of standard numeric input boxes (Depth, Phase, etc.) to 44px (approx. 41.8px at 95% scale).
- **LFO Range Slider Alignment**: Fixed a rendering error where the LFO range slider overlapped the 'Max' numeric input box when randomization was disabled.
- **Proportional Audio Engine Sizing**: Adjusted the Audio Engine settings input boxes to 35.2px to maintain a 20% smaller proportionality relative to the new standard width.

### Sequencer & LFO 2 100% Default Modulation Depth (`CvModulator.kt`, `PresetGridRenderer.kt`, `CellConfigPanel.kt`, `Lfo2Section.kt`)
- **Step Sequencer 100% Depth**: New sequencer modulators now default to 100% (1.0) depth so that step values output 1:1 direct voltage without requiring manual depth adjustments.
- **LFO 2 100% Depth & Auto-Activation**: LFO 2 modulator depth now defaults to 100% (1.0) with middle-click reset to 100%, and automatically ensures full depth upon enabling an AM/PM/ADD modulation mode.

---

## Version 1.0.0-beta.56

> [!NOTE]
> **Release 1.0.0-beta.56** introduces human-readable modulation bounds for LFOs and Audio followers, providing intuitive dual-handled range sliders that replace abstract Depth/Offset math, alongside a streamlined Step Sequencer UI.

### Human-Readable Modulation Bounds (Min/Max) (`CvModulator.kt`, `CustomRangeSlider.kt`, `Lfo1Section.kt`, `AudioModulatorSection.kt`)
- **Min/Max Conversion**: Converted LFO 1 and Audio modulator user controls to explicit Min and Max value bounds.
- **Dual-Handled Sliders**: Replaced separate Depth and DC Offset sliders with a single, intuitive dual-handled range slider.
- **Two-Tier Randomization**: When randomization is enabled, the UI provides two dedicated range sliders to independently define the random drift for the Minimum and Maximum boundaries.
- **Backward Compatibility**: Preserved existing preset math and DTOs by retaining internal Depth/Offset storage with on-the-fly bidirectional conversion.

### UI Cleanup & Ergonomics (`SeqSection.kt`)
- **Sequencer Simplification**: Removed the redundant DC Offset control from the Step Sequencer UI to reduce visual clutter.

---

## Version 1.0.0-beta.55

> [!NOTE]
> **Release 1.0.0-beta.55** focuses on UI stability and visual ergonomics: streamlines tooltip text across the entire interface by removing volatile live numeric values that induced rapid dimension resizing, improves Gradle parallel tooling build performance, and aligns interactive documentation.

### UI Ergonomics & Tooltip Stabilization (`PresetGridRenderer.kt`, `CustomRangeSlider.kt`, `BeatDivisionSlider.kt`, `MenuBar.kt`, `MixerMonitorPanel.kt`, `DeckControlPanel.kt`, `SeqSection.kt`)
- **Static Dimensions & Zero-Resize Hover**:
  - Removed fast-fluctuating live numeric readout lines (e.g. `Live: 8.3 (base 4.0 +4.3)`, live modulated boundary speeds/values, audio callback DSP times, crossfader percentages) from tooltips.
  - Eliminates tooltip window resizing and layout jitter on every audio buffer or LFO phase tick while hovering over sliders, cells, and meters.
  - Parameter tooltips now present stable, high-contrast information: Title, valid Range, Factory Default, Engine Description, User Parameter Notes, and interactive shortcut hints (`Click to configure`, `Middle-click to reset`, `Scroll to adjust`).
- **Tooling Optimization (`gradle.properties`)**:
  - Enabled `org.gradle.tooling.parallel=true` for faster project synchronization and Gradle 9.4+ tooling model building.

## Version 1.0.0-beta.54

> [!NOTE]
> **Release 1.0.0-beta.54** introduces the Inter-App Ecosystem & Interoperability Roadmap, live VJ Tap Tempo engine with phase downbeat quantization, ergonomic tooltip quadrant positioning with zero-pivot frame stabilization and opacity enforcement, and `cvModulatorSlider` callback deduplication across all parameter sections.

### Inter-App Ecosystem & Interoperability Roadmap (`docs/developer/interop_roadmap.md`, `docs/index.md`)
- Published the comprehensive multi-phase architectural roadmap for integrating Liquid LSD with third-party VJ software, media servers, and DAWs (Resolume, MadMapper, TouchDesigner, VDMX, OBS Studio, Ableton Live, Bitwig):
  - **Phase 0 (Foundation & Ergonomics)**:
    - **0.1 (Tooltip Formatting Polish)**: Multi-tier hover layout unification, eliminating visual clutter and standardizing type badges, values, descriptions, and shortcut hints.
    - **0.2 (LFO Min/Max Conversion)**: Human-readable modulation bounds replacing abstract Depth and DC offset controls, paired with dual-ended range sliders and backward-compatible preset math.
  - **Phase 1 (Stage Utility)**: Zero-copy GPU video sharing via Spout (Windows) and Syphon (macOS), providing independent output streams for Deck A, Deck B, Deck BG, Deck PV, and Master composite, featuring per-output resolution scaling and automatic naming conventions (`LiquidLSD-DeckA`, etc.).
  - **Phase 2.1 (Content Library)**: Interactive Shader Format (ISF) parser to import thousands of open-source community visual generators and export Liquid LSD sources to third-party apps.
  - **Phase 2.2 (FX System & Dual FX Slots)**: Migration of post-processing to modular ISF effect chains featuring two dedicated, modulatable FX slots per deck — `[ Slot 1: Color / Degradation ]` (Luma Key, Hue Cycle, Posterize, Invert) and `[ Slot 2: Spatial / Distortion ]` (Feedback Trails, Glitch, Mirror, Edge Warp).
  - **Phase 2.3 (Mixer Transitions)**: Extensible ISF 2-image crossfade and transition shaders for custom Deck A/B blending.
  - **Phase 3 (Musical Timing)**: Ableton Link peer-to-peer beat, tempo, and quantum phase synchronization as a network alternative to BTrack audio onset detection.
  - **Phase 4 (Video Ingest & Processing)**: Spout/Syphon live video input as a selectable, automatable visual source with full preset persistence, 2D/3D geometry transforms, and audio-reactive feedback FX.

### VJ Tap Tempo & Phase Downbeat Synchronization (`TapTempoController.kt`, `AudioEngine.kt`, `BeatTrackerEngine.kt`, `MenuBar.kt`, `Mixer.kt`, `SettingsPanel.kt`)
- **Real-Time Tap Cadence Engine (`TapTempoController.kt`)**:
  - Implements an allocation-free circular buffer averaging the last 8 tap intervals with nanosecond resolution.
  - Automatically resets sequence cadence when tap intervals exceed 2.0 seconds (30 BPM cutoff).
  - Emits a transient visual flash on the BPM readout (300ms decay) and tracks active tap counts (`TAP [N]`).
- **Dual-Mode Audio Engine Integration (`AudioEngine.kt`, `BeatTrackerEngine.kt`)**:
  - **Manual / Locked Mode (`isBpmLocked = true` or Audio Disabled)**: Direct tempo update to `manualBpm` and instant downbeat phase quantization (`round(totalBeats)`), locking visual pulses and the 4-beat bar meter to the musical downbeat on tap.
  - **Live Audio Tracking Mode (`!isBpmLocked`)**: Nudges the beat tracker's candidate tempo, recalculates dynamic programming search center $\tau_0$, and injects a smooth phase nudge into `phaseSlewBuffer`, immediately breaking octave traps (half-time/double-time false locks) without visual jump discontinuities.
- **Mouse & Keyboard Interactions (`MenuBar.kt`, `Main.kt`, `SettingsPanel.kt`, `UITheme.kt`)**:
  - Clicking the `BPM: <val>` readout in the top bar triggers Tap Tempo using an invisible button target, firing immediately on mouse down (`isItemClicked(0)`).
  - While tapping, the BPM readout displays immediate visual confirmation: flashes in bright gold and renders the active tap count (`BPM: [TAP 1]`, `BPM: 128 [2]`).
  - Clicking the `DSP: <val>ms` badge (or 4-beat phase dots) opens the Audio Settings panel. The DSP badge is persistently visible even when audio is disabled (`DSP: OFF`) or inactive (`DSP: --`).
  - Added keyboard trigger support in GLFW key callback (`Main.kt`): pressing `T` (default) or `.` (configurable in Settings under `Tap Tempo Key`) triggers tap tempo when text inputs are not focused.
- **Beat & Flywheel Synchronization (`AudioEngine.kt`, `BeatTrackerEngine.kt`, `CVRegistry.kt`)**:
  - In manual/locked mode, `CVRegistry.alignBeatPhase()` instantly aligns visual pulses and CV oscillators to whole-beat boundaries without monotonic jitter filtering delay.
  - In audio tracking mode, `BeatTrackerEngine.nudgeTempo()` applies a stability lock (`isLocked = true`, `stableAccumulatedSec = stabilityLockDurationSec`) around the tapped BPM to keep the tracker locked to the tap.

### Ergonomic Tooltip Quadrant Positioning, Opacity Enforcement & Zero-Allocation Hover Delay (`TooltipHelper.kt`, UI Panels)
- **Mixxx/Qt-Inspired Quadrant Layout (`TooltipHelper.kt`)**:
  - Replaced Dear ImGui's default bottom-right tooltip placement (`mouse + 16, mouse + 10`) which routinely obscured parameter sliders, values, and adjacent UI controls.
  - Aligns tooltips beneath a fixed $16 \times 22\,\text{px}$ pointer bounding box with a $4\,\text{px}$ gap.
  - **Dynamic Right-Edge Anchoring**: Aligns tooltip left edge with the cursor box left edge by default; automatically flips to anchor its right edge against the cursor box right edge when close to the viewport right border (extending leftward).
  - **Bottom-Edge Overflow Flip**: Flips the tooltip above the cursor box when overflowing the bottom of the viewport/window.
  - **Safety Margins**: Maintains an $8\,\text{px}$ margin from all viewport edges with boundary coordinate clamping.
- **100% Solid Opacity Guarantee (`setNextWindowBgAlpha(1.0f)`)**:
  - Fixed semi-transparent tooltip rendering when hovering over bypassed modulators or inactive buttons.
  - Wrapped tooltip rendering in `ImGui.pushStyleVar(ImGuiStyleVar.Alpha, 1.0f)` and `ImGui.setNextWindowBgAlpha(1.0f)` across all tooltip helpers, insulating tooltips from parent widget alpha inheritance and ensuring crisp, high-contrast legibility.
- **Zero-Allocation Hover Delay Tracker (`TooltipHelper.kt`)**:
  - Implements a non-allocating hover delay tracker ($250\,\text{ms}$ threshold) using spatial item hashing (`(minX shl 16) xor minY xor text.hashCode()`) and frame gap tracking.
  - Eliminates visual flicker and tooltip pop-in during swift cursor sweeps across matrix rows, sliders, and buttons without relying on Dear ImGui 1.88+ flags.
- **Zero Raw `setTooltip` / `beginTooltip` Across Entire Application**:
  - Migrated 100% of tooltips across all UI subsystems to `itemTooltip`, `showTooltip`, and `showCustomTooltip`:
    - `PresetGridRenderer` & `PresetGridPanel`: Value cells, MIDI cells, CV cells, parameter headers, column config kebab menu.
    - `PresetGridTabs`: Left deck tabs, top source selectors, and subtabs.
    - `ModulatorHeaderRow`: Power toggle, dice, operator dropdown, and clear controls.
    - `MixerMonitorPanel` & `OscilloscopeDrawer`: Master monitor, crossfader, fader badges, oscilloscope canvas, timebase selector, and mute controls.
    - `MenuBar`: Menu items, Recording HUD, Web Broadcast HUD, Beat Phase dots, BPM readout, DSP badge, frameless CSD window controls.
    - `SettingsPanel` & `UpdatePromptModal`: All preference sliders, checkboxes, directory pickers, and modals.
    - `LibraryPanel` & `browser/*`: Preset list issue badges, Playlists, Play Queue, Background Queue, and action toolbars.

### `CvModulatorSliderHelpers.kt` — Randomizable Slider Callback Deduplication
- Introduced `cvModulatorSlider(...)` in `ui/CvModulatorSliderHelpers.kt`, a helper that generates the standard `onRandomizableChanged` / `onRandomizeNow` / `onRangeChanged` / `onValueChanged` callback bundle for any `CvModulator` field exposed via `drawCustomRangeSlider`.
- Eliminated ~280 lines of structurally identical boilerplate across `Lfo1Section`, `Lfo2Section`, `AudioModulatorSection`, and `MidiModulatorSection` (from 760+762+403+154 = 2079 total to 578+609+282+94+81 = 1644, a net reduction of ~435 lines including the new helper).
- Beat-subdivision (index-stepping) and Period/Frame (multiplicative halving/doubling) sliders retain inline `onRandomizableChanged` blocks because their expansion logic differs from the standard `±offset` pattern.

### Tooltip Polish — Round 2 & 3: Parameter Tooltip Positioning, Zero-Pivot Stabilization, Border & Text Isolation (`TooltipHelper.kt`, `UIThemeStyler.kt`)

**Root cause of tooltip jumping and flickers**:
- In Dear ImGui, passing non-zero pivot offsets (e.g. `pivotX = 1.0f` or `pivotY = 1.0f`) to `SetNextWindowPos` evaluates `pos -= window->SizeFull * pivot`. On frame 1 of a newly appearing tooltip, `window->SizeFull` is uninitialized `(0, 0)`. Dear ImGui therefore applied a 0-pixel offset on frame 1, placing the window at the cursor instead of shifted by its size, and only shifted it on frame 2 when `SizeFull` was computed.
- In addition, an experimental `pushTextWrapPos` call forced text into a collapsing width loop where `recordCustomSize` recorded the collapsed width, shrinking text down to 1–2 characters wide and forming an unconstrained vertical tower.
- **Fix**: Removed `pushTextWrapPos` completely, and updated `prepareTooltipPos` to convert `(targetX, targetY, pivotX, pivotY)` directly into exact top-left window coordinates: `finalX = targetX - contentWidth * pivotX`, `finalY = targetY - contentHeight * pivotY`, passing `(finalX, finalY)` to `setNextWindowPos` with a zero pivot `(0, 0)`. Dear ImGui receives pre-computed top-left coordinates and never applies uninitialized `SizeFull * pivot` offsets on frame 1.
- **Size Cache Guard**: `recordCustomSize` now ignores degenerate dimensions (`width < 100f || height < 30f`), ensuring the cache only stores valid, rendered tooltip sizes.

**Other improvements**:
- **`ImGuiCol.Border` and `ImGuiCol.Text` Isolation**: Pushes `TooltipHelper.baseTextColor` and `TooltipHelper.baseBorderColor` (dynamically captured per theme in `UIThemeStyler.setupThemeColors()`) inside `pushTooltipStyles()`. Prevents button styles (like `BrowserDeckButtons` colored borders/text) from tinting tooltip windows or frames.
- **8-Slot Circular Size Cache**: Keeps a rolling history of the last 8 custom tooltip dimensions (zero heap allocation), ensuring re-hovering across parameter rows or deck headers is an instant cache hit.
- **Compilation Safety**: Annotated `pushTooltipStyles()` and `popTooltipStyles()` with `@PublishedApi internal` so public inline custom tooltip functions compile cleanly.

---

## Version 1.0.0-beta.53

> [!NOTE]
> **Release 1.0.0-beta.53** introduces a streamlined Library panel layout with swapped Background Queue and Play Queue columns, transport controls clustered into the column headers with dynamic Play/Pause icons, inline queue clearing, and build toolchain modernization including Gradle 9 dependency coordinate notation and JDK 25 native access enablement.

### Library Play Queue Rearrangement & Swapped Column Layout (`LibraryPanel.kt`, `QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`, `docs/user_guide/library.md`)
- **Queue Column Order Swap (`LibraryPanel.kt`)**: Swapped Column 3 and Column 4 in the Library panel so the Background Queue (`LibraryBgQueue`) is presented before the main A/B Play Queue (`LibraryQueue`).
- **Transport Controls Cluster in Header (`QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`)**:
  - Relocated automated cycle toggles (Auto-VJ and Auto-BG) from the second row to the top row header, positioned between the Previous (`<`) and Next (`>`) buttons.
  - Converted the button icon to a standard transport toggle: displays Play (`Icons.PLAY`) when paused, and Pause (`Icons.PAUSE`) when actively cycling presets.
  - Retained standard theme button styling for transport controls and preserved existing tooltips.
- **Inline Controls Row & Unified Button Styling (`QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`)**:
  - Moved the `Clear` button to the second row inline directly after `Export`.
  - Unified the active color scheme across both queues: Shuffle and Repeat buttons highlight with mint-green text and background when active, and revert to standard theme button styling when inactive.

### Build System & Toolchain Warning Cleanups (`build.gradle.kts`, `gradlew`, `gradlew.bat`, `gradle.properties`, `SessionStateTest.kt`)
- **JDK 25 Native Access Enablement (`gradlew`, `gradlew.bat`, `gradle.properties`)**: Configured `--enable-native-access=ALL-UNNAMED` in Gradle wrapper default JVM options and daemon JVM args (`org.gradle.jvmargs`), eliminating the Java 25 `System::load` restricted method warning from `native-platform` on modern JDKs.
- **Gradle 9 Dependency Notation Deprecations (`build.gradle.kts`)**: Converted multi-argument `implementation(...)` and `runtimeOnly(...)` dependency calls for LWJGL and ImGui to standard single-string coordinate notation (`"group:name:version"` and `"group:name:version:classifier"`), resolving all Gradle 9 deprecation warnings.
- **Documentation Task Logging (`build.gradle.kts`)**: Switched `mkdocs` missing fallback notice in `generateDocs` from stdout warning formatting to `logger.info`, keeping standard build task output clean when MkDocs is not installed.
- **Kotlin Smart-Cast Nullability Warnings (`SessionStateTest.kt`)**: Removed redundant safe-call operators (`?.`) on values following `assertNotNull` assertions in `SessionStateTest`, resolving Kotlin 2.3+ compiler warnings.

---

## Version 1.0.0-beta.52

> [!NOTE]
> **Release 1.0.0-beta.52** introduces 1:1 scale normalization across 2D and 3D modes (matching vertical frame heights at Zoom 1.0), true 6-panel default cube displacement for Cube Cage mode, visibility and space-folding restoration for the 24-chamber Tetrahedral Kaleidoscope mode, and restriction of secondary 3D projection passes strictly to flat 2D sources while routing native 3D parameters contextually in the View tab.

### 3D Mode Scale Normalization, Cube Cage Base Offset & Tetrahedral Kaleidoscope Fixes (`tri_planar.vert`, `tetra_kaleido.frag`)
- **1:1 Scale Normalization Across 2D and 3D Modes (`tri_planar.vert`, `tetra_kaleido.frag`)**:
  - Aligned hardware perspective division in `tri_planar.vert` (`clipX`, `clipY` scaled by `cameraDistance = 2.5`) so that at `Zoom = 1.0` and `Rotate = (0, 0, 0)`, the 3D planes fill the vertical viewport frame $[-1, 1]$ identically to 2D flat mode, eliminating the previous scale discrepancy where 3D mode required a Zoom of $\approx 1.6$ to match 2D height.
  - Normalized camera ray FOV in `tetra_kaleido.frag` so that at `Zoom = 1.0` and default `Persp = 0.5`, the central kaleidoscopic facet exactly fills the vertical frame.
- **Cube Cage 6-Panel Base Displacement (`tri_planar.vert`)**:
  - For Mode 2 (`Cube Cage`, slider range $1.5 \dots 2.5$), added a base unit displacement (`baseOffset = 1.0`) along the face normals (`localPos += normal * (1.0 + uSeparation)`). This ensures the 6 planes form a true 3D cube box by default even when `Separation = 0.0`, rather than collapsing into the same 3 central planes as Tri-Axial mode.
- **Tetrahedral Kaleidoscope Space-Folding & Visibility Restoration (`tetra_kaleido.frag`)**:
  - Fixed the iterative Coxeter space-folding loop in `tetra_kaleido.frag` to cleanly reflect camera rays across all 6 reflection planes of the $A_3$ tetrahedral group into the fundamental chamber ($p_x \ge p_y \ge |p_z| \ge 0$).
  - Switched from unnormalized directional coordinates to plane-projected coordinates ($u = p_y / p_x, v = p_z / p_x$), mapping the 2D source seamlessly across the central facet without out-of-bounds clipping.
  - Eliminated the black screen bug caused by an inverted/contradictory sorting loop and an aggressive `borderFade <= 0.001` fragment discard, ensuring smooth roundness disc fade and vibrant kaleidoscopic tiling across all 24 tetrahedral chambers.

### 3D Mode Restriction to 2D Sources & Streamlined 3D Transform Controls (`DynamicVisualSource.kt`, `Deck.kt`, `Renderer.kt`, `PresetGridTabs.kt`, `meta.json`)
- **Exclusive 2D->3D Elevation**: Universal 3D modes (Tri-Axial, Cube Cage, Hex-Planar, and Tetrahedral Kaleidoscope) are now strictly restricted to flat 2D visual sources (`mandala`, `colors`, `dynamic_spiral`, `attractor_feedback`). Native 3D visual sources (`icosahedron`, `icosa-v3`, `hyper_mesh`, `icosa_dodeca`, `chladni`, `gyroid`, `hyper_slice`) bypass secondary 3D projection passes, preventing geometric distortion and raymarching artifacts.
- **Contextual View Tab Streamlining**: For native 3D sources, the `3D Mode` parameter is removed from the View tab. This eliminates duplicate rotation controls (`Rotate X` and `Rotate Y`) and prevents conflicts between deck view parameters and native source parameters (`Control X`, `Control Y`).
- **Canonical Parameter Routing**: Native 3D source transform parameters (`Zoom`, `Rotate X`, `Rotate Y`, `Rotate Z`) displayed in the View tab are addressed via their canonical source paths (`$deckLabel/${activeSource.displayName}/$name`), guaranteeing seamless MIDI mapping, CV modulation, and clipboard operations without ID collisions.
- **Native 3D Tagging & Automatic Detection (`is3D`)**: Tagged all 7 native 3D sources with `"is3D": true` in `meta.json` and added automatic fallback detection in `VisualSourceRegistry` for any sources exposing `Rotate X` and `Rotate Y` parameters.
- **Deck Source Assignment Safety**: Assigning a 3D source to a Deck automatically resets `view3DMode` to `0.0`.

---

## Version 1.0.0-beta.51

> [!NOTE]
> **Release 1.0.0-beta.51** introduces bundled factory presets and playlists with safe first-run library seeding, on-demand factory restore, first-run visual autoload on Deck A, a clean-lined modern application icon, static deck preview monitor borders, and zero-centered bipolar crossfader rendering.

### Bundled Factory Presets, Playlists & Safe First-Run Seeding (`build.gradle.kts`, `FileSystemManager.kt`, `PresetManager.kt`, `MenuBar.kt`, `PresetListPanel.kt`)
- **Version-Controlled Defaults**: Added `defaults/presets/` and `defaults/playlists/` directories tracked in Git. Curated presets and setlists can be created inside the app and synced to repository defaults via `./gradlew syncDefaultsFromLibrary`.
- **Automated Resource Packaging (`build.gradle.kts`)**: Gradle build automatically generates `manifest.txt` indices and bundles default presets and playlists into application classpath resources (`default_presets/`, `default_playlists/`), making them immediately available on clean clones and binary releases.
- **Safe First-Run Seeding**: On first launch, `FileSystemManager.ensureDefaultLibrary()` unpacks bundled presets and playlists into `library/presets` and `library/playlists`, recording a persistent `library/.defaults_installed` marker file.
- **Permanent Deletion Safety**: If a user intentionally deletes a factory preset or playlist from their local library, the initialization marker prevents it from resurrecting on future application launches.
- **First-Run Visual Autoload**: When starting without an existing session, Deck A automatically loads a curated starter visual preset (`3d mandala`) instead of starting on a blank screen, while preserving clean empty starts when `--empty` / `-e` is passed.
- **On-Demand Factory Restore**: Added **"Restore Factory Presets..."** to the **File** menu and an in-browser restore button in `PresetListPanel` when no presets are found, allowing users to safely restore missing factory presets/playlists at any time without overwriting their custom work.

### Mixer Monitor & Performance Console Polish (`MixerMonitorPanel.kt`, `LinuxEvdevTouchBackend.kt`, `scripts/install_desktop.sh`)
- **Zero-Centered Bipolar Master Crossfader**: Crossfader bar line now renders outward from the center detent (0.0), matching standard DJ hardware fader conventions: fills left with Deck A amber color when in Deck A territory (-1.0 to 0.0), and fills right with Deck B cyan color when in Deck B territory (0.0 to +1.0).
- **Streamlined Crossfader Chrome**: Removed redundant duplicate alpha stem HUD from `MixerMonitorPanel`, allowing the fader to align cleanly with the channel strips.
- **Static Deck Preview Borders**: Removed dynamic crossfader-linked brightness and thickness modulation from `DeckControlPanel`. Deck preview monitors now consistently render at full theme saturation and constant 2.0px border thickness regardless of crossfader position.
- **udev Rule Priority & Hotplug Reliability**: Renamed touchpad permission rule to `70-liquidlsd-touchpad.rules` with `TAG+="seat"` and `RUN{builtin}+="uaccess"`, ensuring proper evaluation before systemd-logind seat tagging and dynamic ACL application across kernel input device events.

---

## Version 1.0.0-beta.50

> [!NOTE]
> **Release 1.0.0-beta.50** introduces the **CapsLock Multi-Touch Trackpad Performance Console** (transforming laptop trackpads into a tactile 4-zone SCS.3m virtual mixer console with LIFO finger cut stutters, direct-jump alpha faders, sticky hold, and hardware-level Linux evdev and macOS Cocoa backends), alongside the **Startup Version Checker & GitHub Update Prompt** (non-blocking background release checks, SemVer 2.0.0 precedence engine, interactive update modal, and About dialog).

### CapsLock Multi-Touch Trackpad Performance Console (SCS.3m Virtual Console) (`TouchConsoleController.kt`, `LinuxEvdevTouchBackend.kt`, `MacCocoaTouchBackend.kt`, `MixerMonitorPanel.kt`, `SettingsPanel.kt`)
- **4-Zone Performance Surface**:
  - Turns laptop trackpads into an absolute multi-touch performance console when `CapsLock` is engaged.
  - **Bottom 28%**: Horizontal Crossfader (Deck A $\leftrightarrow$ Deck B, direct jump, cut stutters).
  - **Middle 17%**: Safety Deadzone Buffer (retains active drift under Zone Affinity, rejects new taps).
  - **Top 55%**: Three independent vertical Level/Alpha faders for Deck A, Deck BG, and Deck B ($0.0 \dots 1.0$, direct jump).
- **Independent LIFO Multi-Touch Stacks**:
  - Each zone maintains an independent LIFO touch stack. Tapping with a second finger instantly jumps to that position; releasing snaps back to the underlying anchor finger.
  - Enables machine-gun crossfade cut stutters and video flash/strobe blackout gates.
  - Sticky hold retains fader levels when all fingers are lifted.
  - Bezel clamping ($Y \le 0.48 \to 0.0$, $Y \ge 0.94 \to 1.0$; $X \le 0.05 \to -1.0$, $X \ge 0.95 \to 1.0$, center detent $\pm 0.02 \to 0.0$) ensures comfortable control without hitting physical laptop chassis edges.
- **Native Platform Backends**:
  - **Linux**: Direct evdev reader via JNA `libc`, `O_RDWR` with `EVIOCGRAB` (`0x40044590`) cursor grab, `EVIOCGABS` hardware axis query, MT Protocol B slot cache, POSIX ACL validation using `access(2)` (circumventing JVM `File.canWrite()` ACL blind spots), and absolute hardware axis verification with explicit TrackPoint/pointing-stick filtering.
  - **macOS**: Cocoa `NSTouch` indirect touch events.
  - **Zero-Crash Graceful Permissions**: Non-root `uaccess` systemd udev rule (`/etc/udev/rules.d/70-liquidlsd-touchpad.rules`) via `pkexec`, interactive permission status and Polkit elevation button cleanly located in Settings (`Settings > Window Frame & Chrome`) to prevent shifting the Mixer UI layout, and in-app hot-reload.
  - **Thread-Safety**: Low-latency lock-free event queue drained strictly on Thread 0 once per frame.
- **Visual Feedback HUD**:
  - Real-time glowing cyan contact dots for active fingers and amber dots for anchor fingers directly on the Crossfader slider.
  - Active alpha levels are reflected seamlessly on each individual deck's monitor preview fader.
  - **Zero-Centered Bipolar Crossfader Bar**: Crossfader slider track bar now correctly originates from center (`0.0`), extending leftward tinted with Deck A's color when fading towards Deck A, and rightward tinted with Deck B's color when fading towards Deck B (rather than filling unidirectionally from Deck A).
  - Clean Mode remains 100% clean with zero HUD overlays.

### Startup Version Checker & GitHub Update Prompt (`UpdateChecker.kt`, `SemVer.kt`, `AppVersion.kt`, `UpdatePromptModal.kt`, `AboutModal.kt`, `MenuBar.kt`, `SettingsPanel.kt`)
- **Non-Blocking Background Update Engine (`UpdateChecker.kt`)**:
  - Checks for the latest release on GitHub asynchronously via a daemon thread on application startup without blocking audio callbacks or GLFW/OpenGL rendering.
  - Dual-mode network query: Uses the GitHub REST API (`releases/latest`) with an automatic fallback that inspects HTTP redirect headers (`Location`) from `github.com/.../releases/latest`, bypassing unauthenticated API rate limits.
  - Strict 5-second timeouts with fail-safe error handling so offline or network errors never interrupt application startup.
- **SemVer 2.0.0 Parsing & Precedence (`SemVer.kt`)**:
  - Zero-dependency semantic version parser adhering to SemVer 2.0.0 rules (numeric core segments, release vs pre-release precedence, dot-separated tag sequences e.g. `beta.42` > `beta.41`, and snapshot detection).
- **Interactive Update Prompt Modal (`UpdatePromptModal.kt`)**:
  - Automatically alerts the user when a newer release is published on GitHub.
  - Displays the current version, latest version, and release title.
  - Options: **Download Update** (opens browser directly to the GitHub release page), **Remind Later** (dismisses for the current session), or **Skip Version** (persists `ignoredUpdateVersion` in preferences so the user is not prompted again for that specific release).
- **"About Liquid LSD" Dialog & Help Menu Controls (`AboutModal.kt`, `MenuBar.kt`)**:
  - Added **About Liquid LSD** and **Check for Updates...** to the **Help** menu.
  - The About dialog displays the current runtime version, provides a manual **Check for Updates** button with real-time status feedback, and provides direct links to the GitHub repository and documentation.
- **Startup & Update Preferences (`SettingsPanel.kt`, `AppSettings.kt`, `UITheme.kt`)**:
  - Added "Automatically check for updates on launch" toggle and a manual "Check for Updates Now" action in `Settings > General > Startup & Updates`.

---

## Version 1.0.0-beta.41

> [!NOTE]
> **Release 1.0.0-beta.41** brings a fixed 95% global UI typography scale, dedicated Library preset name scaling, inside-clustered monitor overlays with 4-channel physical console level faders and preview dimming, multi-resolution application icons and FreeDesktop launcher integration with Wayland/X11 app IDs, sticky two-row Library column headers, redesigned single-handle Master Crossfader, minimum 1280×720 window bounds, unified column visibility driven directly by engine subsystems, and hex-planar / tetrahedral 24-chamber kaleidoscope 3D modes.

### Fixed 95% UI Scale & Focused Library Preset Sizing (`UITheme.kt`, `AppSettings.kt`, `SettingsPanel.kt`, `GridMetrics.kt`, `UIManager.kt`)
- **Permanently Fixed 95% Global UI Scale**:
  - Pinned all application typography to exact pixel sizes at 95% scale: Caption 12px, Body 14px, Code 14px, H3 15px, H2 18px, H1 22px, baseSize 14.25px.
  - Eliminated dynamic `(baseSize / 15f)` runtime scaling calculations across 14+ UI panels (`PresetGridPanel`, `AudioEnginePanel`, `CellConfigPanel`, `CustomRangeSlider`, `BeatDivisionSlider`, `Lfo1Section`, `Lfo2Section`, `ModulatorHeaderRow`, `OscilloscopeDrawer`, etc.).
- **Deprecation & Removal of Grid Knob Cell Scale**:
  - Completely removed the non-functional `gridCellRatio` setting and UI slider.
  - Precalculated `GridMetrics` into a singleton `INSTANCE` at 95% scale (`cell = 33.25f`), eliminating per-frame heap allocations during Preset Grid rendering.
- **Dedicated Library Preset Name Sizing**:
  - Introduced `presetNameScalePercent` (80%–120%, default 100%, 10% step) to scale preset names in the Library (`PresetListPanel`), Playlist Editor (`PlaylistEditorPanel`), and Play Queues (`QueueActionsPanel`, `BgQueueActionsPanel`) without altering performance controls or deck headers. 10% steps ensure each step produces a distinct, pixel-aligned font size without glyph bounding box collisions.
  - Added an informational typography hierarchy display in `Settings > Appearance` alongside the new "Preset Name Size" slider.
- **Repurposed Zoom Shortcuts**:
  - Shortcuts `Ctrl + -` and `Ctrl + =` (`Cmd + -` and `Cmd + =` on macOS, with keypad +/- support) now adjust Library preset name scale in 10% increments.

### Clustered Monitor Overlays & 4-Channel Level Faders (`DeckControlPanel.kt`, `MixerMonitorPanel.kt`, `Mixer.kt`, `Renderer.kt`, `mixer.frag`)
- **4-Channel Console Level Faders**:
  - Added non-modulatable 0.0–1.0 channel level multipliers (`levelA`, `levelB`, `levelBG`, `levelPV`, `masterLevel`) to `Mixer`.
  - Level faders act as physical mixer console channel strips: they scale output in `mixer.frag` (`uLevelA`, `uLevelB`, `uLevelBG`, `uMasterLevel`) without interfering with or resetting underlying CV modulators.
  - Console isolation: Channel fader settings are preserved across preset swaps, copies, and patch reloads.
- **Inside-Clustered Monitor Overlays**:
  - **Deck A & Deck BG**: Badges `[A]` and `[BG]` relocated to the top-right corner; die buttons `[🎲]` positioned to the left of the badges; vertical level faders hang directly below the badges.
  - **Deck B & Deck PV**: Badges `[B]` and `[PV]` relocated to the top-left corner; die buttons `[🎲]` positioned to the right of the badges; vertical level faders hang directly below the badges.
  - Central Command Spine: All 4 channel faders and dice are clustered in the middle gutter right below the crossfader, within immediate mouse reach.
  - Overlaid directly on the video previews without shrinking preview width or distorting aspect ratios.
- **Master Output Monitor Overlay**:
  - Added bottom-right overlay with `[M]` Master badge, `[🎲 ALL]` button to its left, and vertical Master Level fader directly above `[M]` extending upward. Leaves top-right free for the `[REC]` tally badge.
- **Interactive Badges & Non-Overlapping Monitor Click Bounds**:
  - Clicking `[A]`, `[B]`, `[BG]`, `[PV]`, or `[M]` badges directly focuses that deck/mixer tab in the Preset Grid.
  - Background monitor drag/focus hitboxes exclude the 60px overlay gutter, preventing accidental tab switching or drag-and-drop actions when operating faders or dice.
- **Channel Preview Dimming**:
  - Live monitor previews for Deck A, Deck B, Deck BG, and Deck PV dim dynamically as their corresponding level fader is reduced below 1.0.

### Application Icons & Window Branding (`Main.kt`, `build.gradle.kts`, `scripts/install_desktop.sh`, `liquid-lsd.desktop`, `web/`, `website/`, `src/main/resources/icons/`)
- **Desktop Window Icons & Compositor Integration (GLFW, X11, Wayland)**:
  - Integrated multi-resolution application icon loading (`16x16`, `32x32`, `48x48`, `64x64`, `128x128`, `256x256`) via `stbi_load_from_memory` and `glfwSetWindowIcon` in `Main.kt`.
  - Added `GLFW_WAYLAND_APP_ID`, `GLFW_X11_CLASS_NAME`, and `GLFW_X11_INSTANCE_NAME` hints to ensure proper window grouping and taskbar/dock icon association under modern Linux compositors (GNOME, KDE, Sway/Hyprland).
  - Implemented automatic local FreeDesktop icon and `.desktop` entry registration (`ensureLinuxDesktopEntry()`), alongside distribution packaging scripts (`scripts/install_desktop.sh` and `build.gradle.kts` dist integration).
  - Automatically applied icons and window classes to both primary desktop and secondary / external monitor preview windows.
- **Web & Documentation Branding**:
  - Wired high-resolution favicon and Apple touch icon assets into `web/index.html` and documentation templates (`website/templates/doc_page.html`, `website/templates/index.html`).

### Library Panel UI Refinements (`LibraryPanel.kt`, `BrowserActionToolbar.kt`, `PresetListPanel.kt`, `PlaylistEditorPanel.kt`, `QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`, `Icons.kt`)
- **Sticky Top Two Rows in Library Columns**:
  - The top two header rows of each of the four Library columns (Presets, Playlists, Queue, BG Queue)—including panel titles, action buttons, search filters, playlist selector combo, and playback/auto-vj controls—remain pinned/sticky at the top when scrolling through lists.
  - The item lists now scroll within dedicated inner child windows (`##presets_scroll`, `##playlist_items_scroll`, `##queue_items_scroll`, `##bg_queue_items_scroll`), while the outer column frames lock scrolling via `NoScrollbar` and `NoScrollWithMouse`.
- **Proportional Action Toolbar Buttons**:
  - Resized the deck load/audition buttons in `BrowserActionToolbar` from an oversized fixed width (80 px) to ~1.5x their height (`btnH * 1.5f`, ~33 px at standard scaling), streamlining horizontal footprint and toolbar centering.
- **Balanced Title Bar Button Height & Padding**:
  - Reduced button height in the Library title bar from ~32 px to ~22 px (`(22f * fontScale)`), creating sleeker, more compact controls.
  - Adjusted title bar frame padding to 6.0 px (`libTitleBarH = 32f`), preserving the ~2.5 px bottom margin while adding sufficient top clearance to prevent button borders from clipping against the horizontal splitter line.
- **Fixed Lock/Unlock Icons**:
  - Corrected the Lucide PUA glyph codepoints for `Icons.LOCK` (`\ue10b`, previously misassigned to `map-pin`) and `Icons.UNLOCK` (`\ue10c`, previously misassigned to `user`), restoring standard padlock icons on the quick audition latch button.

### Mixer Monitor UI Refinement (`MixerMonitorPanel.kt`, `MixerMonitorLayout.kt`)
- **Redesigned Master Crossfader**:
  - Replaced the previous progress-bar style flat fader with the standard single-handle slider styling from `CustomRangeSlider` (3 px track line, 6x16 px handle, hover/drag bounding rect highlight, and dynamic modulated amber dot).
  - Added faint vertical position tick marks across the crossfader track indicating the ends (-1.0, +1.0), midway points (-0.5, +0.5), and middle center (0.0).
  - Placed **[ A ]** and **[ B ]** boxed badges to the left and right of the crossfader, styled identically to the Deck A and Deck B monitor overlays.
  - Interactive badges: clicking [A] snaps crossfade to 100% Deck A (-1.0), and clicking [B] snaps crossfade to 100% Deck B (+1.0). Middle-clicking or scrolling adjusts or centers (0.0) the crossfader.
  - Removed the `"Crossfader"` text label for a cleaner, centered look.
- **Streamlined Master Controls**:
  - Removed the `< Prev` and `Next >` queue trigger buttons.
  - Sized the 5 momentary randomization buttons (`Rand A`, `Rand B`, `Rand BG`, `Rand PV`, `Rand All`) to distribute evenly across full panel width when randomization is enabled.
  - Removed the redundant Fade Speed slider from the Mixer Monitor child window.
  - Updated `MixerMonitorLayoutCalculator` vertical chrome calculations to account for the reduced row count, giving more vertical canvas space to preview monitors.

### Preset Grid UI Layout Tightening (`PresetGridTabs.kt`, `PresetGridPanel.kt`, `PresetGridRenderer.kt`, `BrowserRowMoreButton.kt`)
- **Square Side Tab Buttons**: Made the deck selector buttons (`MIX`, `A`, `B`, `BG`, `PV`) square (`width == height`), significantly reducing horizontal footprint while maintaining comfortable click targets.
- **Tightened Parameter Indentation**: Reduced the parameter label indent from Dear ImGui's default ~21–24 px to 6 px (~1/4 width), gaining horizontal space for parameter names and matching section tab insets.
- **Refined Kebab Button Proportions**:
  - Decreased kebab button width by ~25–30% (from 26 px / 28 px to 19 px / 20 px).
  - Scaled down kebab dot radius and spacing for a more refined, minimal appearance.
- **Unified Border Box & Vertical Scrollbar Alignment**:
  - Aligned the right-hand edge of the preset grid container frame box (`boxMaxX`) to share the exact right-hand edge of the column settings kebab.
  - Sized the preset grid scrolling child window (`##preset_grid_scroll`) to position the vertical scrollbar directly in the narrow vertical column beneath the kebab, eliminating visual gaps and overlaps.
- **Symmetrical Right Border to Panel Edge Padding**:
  - Eliminated extra trailing horizontal margin in `PresetGridPanel.calculateRequiredWidth` and `PresetGridPanel.draw`.
  - Balanced the right padding between the preset grid box border and the panel edge/divider line to match the standard `windowPaddingX` (8 px), creating visual symmetry with the padding between the divider line and Cell Config's content.
- **Global Slim 10 px Scrollbar**:
  - Configured global base `scrollbarSize` to 10.0 px (with 5.0 px pill rounding) in `UIManager.kt`.
  - Applies uniformly across all panels (Preset Grid, Cell Config, and Library), providing a cleaner, more compact visual profile while maintaining dynamic scaling with UI font size preferences.

### Minimum Window Dimensions Raised to 1280 x 720 (`Main.kt`, `WindowFrameController.kt`)
- **Updated Minimum Bounds**: Raised the desktop minimum window dimensions from 800 × 600 (SVGA 4:3) to 1280 × 720 (720p HD 16:9).
- **Layout & Multi-Deck Preservation**: Prevents severe horizontal layout compression and UI clipping across the top title bar controls, preset grid, and audio modulation matrix on compact or resized windows, aligning standard desktop bounds with modern HD DJ/VJ workflows.

### Standardized Title Bar to Workspace Panel Gap (`UIManager.kt`, `WindowLayoutSafetyTest.kt`)
- **Resolved Variable Black Gap**: Identified and eliminated an unintended black gap between the top title/menu bar and the primary workspace panels caused by a legacy minimum height clamp (`.coerceAtLeast(32f)`). Following recent Dear ImGui font metric updates, `ImGui.getFrameHeight()` evaluated below 32px at default scaling, displacing panels downward while the menu bar window remained at frame height.
- **Explicit 1 px Spacing Constant**: Replaced the magic number clamp with a named constant `UIManager.TITLE_BAR_PANEL_GAP = 1.0f`. The layout now cleanly calculates panel starting offset as `titleBarH + TITLE_BAR_PANEL_GAP`, maintaining an exact 1 px visual divider across all display sizes and UI scaling presets without disappearing during font zoom.

### Fix Dear ImGui IDStack Assertion in Cell Config Panel (`CellConfigPanel.kt`, `ValueParamSection.kt`, `ModulatorHeaderRow.kt`)
- **Unconditional `ImGui.endChild()` Invocations**: Moved `ImGui.endChild()` outside `if (ImGui.beginChild(...))` blocks in both `CellConfigPanel.kt` and `ValueParamSection.kt`. Under Dear ImGui contract, `EndChild()` must be called unconditionally for every `BeginChild()` regardless of whether the child is clipped or collapsed. This fixes a crash (`Dear ImGui Assertion Failed: window->IDStack.Size > 1 at popID`) when layout constraints clip or resize the Cell Config scroll area.
- **Symmetric Header Indentation**: Relocated `ImGui.indent(10f)` inside `CellConfigPanel.kt` to mirror `ImGui.unindent(10f)`, removing mismatched indent/unindent calls from `ModulatorHeaderRow.kt` to guarantee proper indent stack balance even upon early return from reset button actions.

### Unified Modulator Engine & Preset Grid Column Visibility (`UITheme.kt`, `SettingsPanel.kt`, `PresetGridPanel.kt`, `CellConfigPanel.kt`, `PresetDependencyAnalyzer.kt`)
- **Single Source of Truth**: Unified engine subsystems (`audioEngineEnabled`, `midiEnabled`, `sequencerEnabled`) with Preset Grid column visibility. A column is visible if and only if its underlying subsystem is active, eliminating contradictory states where a disabled engine's column could be shown or an active engine's column hidden.
- **Preset Grid Kebab as Quick Switchboard (`PresetGridPanel.kt`)**: The header kebab menu (`⋮`) now directly toggles the underlying subsystems (starting/stopping `AudioEngine`, scanning/closing `MidiEngine`, running/halting step sequencer clock) alongside their columns in one click, without opening Settings.
- **Streamlined Settings Categories (`SettingsPanel.kt`)**: Removed the redundant `Settings > Preset Grid` category. Relocated the `Grid Knob Cell Scale` (`gridCellRatio`) slider to `Settings > Appearance` under "Fonts & Sizing".
- **Optimized 10-Bit Dependency Issue Cache (`PresetDependencyAnalyzer.kt`)**: Reduced memoization state space from 8192 to 1024 slots with zero runtime GC allocations per frame.

### Manual BPM Configuration & Persistent Title Bar Display when Audio Engine is Disabled
- **Manual BPM Setting When Audio Engine Disabled (`AudioEnginePanel.kt`, `AudioEngine.kt`)**: When the Audio Engine is disabled via Settings, the panel now displays the Beat Sync & Manual Tempo section with a compact manual BPM slider (40.0–200.0 BPM, default 120.0 BPM), a real-time BPM readout with an internal beat phase flashing dot, and a one-click "Reset to 120.0 BPM" button. Users can freely configure tempos offline without needing live audio hardware.
- **Phase-Continuous Offline Clock Re-Anchoring (`AudioEngine.kt`)**: When adjusting manual BPM while the audio engine is disabled or inactive, `setBpmDirectly` captures the running beat count from `CVRegistry.getSynchronizedTotalBeats()` to re-anchor the beat clock, preventing backward beat counter jumps and maintaining seamless phase continuity across BEAT LFOs and step sequencers.
- **Persistent Title Bar BPM & 4-Beat Meter (`MenuBar.kt`)**: The top title bar now persistently displays both the BPM readout and the 4-beat phase meter dots even when the Audio Engine is disabled or inactive. In manual mode, BPM text is rendered in warm amber with contextual hover tooltips explaining that the audio engine is disabled and the tempo is fixed. Clicking either the BPM readout or the 4-beat meter directly opens the Audio Engine settings panel.

### Hex-Planar (60°) & Tetrahedral 24-Chamber Kaleidoscope 3D Modes
- **Hex-Planar Display Mode (6 Planes @ 60°)**: Added Mode 3 to the universal `View` pipeline, replicating any 2D visual source across the 6 symmetry planes of the tetrahedral Coxeter group ($A_3$: $x = \pm y, y = \pm z, z = \pm x$). All 6 planes pass through $(0, 0, 0)$ at $60^\circ$ angles, sharing the exact same origin and expanding along their normals into a 12-faced rhombic dodecahedral cage when `Separation` is increased.
- **Tetrahedral Kaleidoscope Mode (24-Chamber Space Folding)**: Added Mode 4 to the universal `View` pipeline (`tetra_kaleido.vert`, `tetra_kaleido.frag`), implementing iterative Coxeter reflection folding across simple roots. Virtual camera rays fold 24 times into the tetrahedral fundamental domain, producing seamless mirror reflections across all sector boundaries.
- **Circular Disc Boundaries (`Roundness`)**: Added a modulatable `Roundness` parameter (0.0 = square, 1.0 = circle, default 1.0) with anti-aliased edge feathering. In 3D rotation, intersecting circular discs produce continuous, seamless celestial gyroscopes and armillary spheres, completely eliminating boxy corner sweeping.
- **Background Transparency & Discard Precision**: Non-luminous background fragments are cleanly discarded, ensuring both modes float transparently over the background deck with zero gray shadow artifacts.

### Unified Audio & Transient Modulator System
- **Consolidated Audio Matrix Column**: Merged the separate `AUD` and `TRIG` columns in the Preset Grid into a single, unified `AUD` column (`VAL`, `MIDI`, `LFO`, `SEQ`, `AUD`).
- **Dual Modular Audio Slots**: Each modulatable parameter now supports up to 2 independent audio slots (`Audio 1` and `Audio 2`). Slot 2 stays cleanly collapsed behind an `[ + Enable Audio Slot 2 ]` button until activated.
- **Continuous (RMS) vs Transient (Spectral Flux) Modes**: Modulators seamlessly toggle between continuous amplitude tracking (`audio_amp`, `audio_bass`, `audio_mid`, `audio_high`) and spectral flux transient detection (`audio_flux_amp`, `audio_flux_bass`, `audio_flux_mid`, `audio_flux_high`).
- **4 Selectable Frequency Bands**: Both modes operate over `Full Mix (AMP)`, `Bass (BASS)`, `Mid (MID)`, and `High (HIGH)`.
- **Response Profiles**: Added curated dynamics presets (`Instant / Raw`, `Snap`, `Punchy`, `Smooth Swell`, `Slow Pulse`, `Ambient Drift`, `Custom`) with full Attack/Decay envelope control.
- **Zero-Allocation DSP**: Computed inside the real-time audio callback loop without memory allocations and displayed via zero-latency oscilloscopes in the UI.

### 4-Platform Targeted Distribution & CI Smoke Testing
- **Targeted Platforms**: Distribution ZIP packaging targets the 4 supported architectures: Windows x64, Linux x64, macOS ARM64 (Apple Silicon), and macOS x64 (Intel). Removed `linux-arm64` from build targets due to lack of upstream Linux ARM64 native JNI binaries in `imgui-java`.
- **Automated Smoke-Test Verification**: All 4 target platform distributions are verified natively on GitHub Actions runners before release, ensuring only verified, functional binaries are published.
- **Fixed Release Notes Accumulation**: Resolved an issue where GitHub Releases accumulated and reprinted historical release notes from all previous versions.

### UI Sizing & HiDPI Double-Scale Fix
- **HiDPI Double-Scaling Resolution (`UITheme.kt`, `SettingsPanel.kt`, `UIManager.kt`, `Main.kt`)**: Removed redundant manual `systemDpiScale` calculation from UI sizing formulas. With `imgui-java` 1.86.12+, the ImGui GLFW/GL3 backends handle OS display content scaling automatically in logical pixels. Base UI font size is now directly calculated as `15.0px * (guiScalePercent / 100)`.
- **Streamlined UI Scale Controls**: Simplified Settings panel sizing controls to a single "UI Scale" slider (75%–200%, 5% steps) with updated tooltip clarifying that OS HiDPI scaling is handled automatically.

### Preset Dependency Inspection & Column Kebab Menu
- **Proactive Dependency Analysis (`PresetDependencyAnalyzer.kt`)**: Automatically inspects visual presets and live decks for reliance on disabled subsystems (`MIDI`, `Step Sequencer`, `Randomization`), offline engines (`Audio Engine`), or hidden columns in the Preset Grid.
- **Non-Destructive Alert Badges**: Displays a red `[!]` indicator alongside affected presets in the Library list and active deck monitor headers with rich, explanatory hover tooltips—never hiding presets or blocking playback.
- **Zero-Allocation Issue Evaluation**: Memoizes issue evaluation through an internal 13-bit state cache, preventing garbage collection pause jitter across 60 FPS list rendering.
- **Preset Grid Header Column Kebab (`⋮`)**: Added an inline column configuration menu to the right of the grid headers (`VAL`, `MIDI`, `LFO`, `SEQ`, `AUD`) with live status indicators, instant column visibility toggles, and one-click `[ Turn On Needed Columns ]` / `[ Enable Audio Engine ]` quick actions.

---

## Version 1.0.0-beta.40

> [!NOTE]
> **Release 1.0.0-beta.40** introduces the standalone "Colors" visual source generator, the zero-allocation Beat Tracker (`BeatTrackerEngine`, inspired by BTrack) with complex spectral difference ODF and causal dynamic programming, an overhaul of the Library browser with a unified menu bar action strip, quick audition padlock, and full keyboard navigation (including <kbd>Ctrl+F</kbd>/<kbd>/</kbd> instant search focus and <kbd>Esc</kbd> clear), dynamic on-air deck illumination proportional to the crossfader, modular Cell Config collapsible accordions with LFO advanced parameter dirty dot indicators (`•`), a 4-beat phase meter in the top menu bar, streamlined 3-column layout sizing with locked aspect ends and flexible center panel, 4-step Spacebar library ping-pong cycling (`HIDE` $\rightarrow$ `HALF` $\rightarrow$ `FULL` $\rightarrow$ `HALF` $\rightarrow$ `HIDE`), title bar click-drag library resizing, symmetrical Background Queue controls with modulation routing and dirty state checking, consolidated 2-column Audio Engine settings with zero-lag CV oscilloscopes, and slider drag-isolation fixes.

---

### Key Highlights

#### 0. Native Apple Silicon (macOS ARM64) Support via ImGui 1.86.12 (`build.gradle.kts`, `docs/developer/imgui_upgrade_guide.md`, `DECISIONS.md`)
- **Native Apple Silicon Binaries**: Upgraded `io.github.spair:imgui-java-*` from `1.86.11` to `1.86.12`, delivering Mach-O universal binaries (`x86_64` + `arm64`) for macOS. This resolves native library linkage failures (`UnsatisfiedLinkError`) on Apple Silicon Macs and unblocks native execution on `macos-arm64`.
- **Zero Breaking Changes**: Version 1.86.12 preserves 100% binary and source compatibility with existing UI code, ensuring zero risk of visual or behavioral regressions.
- **Modernization Roadmap**: Documented the full multi-architecture investigation and Phase 2 migration guide for Dear ImGui 1.92.x in `docs/developer/imgui_upgrade_guide.md`.

#### 0.1. Automated 5-Platform Binary Smoke Testing & Selective Release Gating (`Main.kt`, `build.gradle.kts`, `.github/workflows/smoke-test.yml`, `.github/workflows/release.yml`)
- **Headless Diagnostic Smoke Test (`--smoke-test`)**: Added a fast, 5-stage headless self-diagnostic test to the application entry point. Verifies JVM runtime/architecture, tests LWJGL native library linkage, tests Dear ImGui native bindings and context creation/destruction (`ImGui.createContext()`), verifies classpath resource packaging (core shaders and presets), and verifies AudioEngine fallback initialization without requiring a physical monitor or GPU.
- **CLI Flags & Info Dispatch (`Main.kt`)**: Added `--version` / `-v` (prints version, OS, architecture, and JVM runtime details) and `--help` / `-h`.
- **Launcher CLI Argument Forwarding (`build.gradle.kts`)**: Updated generated desktop launchers (`run-linux.sh`, `run-windows.bat`, `run-mac-arm.command`, `run-mac-intel.command`) to forward all command-line arguments directly to the application JAR (`"$@"` on Unix and `%*` on Windows).
- **Parallel 5-Platform CI Matrix (`.github/workflows/smoke-test.yml`)**: Automated native smoke testing on GitHub-hosted runners (`ubuntu-latest`, `ubuntu-24.04-arm`, `macos-latest`, `macos-13`, and `windows-latest`) on pull requests and workflow dispatch.
- **Selective Release Gating (`.github/workflows/release.yml`)**: Release builds run the 5-platform matrix before publishing. Only platform distribution ZIPs that pass automated smoke testing are published to GitHub Releases, preventing broken builds from reaching users while permitting functioning platforms to release even if a single platform experiences a regression.

#### 0.1. Release Packaging, Launcher Permissions, and Library Distribution (`build.gradle.kts`, `VisualSourceRegistry.kt`, `Main.kt`)
- **Executable Permissions on Release Scripts**: Fixed an issue where `run-linux.sh`, `run-mac-arm.command`, `run-mac-intel.command`, and bundled `bin/java` binaries lost executable permissions in GitHub release ZIPs. Updated `build.gradle.kts` to invoke `permissions { unix("755") }` on `FileCopyDetails` in all distribution zip tasks.
- **Library Sources & Presets Bundled in Releases**: Added `library/**` packaging into `packageThumbDrive` and all platform ZIP distributions (`zipWindows`, `zipLinux`, `zipLinuxArm`, `zipMacArm`, `zipMacIntel`), resolving runtime crashes where `VisualSourceRegistry` failed to find `library/sources/mandala`.
- **Self-Healing Bundled Source Extraction**: Configured `tasks.processResources` to bundle default visual sources into the fat JAR under `default_sources/`. `VisualSourceRegistry.loadAll()` now automatically extracts bundled default sources if `library/sources/` is empty or missing `mandala`, ensuring the application self-heals even when executed from a standalone fat JAR.
- **Accurate Error Messaging**: Corrected the startup failure exception message from `presets/sources/mandala` to `library/sources/mandala`.

#### 0.1. Sequencer, Randomization, and MIDI Settings Toggles & Defaults (`AppSettings.kt`, `SettingsPanel.kt`, `UITheme.kt`, `PresetGridPanel.kt`, `CellConfigPanel.kt`, `MenuBar.kt`, `ModulatableParameter.kt`, `Evaluators.kt`, `CVRegistry.kt`, `MidiEngine.kt`, `MidiJackWatchdog.kt`, `Main.kt`, `UIManager.kt`)
- **Step Sequencer Toggle in Settings**: Added an "Enable Step Sequencer" master toggle under Settings (`General` and `Preset Grid`), allowing users to enable or disable step sequencer execution and grid/cell visibility.
- **Default Disabled Behavior**: The Step Sequencer (`sequencerEnabled`), parameter/modulator randomization (`randomizationEnabled`), and MIDI input/mapping (`midiEnabled`) now default to disabled (`false`) for clean, deterministic, and distraction-free startup.
- **MIDI Master Toggle in Settings**: Added an "Enable MIDI" toggle under Settings (`MIDI & Controls`), safely closing hardware devices when disabled and rescanning devices upon activation. "MIDI Map" in the menu bar and grid columns are gated cleanly.
- **Modulation Bypassing**: When disabled, step sequencer and MIDI modulators are safely bypassed during parameter evaluation, and CVRegistry returns neutral 0.0 values.

#### 0.1. Step Sequencer (SEQ) CV Modulation Source (`SeqSection.kt`, `CvModulator.kt`, `Evaluators.kt`, `PresetGridPanel.kt`, `CellConfigPanel.kt`, `OscilloscopeDrawer.kt`, `CvTheme.kt`, `web/evaluator.js`)
- **Deterministic Step Sequencer CV (`seq`)**: Introduced a dedicated step sequencer modulation domain with an Electric Lime theme (`#33F24D`), inserted between LFO and AUDIO across the Preset Grid and Cell Config tabs.
- **8-Wide Precision Step Grid**: Supports configurable pattern lengths of 8 ($1 \times 8$), 16 ($2 \times 8$), and 32 ($4 \times 8$) steps. Features real-time illuminated playhead border tracking, direct numeric typing, and power dial-in via Up/Down arrows (`±0.001`), `Shift` (`±0.01`), `Ctrl+Shift` (`±0.1`), and mouse wheel hover scrubbing.
- **Dynamics & Easing Curves**: Configurable `Step Hold` slider ($0\% \dots 100\%$) for instant stair-step transitions, continuous glide, or glide-and-hold portamento, with selectable `Linear` and `Smooth` cosine S-curve easing ($0.5 - 0.5 \cos(\pi t)$).
- **Multi-Clock Synchronization**: Full timing support for `BEAT` subdivisions (with quick 1-click presets: 1/16, 1/8, 1/4, 1/2, 1, 2, 4 beats), wall-clock `TIME` (seconds), and `FRAME` counts, alongside an instant `Reset to Step 0` realign button.
- **Zero-Allocation Lookahead Oscilloscope**: Seamlessly integrated into `OscilloscopeDrawer` with center-playhead lookahead/lookback waveform display and sub-pixel anti-aliasing.
- **Web Parity & Backward Compatibility**: Fully mirrored in WebGL2 `web/evaluator.js` with synchronized SHA-256 manifest tracking and default-populated domain converters for legacy presets.

#### 0.1. Continuous Constrained Random Morphing (`MorphState.kt`, `Deck.kt`, `Mixer.kt`, `MixerMonitorPanel.kt`)
- **Continuous $0.0 \leftrightarrow 1.0$ Generative Morphing**: Transformed discrete 1-shot randomization triggers (`randDeckA`, `randDeckB`, `randDeckBG`, `randDeckPV`, `randAll`) into continuous morphing controllers. Assigning an LFO or CV source smoothly morphs base values and active modulator properties between two randomized states with zero UI explosion.
- **Selective Randomization Deactivation Gating (`MorphState.kt`)**: Fixed an issue where toggling off randomization on a parameter (`param.randomizeBase = false`) or modulator property while continuous morphing was active (`randDeckA`, `randDeckB`, etc.) failed to stop randomization. `DeckMorphController` now strictly gates base value and modulator field interpolation on their respective `randomize*` flags, immediately freezing non-randomized parameters, syncing state snapshots to active values, and preventing user slider edits from being clobbered during morph cycles.
- **Unidirectional Wrap-Around Morphing (`MorphState.kt`)**: Added seamless support for non-stop, unidirectional forward flow when morph targets are modulated by Sawtooth ramps, `beatPhase`, or phase modulators ($0.0 \to 1.0$). Automatically detects ramp wraps ($1.0 \to 0.0$) and promotes the arrived state ($S_1 \to S_0$) while sampling a fresh destination target into $S_1$, ensuring the value at $v = 0.0$ matches the prior frame with zero jump cut, zero turnaround, and zero pause.
- **Pure Linear Sawtooth & Zero-Hesitation Wrap (`WaveformMath.kt`)**: When LFO asymmetry is set to either extreme (`slope >= 0.999f` for ramp up or `slope <= 0.001f` for ramp down) and `morph = 1.0f`, `calculateAdvancedLFO` now evaluates as an ideal monotonic linear ramp (`phase` or `1.0 - phase`) with instantaneous wrap at the period boundary, completely eliminating reverse fall slopes and peak deceleration. This provides seamless, non-stop continuous rotation when modulating circular and endless parameters (`MeterType.ENDLESS`, angles, hue sweeps) without arc hesitation or backward swing.
- **Flip-Flop Boundary State Machine**: Implemented latching hysteresis (`READY_FOR_ONE` / `READY_FOR_ZERO`) at the $0.01$ and $0.99$ boundaries. Crossing a boundary re-rolls the opposite state, enabling non-repeating generative visual journeys.
- **Zero-Allocation In-Place Lerp & Shortest-Path Angles**: Pre-allocated snapshot buffers and converted runtime modulator fields to mutable vars to eliminate GC allocations during per-frame lerping, with shortest-path modular interpolation for angles and hue rotations.
- **Randomizer Parameter Randomization Lockout (`ModulatableParameter.kt`, `Mixer.kt`, `CustomRangeSlider.kt`, `BeatDivisionSlider.kt`, `ValueParamSection.kt`, `ModulatorHeaderRow.kt`, `PresetGridRenderer.kt`)**: Explicitly disabled randomizing the base value ranges or modulators of the five Mixer randomizer parameters (`Mixer/randDeckA`, `randDeckB`, `randDeckBG`, `randDeckPV`, and `randAll`). Gated `randomizeBase` and `randomizeBaseValue()` to prevent destabilizing recursive control loops, dimmed dice toggles in Cell Config, disabled row context menu randomization, and added a contextual warning tooltip (*"It is forbidden to randomize the randomizer. Chaos would ensue."*) when hovering over the locked dice.

#### 0.1. Mandala Analytical Size Normalization (`Mandala.kt`, `Renderer.kt`, `web/renderer.js`)
- **Sum-of-Lengths Normalization ($R_{\text{target}} = 2.0$)**: Implemented fast, analytical size normalization for the Mandala visual source. Scales arm lengths $L_1 \dots L_4$ by $\text{scale} = R_{\text{target}} / \sum |L_i|$ (with zero-protection for $\sum |L_i| \le 10^{-5}$), guaranteeing that the theoretical maximum reach of the pen exactly touches $R_{\text{target}}$ and fills the screen height ($2.0 \times 0.5 = 1.0$ in NDC).
- **Morphing vs. Breathing**: Prevents visual clipping and extreme shrinkage when arm lengths vary or are modulated by LFOs, shifting dynamics to harmonic petal balance morphing while anchoring the outer bounding circle.
- **Desktop & WebGL2 Parity**: Uniformly applied in desktop OpenGL (`Renderer.kt`) and browser WebGL2 (`web/renderer.js`) pipelines, ensuring identical visual scaling and radial depth shading across platforms.

#### 0.2. Universal 3D Tri-Axial & 2D View Stage (`Deck.kt`, `Renderer.kt`, `PresetGridTabs.kt`, `PresetModels.kt`, `tri_planar.vert`, `tri_planar.frag`, `view2d.frag`)
- **Universal 3D Orthogonal Transformation**: Elevates any 2D visual source (Chladni, Dynamic Spiral, Attractor, Video, etc.) into a 3D rotating structure across intersecting orthogonal planes ($XY$, $YZ$, $ZX$) at $90^\circ$ angles, forming a holographic gyroscope / celestial sphere, or a 6-sided Cube Cage.
- **Universal 2D View Transformation (`view2d.frag`, `rawSource2DFBO`)**: When in standard 2D mode (`3D Mode < 0.5`), universal View parameters `Zoom` and `Rotate Z` (Roll) actively transform the 2D source before entering the feedback loop. Operates at full native widescreen resolution via `rawSource2DFBO` with isotropic aspect-ratio-corrected rotation and transparent border blanking.
- **Contextual View UI Parameter Visibility (`PresetGridTabs.kt`)**: Reordered the View tab to place universal controls at the top (`Zoom`, `Rotate Z`, `3D Mode`). Automatically hides 3D-only controls (`Rotate X`, `Rotate Y`, `3D Persp`, `Depth Dim`, `Separation`, `Blend Mode`) when in 2D mode (`3D Mode < 0.5`), eliminating confusing non-functional sliders while preserving parameter paths and modulators.
- **Camera Proximity Headlight (`Depth Dim`)**: Applies virtual camera-aligned point lighting with inverse-square falloff in view space. Elements closest to the camera stay crisp and brilliant, while elements sweeping into the distance dim smoothly into atmospheric haze.
- **Perspective-Correct Interpolation & Square Plane Aspect**: Rendered 2D sources into a square $1:1$ `rawSourceFBO` (`FBO(height, height)`) to eliminate non-uniform plane stretching in 3D mode, and emitted homogeneous clip coordinates with $w$-buffering in `tri_planar.vert` for hardware perspective-correct texture mapping without affine distortion.
- **Luminance-Derived Transparency & Pedestal Discard (`tri_planar.frag`)**: Empty 2D background space on intersecting 3D planes is rendered 100% transparent via smoothstep luminance gating ($<1.5\%$ noise floor discarded), preventing opaque black planar quads from occluding intersecting geometries or casting gray shadows over background elements.
- **Preset Serialization & Backward Compatibility**: Fully serialized under `viewParameters` in `.lsd` preset files with default fallback to ensure all legacy presets load without interruption.

#### 0.3. Mandala Architecture Unification (`Mandala.kt`, `PresetGridTabs.kt`, `PresetGridPanel.kt`, `PresetModels.kt`, `WebPresetSerializer.kt`, `ValueParamSection.kt`, `CellConfigPanel.kt`)
- **Streamlined Source Parameters & View Tab Cleanup**: Cleaned up Mandala's `meta.json` declaration so generator geometry controls (`Lobes`, `Recipe Select`, `L1`–`L4`, `Thickness`, `Hue Offset`, `Hue Sweep`, `Depth`) populate the `SRC` tab in natural declaration order. Removed legacy hardcoded Mandala transform parameters (`Zoom`, `Rotate Z`, `Rotate Y`, `Rotate X`, `3D Persp`), eliminating duplicate spatial controls in the `View` subtab and delegating all spatial transformation to the universal Deck View pipeline.
- **Streamlined Source Dropdown**: Pruned hardcoded "Mandala" menu entries from `PresetGridTabs.kt` and `PresetGridPanel.kt` in favor of single-loop iteration over `VisualSourceRegistry.availableSources`.
- **Preset Model Simplification & Dynamic Recipe Restoration**: Eliminated `MandalaRecipeDto` and the redundant `recipe` field in `DeckPresetDto`. Presets now serialize and restore `Lobes` and `Recipe Select` as standard modulatable parameters; upon loading, `Mandala.update()` evaluates those parameters and restores the matching Fourier ratio automatically.
- **Hierarchical Parameter Paths**: Removed the legacy custom `Mandala.getParameterPaths()` override; Mandala parameters now follow the universal hierarchical pattern (`Deck A/Mandala/<param>`) alongside all other visual sources.
- **Web TV Broadcast Parity**: Simplified `WebPresetSerializer.serializeDeck` to a single generic loop with a concise extension for Mandala Fourier frequencies (`a`, `b`, `c`, `d`), maintaining 100% backward compatibility with WebGL2 TV clients.
- **Web TV Power Off Switch & Retro CRT Collapse Animation (`web/ui.js`, `web/dsp.js`, `web/renderer.js`, `web/shaders/crt_post.frag`)**: Fixed a bug where the Web TV power switch was a one-way toggle that could not turn the TV off once powered on, and added an authentic 3-phase **CRT Electron Beam Collapse** shutdown animation. Powering down now:
  1. *Vertical Collapse*: Compresses the active visualizer vertically into an intensely bright, overdriven phosphor line across the center.
  2. *Horizontal Shrink*: Pulls the line horizontally inward from both edges, shrinking it into a brilliant pinpoint dot at the center of the tube.
  3. *Phosphor Decay*: Decays the central dot with natural phosphor persistence until it gently fades into total darkness.
  4. Audio & Indicators: Suspends the Web Audio context, cuts the live Icecast stream, flips the physical switch knob up, and dims the station LED.
- **Pristine Web TV Display Presentation (`web/shaders/crt_post.frag`, `web/renderer.js`)**: Streamlined the Web TV post-processing pass to display the live visualizer with maximum fidelity when powered on. Stripped out steady-state distortion artifacts (corner dimming/vignette, interlacing/scanlines, RGB shadow mask grating, chromatic aberration, and barrel warp) while fully preserving the 1.5s CRT warmup expansion and the 3-phase beam collapse shutdown sequence.
- **Independent Web TV Presets & Playlists (`web/presets/`, `web/playlists/`, `web/autopilot.js`)**: Decoupled the Web TV client completely from the desktop application's `library/` folder. Replaced the `web/library` symlink with dedicated, self-contained `web/presets/` and `web/playlists/` directories populated with curated web visualizers (`mandala_flow`, `spiral_drift`, `cosmic_ribbon`, `hyperspace_slice`, `attractor_flow`, `ambient_bg`, `dark_spiral`) and default playlist files (`default.lsdplay`, `default_bg.lsdplay`). Updated `autopilot.js` to resolve relative preset and playlist paths to these web-specific directories by default.

#### 0.4. Renderer Polymorphism & Draw Topology Dispatch (`DynamicVisualSource.kt`, `Mandala.kt`, `HyperMesh.kt`, `Renderer.kt`)
- **Zero Source-Type Knowledge in Renderer**: Completely eliminated `is Mandala` and `is HyperMesh` branching and private helper methods (`renderMandala()`, `renderHyperMesh()`) from `Renderer.kt`. The main rendering pipeline now collapses into a single, unified execution path.
- **Polymorphic `drawTopology()` Dispatch**: Introduced `open fun drawTopology()` on `DynamicVisualSource`, delegating vertex attribute binding and geometry draw calls to each visual source:
  - Default: Renders a fullscreen quad via `Geometry.drawFullscreenQuad()`.
  - `Mandala`: Binds ribbon VAO and draws triangle strips via `glDrawArrays(GL_TRIANGLE_STRIP, 0, (POINTS + 1) * 2)`.
  - `HyperMesh`: Binds 4D polychoron strut and node VAOs and renders indexed triangles via `glDrawElements(GL_TRIANGLES, ...)`.
- **Encapsulated GPU Geometries & Clean Lifecycle**: Moved ribbon VAO/VBO creation and disposal directly into `Mandala.kt` (`initGeometry()`, `dispose()`, and shallow handle sharing in `clone()`), ensuring leak-free and double-free-safe lifecycle tracking.
- **Unified Common Uniforms**: Common frame uniforms (`uAlpha`, `uResolution`, `uTime`, `uAspectRatio`) are now set in a single location for all dynamic sources inside `Renderer.render()`.

#### 0.5. macOS Apple Silicon & Intel Packaging & Launch Reliability (`build.gradle.kts`, `run-mac-arm.command`, `run-mac-intel.command`)
- **Resolved macOS Bundled JRE Resolution**: Fixed an issue where macOS distribution launcher scripts reported *"Bundled JRE not found. Trying system java..."*. Adoptium macOS `.tar.gz` distributions extract using standard Apple bundle hierarchy (`Contents/Home/bin/java`). Launchers (`run-mac-arm.command` and `run-mac-intel.command`) now probe both `jre/macos-<arch>/Contents/Home/bin/java` and flat `jre/macos-<arch>/bin/java` before falling back to system Java.
- **Main OS Thread Execution (`-XstartOnFirstThread`)**: Fixed fatal startup crash (`IllegalStateException: GLFW may only be used on the main thread and that thread must be the first thread in the process`) on macOS Apple Silicon and Intel. Both bundled JRE and system fallback paths in the `.command` scripts, as well as Gradle `JavaExec` tasks when running on macOS, now strictly pass `-XstartOnFirstThread`.
- **JDK 21+ Native Access Warning Suppression**: Added `--enable-native-access=ALL-UNNAMED` to all launchers (Windows, Linux, macOS) and `JavaExec` to eliminate restricted method warnings for LWJGL/Unsafe native callers when running on modern JVMs.
- **macOS Gatekeeper Quarantine Stripping**: Added `xattr -dr com.apple.quarantine jre 2>/dev/null || true` in macOS launcher scripts to ensure bundled JREs downloaded via GitHub zip archives are not blocked by Gatekeeper.
- **Zip Executable Permissions**: Configured Gradle distribution packaging (`zipMacArm`, `zipMacIntel`) to enforce `755` permissions across all binaries in `bin/`, `jspawnhelper`, and `.command` scripts.

#### 1. Unified Title Bar & Custom Window Frame (CSD) (`WindowFrameController.kt`, `MenuBar.kt`, `UITheme.kt`, `SettingsPanel.kt`)

- **Modern Frameless Window & Integrated Top Bar (Option A)**: Integrated the traditional OS title bar into a unified, vertical-space-efficient top bar (~32px) merging brand logo, compact menus (`File`, `Output`, `Help`), live recording/broadcast pills, and telemetry HUD with custom window action buttons (minimize `${Icons.MINUS}`, maximize/restore `${Icons.SQUARE}`/`${Icons.COPY}`, and close `${Icons.X}`).
- **Interactive Window Dragging & Double-Click Maximize**: Clicking and dragging across the middle header bar moves the application window smoothly across displays. Double-clicking any empty region of the top bar toggles between maximized and restored bounds.
- **Perimeter Edge & Corner Resizing**: Implemented dynamic perimeter hit-testing on the 4 borders and 4 corners with GLFW standard cursor switching (`GLFW_HRESIZE_CURSOR`, `GLFW_VRESIZE_CURSOR`) and minimum bounds clamping (`800x600`), enabling fluid resizing on borderless windows.
- **Configurable Native OS Fallback (Option B)**: Added `framelessWindow: Boolean = true` to `AppSettings` (persisted in `lsd-settings.properties`) and a toggle in `SettingsPanel` (`Window Frame & Chrome`). When disabled, Liquid LSD launches with native OS decorations (`GLFW_DECORATED = GLFW_TRUE`) for compatibility with strict tiling window managers (like i3/sway).

#### 2. Performance-Driven UI & Ergonomics Enhancements (`UIManager.kt`, `PresetListPanel.kt`, `DeckControlPanel.kt`, `MenuBar.kt`, `CellConfigPanel.kt`)

- **Horizontal Scroll Wheel Isolation & Layout Stabilization (`UIManager.kt`, `LibraryPanel.kt`, `PresetGridPanel.kt`)**: 
  - Globally disabled `io.mouseWheelH` per frame to prevent unintended horizontal panning across all panels when using two-finger trackpad drag, ThinkPad TrackPoint (nipple) center-button scrolling, or horizontal scroll wheels.
  - Sized Library columns dynamically against `getContentRegionAvailX()` and inner spacing instead of outer window width, eliminating the overflow that caused the 4 columns to shift left and right.
  - Enforced `NoScrollbar` on outer Library and Mixer/Monitor panels and added horizontal scroll resets (`setScrollX(0f)`) across child panels to prevent parameter labels or cards from drifting off-screen.
- **Library & Preset Grid Vertical Kebab More Actions Button (`⋮`) (`Icons.kt`, `BrowserRowMoreButton.kt`, `PresetListPanel.kt`, `PlaylistEditorPanel.kt`, `QueueActionsPanel.kt`, `BgQueueActionsPanel.kt`, `PresetGridRenderer.kt`)**: 
  - Corrected `Icons.MORE_VERTICAL` (`\ue0b7`) and `Icons.MORE_HORIZONTAL` (`\ue0b6`) to match Lucide's TrueType Private Use Area codepoints for true vertical kebab (`⋮`) and horizontal ellipsis, replacing an incorrect mouse pointer arrow glyph.
  - Widened button hit target width to 28px across Library panels and the Preset Grid, enlarged dot size to 3.5px radius with 9.0px vertical spacing, and centered the three vertical dots cleanly with subpixel precision using geometric circle rendering (`ImDrawList.addCircleFilled`), eliminating font advance skew where dots were touching the right border.
  - Implemented seamless popup switching: clicking any kebab button immediately closes any currently open popup and opens the target row's context menu in a single click, suppressing hover tooltips when the menu opens.
  - Sized list row selectables and invisible buttons across the Library and Preset Grid to maintain dedicated hit-testing bounds, ensuring left-clicks and right-clicks on the kebab button reliably trigger context menus on the first click without selectable event stealing or hover flicker.
  - Added the vertical kebab button to parameter rows in the Preset Grid (flush right within the parameter label column), providing left-click discoverability for row actions (Randomize row, Copy/Paste modulations, Reset to default, Clear CVs/MIDI, and Add/Edit Parameter Notes).
- **Instant Search Focus (<kbd>Ctrl+F</kbd> / <kbd>/</kbd>) & Clear (<kbd>Esc</kbd>)**: Pressing <kbd>Ctrl+F</kbd> or <kbd>/</kbd> (when not focused on a text input) automatically opens the Library (if hidden) and focuses the preset search bar with text highlighted. Pressing <kbd>Esc</kbd> while the search box is active clears the filter query and returns focus back to the preset table for seamless keyboard navigation (`1`–`4`, `Q`, `Shift+Q`, `↑`, `↓`).
- **Dynamic HiDPI Scale Detection & Multi-Monitor Adaptation**: Separated UI scaling into dynamic system DPI auto-detection (`systemDpiScale`) and persistent user zoom preference (`guiScalePercent`). Liquid LSD now queries GLFW content scale on every startup and responds dynamically via `glfwSetWindowContentScaleCallback` when dragging windows across displays or changing OS scaling, automatically rebuilding the Dear ImGui font atlas and UI geometry.
- **Dynamic "On-Air" Deck Illumination & Glow**: Decks A and B dynamically scale header, toolbar, and border brightness based on `Mixer.crossfade` position. Active on-air decks render at 100% full saturation with bright glowing borders, while off-air decks smoothly dim to $\sim 35\%$ opacity.
- **Cell Config Modular Accordions & Dirty Indicator (`•`)**: 
  - Converted LFO 2 from an auto-hiding section into an explicit collapsible accordion (`▶ LFO 2 (Modulator)` / `▼ LFO 2`).
  - Wrapped Audio and Trigger multi-band modulators in collapsible headers (`Amplitude`, `Low / Bass`, `Mid`, `High`, `Onset`, `Accent`).
  - Grouped secondary LFO 1 parameters (`Phase Offset`, `Morph`, `Hold`, `Slew`) into an `Advanced Parameters` accordion with an illuminated dirty indicator dot (`•`) whenever any collapsed parameter differs from its default.
  - **Square Wave PWM Duty Cycle & Plateau Hold Ceiling (`Lfo1Section.kt`, `Lfo2Section.kt`, `WaveformMath.kt`, `Evaluators.kt`)**:
    - Fixed Square wave shape preset button setting `Hold` to `0.5` (a 50% trapezoid); selecting Square now sets `Hold` to `0.999` for true sharp vertical transitions.
    - Raised the upper bound for the `Hold` parameter from `0.990` to `0.999` across math evaluators and UI sliders with zero-division protection.
    - Implemented variable Pulse Width Modulation (PWM) for `Waveform.SQUARE` using `slope` (duty cycle from 1% to 99%, default 50%).
    - Dynamically adapts UI labels and quick-presets: when Square wave is selected, "Slew" / "Asymmetry" becomes "Duty Cycle" / "Duty Preset" with 10%, 50%, and 90% pulse buttons.
    - **Expressive Square Wave & Duty Cycle Waveform Icons (`CustomIconButton.kt`, `Lfo1Section.kt`, `Lfo2Section.kt`)**: Added the leading rising edge to the square wave icon so both leading and trailing edges are fully drawn. Added dedicated 10% duty (`WaveShape.SQUARE_10`) and 90% duty (`WaveShape.SQUARE_90`) waveform icons for the duty cycle preset buttons in Cell Config (LFO 1 and LFO 2), visually differentiating narrow 10% pulse, balanced 50% square, and wide 90% pulse states.
  - **Per-Cell Persistent Accordion State & Default Closed Behavior**: Scoped all Cell Config modulator controls to their respective parameter key and CV source ID (`${cell.paramKey}_${cell.cvSourceId}`). Accordion folds in Audio and Trigger multi-band sections as well as LFO 2 now start closed by default (with LFO 1 remaining open and accessible), and opening/closing folds on one grid cell remains isolated and independent from other cells.
  - **Middle-Click Reset, Preset Grid Mute & Hardware Click Latching (`UIManager.kt`, `PresetGridRenderer.kt`, `CustomRangeSlider.kt`, `BeatDivisionSlider.kt`)**: Middle-clicking any modulation cell (MIDI CC, LFO, AUD, TRIG) instantly toggles its bypass/mute state, and middle-clicking parameter rows or value cells resets parameters back to defaults. In Cell Config, middle-clicking on any slider track, text input box, or variable name label instantly resets the parameter to its factory default value with contextual hover tooltips. Added a chained GLFW mouse button callback with a single-frame latching queue in `UIManager` to ensure instantaneous hardware middle-click releases (such as ThinkPad TrackPoint center buttons and Linux/libinput scroll emulation taps) are never dropped during event polling or frame rate dips.
- **Preset Grid Horizontal Column Headers & Dedicated `SRC` Tab Layout**: Converted column titles into horizontal headers (`VAL`, `MIDI`, `LFO`, `AUD`, `TRIG`) sized at `UITheme.FontLevel.BODY`. Separated visual source selection from parameter tab navigation: the visual generator dropdown (`[Source ▾]`) resides in the Preset Grid title bar beside `"Preset Grid"`, while parameter sub-tab navigation is standardized with a dedicated, compact **`SRC`** tab (`[SRC] [FX] [View]`) above the first parameter name with an inset, preventing long visual source names from crowding the section tabs against the CV columns. Left side tabs (`MIX`, `A`, `B`, `BG`, `PV`) align with the second parameter row.
- **Preset Grid & Navigation Typography Enhancements (`PresetGridTabs.kt`, `PresetGridRenderer.kt`, `PresetGridPanel.kt`, `CellConfigPanel.kt`)**: Upgraded typography across the Preset Grid layout to `UITheme.FontLevel.H3` for parameter names, side tab buttons (`MIX`, `A`, `B`, `BG`, `PV`), parameter section tabs (`SRC`, `FX`, `View`), the video source dropdown (`[Source ▾]`), and the panel header rows ("Preset Grid" and "Cell Config" CV tab row). Row heights are preserved while vertical centering and button bounds scale seamlessly with the font.
- **Mixer Parameters & Deck Save Shortcuts (`Mixer.kt`, `PresetGridKeyboard.kt`)**: Exposed `Mixer.mode` (blend mode: ADD, SCREEN, MULT, MAX, XFADE) as a discrete parameter in the `MIX` tab of the Preset Grid with modulation disabled. Added <kbd>Ctrl+S</kbd> / <kbd>Cmd+S</kbd> (and <kbd>Shift+Ctrl+S</kbd> / <kbd>Shift+Cmd+S</kbd> for Save As) keyboard shortcuts when interacting with the Preset Grid to save the active deck.
- **Preset Grid Frame & Separator Zero-Lag Alignment (`PresetGridPanel.kt`, `PresetGridTabs.kt`)**: Refactored the container box outline and vertical column separator lines to draw strictly in a post-table render pass with true current-frame bounds, eliminating the 1-frame latency hazard (`lastBoxBottomY`), hardcoded 300px fallback, and manual offset fudges. Standardized title bar vertical baseline alignment, unified section tab indent constants, and pruned dead color helper overloads.
- **Mixer Master Monitor Click Shortcut (`MixerMonitorPanel.kt`)**: Left-clicking the main output monitor in the Mixer / Monitor panel immediately switches the Preset Grid focus to the Mix tab (`activeTopTab = "Mixer"`), complementing the existing deck monitor click shortcuts (`Deck A`, `Deck B`, `Deck BG`, `Deck PV`).
- **Harmonized 5-Column CV Modulation Palette & Theme Unification (`CvTheme.kt`, `PresetGridRenderer.kt`)**: Redesigned the modulation color scheme for the pruned 5-column layout across `PresetGridPanel`, `CellConfigPanel`, and `AudioEnginePanel` into 5 distinct color wheel quadrants: `VAL` (Mint Cyan), `MIDI` (Bright Orchid Violet), `LFO` (Electric Sky Blue), `AUD` (Warm Amber Gold), and `TRIG` (Hot Coral Rose). Replaced all hardcoded/duplicate color tables with centralized `CvTheme` calls. Round knob meters and sweep arcs dynamically inherit their modulator type color (`VAL` = Mint Cyan, `MIDI` = Orchid, `LFO` = Sky Blue, `AUD` = Amber Gold, `TRIG` = Hot Coral), while muted/bypassed modulators render as an elegant desaturated standby ghost ($30\%$ saturation, $35\%$ alpha) with dimmed track rings.
- **Title Bar & Menu Bar Streamlining (`MenuBar.kt`)**: Consolidated the cluttered top-level menu bar into clean `File`, `Output`, and `Help` menus:
  - Moved `Settings...` into the `File` menu.
  - Grouped all capture and display destinations under `Output` (`Secondary Output Window`, `Record Master Output (REC)`, `Web Broadcast`, and `Export Video (Offline Studio)...`).
  - Replaced persistent recording and broadcast buttons with dynamic, contextual status HUD pills that only appear on the title bar when recording or broadcasting is actively running or connecting/erroring.
  - Moved `Show Tooltips` toggle into the `Help` menu (`Help > Show Tooltips`).
  - Removed redundant top-level `Audio Engine` and `Randomize` buttons, while adding click-to-open audio engine settings directly on the BPM and DSP performance stats.
- **4-Beat Phase Meter in Top Menu Bar**: Added a 4-dot quarter-note beat meter (`[ ● ○ ○ ○ ]`) immediately preceding the `BPM` display in the top Menu Bar, giving instant, zero-clutter confirmation of audio sync and downbeat alignment in sync with the Beat Tracker.
- **Safe Visual Source Switching & Stale Parameter Guard (`DeckPresetController.kt`, `PopupManager.kt`, `CellConfigPanel.kt`)**: Added a user confirmation modal dialog when switching a deck's visual generator if an active preset is loaded or has unsaved edits, preventing accidental preset file overwrites. Automatically clears active preset bindings, resets stale cell selections in `PresetGridState`, updates subtabs, and adds defensive live parameter path resolution in `CellConfigPanel` to eliminate orphaned/detached parameter modulators.

#### 1. Streamlined 3-Column Layout Architecture & Spacebar Library Cycling (`UIManager.kt`, `LibraryPanel.kt`)

- **Locked Aspect-Ratio End Columns**: Sized Column 1 (Preset Grid) dynamically to its active columns and Column 3 (Mixer / Monitor) strictly to its aspect-ratio preview capacity, eliminating wasted horizontal letterboxing and removing manual column splitters.
- **Flexible Middle Column & Library Spanning**: Configured Column 2 (Cell Config) and the docked Library to flexibly absorb all remaining horizontal workspace width across all display resolutions.
- **4-Step Spacebar Library Cycling**: Tapping <kbd>Space</kbd> (when not focused on a text input or search bar) cleanly cycles through `HIDE` $\rightarrow$ `HALF` $\rightarrow$ `FULL` $\rightarrow$ `HALF` $\rightarrow$ `HIDE`.
- **Title Bar Drag-to-Resize & Standardized Window Controls (`LibraryPanel.kt`)**: Replaced the left-hand layout buttons with right-aligned window decorations matching the top title bar: `[-]` (Minimize to bottom dock / Restore) and `[□]` / `[❐]` (Maximize to Full / Restore to Half). Dragging empty space in the Library menu bar vertically resizes the Library height smoothly, with double-click snapping to 50% height.

#### 2. Static Website & Documentation Export Generator (`SiteGenerator.kt`, `build.gradle.kts`, `website/`)

- **Native JVM Static Site & Docs Generator**: Added `./gradlew buildWebsite` (and `./gradlew exportGreenjon`) task to compile the complete Liquid LSD product website, documentation viewer, and offline documentation archive directly into `./greenjon/` for manual FTP deployment to `greenjon.com`.
- **Single Source of Truth**: Sourced documentation dynamically from `docs/` and `RELEASE_NOTES.md`, and version badges/release download links directly from Gradle metadata (`project.version`).
- **Responsive Media & Showcase Layout**: Included responsive video tutorial container slots, interactive screenshot lightbox galleries, and offline ZIP package bundling (`greenjon/docs.zip`).
- **Centralized Media Export & Web Subsystem Documentation**: Added dedicated User Guides and Developer References for disk persistence, real-time MP4 video recording, offline 4K render studio with motion blur, live WebSocket broadcasting, retro CRT TV player controls, and relay server protocols.

#### 2. Standalone "Colors" Visual Source & Mandala Background Extraction (`library/sources/colors`, `Mandala.kt`, `Renderer.kt`)

- **Extracted "Colors" Visual Source**: Packaged solid-color and plasma generation capabilities into a new standalone visual source (`library/sources/colors/`) featuring `Style` (0 = Off, 1 = Solid, 2 = Plasma), `Hue`, `Sat`, `Val`, `Sweep`, `Speed`, and `Zoom` parameters.
- **Mandala Source Simplification**: Removed legacy background parameters (`Bg Style`, `Bg Feedback`, `Bg Hue`, `Bg Sat`, `Bg Val`, `Bg Sweep`, `Bg Speed`, `Bg Zoom`) from Mandala's parameter metadata, shaders, and UI layout.
- **Rendering Pipeline Cleanup (`Renderer.kt`, `Deck.kt`)**: Removed legacy secondary background passes from `renderMandala()` and `renderDeck()`, along with `Deck.getOutputTexture()` branch hacks and the unused `background.frag` resource shader.
- **Uniform Multi-Deck Compositing**: Any deck layer (`Deck A`, `Deck B`, `Deck BG`, or `Deck PV`) can now seamlessly host the `Colors` generator with full modulation and feedback support.

#### 2. Beat Tracker Real-Time Engine & Complex Spectral Difference ODF (`llm.slop.liquidlsd.audio.BeatTrackerEngine`)

- **Beat Tracker & Causal Dynamic Programming Architecture**: Fully integrated a stateful, zero-allocation beat tracking engine (`BeatTrackerEngine`) modeled on BTrack (Adam Stark) and the Dan Ellis causal DP beat tracker.
- **Complex Spectral Difference ODF**: Evaluates a 512-point Radix-2 Cooley-Tukey FFT with pre-computed twiddle factors and 2nd-order phase trajectory prediction to detect pitched notes and percussive transients while suppressing steady tones.
- **Two-State Multi-Band Periodicity Estimation**: State 1 (Acquisition) searches 40–200 BPM across circular history buffers; State 2 (Locked Tracking) constrains search to $\pm 15\%$ around current tempo period with $\pm 2.0$ BPM/beat human tracking inertia and harmonic comb unwrapping.
- **Causal Dynamic Programming Recurrence**: Pre-computed $\log(\tau)$ table (`logTauTable`) evaluates DP recurrence without transcendental `Math.log()` calls on the real-time audio thread.
- **Zero-Allocation Phase & Cosine Queries**: Exposes primitive queries (`getPhase(t)`, `getCosine(t)`, `getPhaseAndCosine(t, out)`, `getPhaseAndCosinePacked(t)`) for continuous visual phase modulation $\cos(2\pi \phi(t))$ with zero object allocations on the render thread.
- **Breakdown Flywheel Tempo Retention ("Dead Reckoning")**: When incoming audio energy drops below analysis thresholds (such as during quiet breakdowns, vocal bridges, or silence), `BeatDetector` and `BeatTrackerEngine` retain the last confirmed tempo without decaying to 120.0 BPM. The phase accumulator continues coasting at the track tempo with zero slew drift and suppressed phase nudges, ensuring beat-synced visuals remain locked across breakdowns and eliminating re-acquisition delay at the drop.
- **Legacy Beat Detection Algorithm & Slider Removal**: Removed obsolete detection modes (`BeatDetectionMode.AUTOCORRELATION`, `ENERGY_DIFFERENCE`, `RESONATOR`) and deprecated sliders (`Analysis Length`, `Energy Threshold`, `PLL Adaptation`, `Resonator Q`) from `AudioEngine` and `AudioEnginePanel`, standardizing the audio subsystem entirely on the Beat Tracker with clean target band selection (`LOW`, `MID`, `HIGH`, `UNFILTERED`) and presets (`High Accuracy`, `Balanced`, `Eco`).
- **Leaky Decay Hysteresis Shock Absorber**: Implemented graceful leaky decay (`dt * 2.0f`) with capped accumulated stability (`1.5 * stabilityLockDurationSec`) in `BeatTrackerEngine`'s tempo lock state machine, preventing periodic 4-second hiccups and frame glitches from dropping lock while allowing quick adaptation on true tempo changes.
- **Decoupled Periodic Autocorrelation**: Decoupled multi-second autocorrelation calculation from the per-block rate to run periodically every 4 blocks (~46 ms, ~21.5 Hz) with physical time-step scaling ($dt_{\text{interval}} = dt \cdot 4$), slashing loop iterations by 75% without compromising tempo lock speed or accuracy, preventing real-time audio buffer underruns (XRUNs).
- **Lock-Free Audio Recording Ring Buffer (`RealtimeRecorder.kt`)**: Replaced `ArrayBlockingQueue` (which used `ReentrantLock` mutexes) with a zero-allocation, wait-free Single-Producer Single-Consumer (`SpscQueue`) bounded ring buffer for live audio block tapping in `pushAudioBlock()`, eliminating lock contention and priority inversion risks on the real-time audio thread.
- **Subnormal / Denormal Float Flushing (`BiquadFilter.kt`)**: Flushes recursive state variables (`z1`, `z2`) to zero when $|\text{state}| < 10^{-15}\text{ f}$, preventing CPU microcode traps and pipeline stalls during trailing audio silence or decaying signal tails.

#### 3. Library Menu Bar Action Strip, Quick Audition Padlock & Keyboard Navigation (`llm.slop.liquidlsd.ui.browser`)

- **Unified Menu Bar Action Strip**: Migrated the preset routing toolbar (`[🔒] [A] [B] [BG] [PV] [Q] [BGQ]`) into the top Library Menu Bar with widened buttons and centered layout.
- **Global 4-Column Preset Selection**: Single-clicking or navigating any item across Preset Library, Playlist Editor, A/B Play Queue, or Background Queue sets a unified global selection and clears other columns.
- **Quick Audition Latch (`[🔒]`) & Smart `PV` Auto-Latch**: Toggling the padlock button arms sticky audition mode and auto-latches to **Deck PV** (Preview) by default. Clicking another deck button (`A`, `B`, `BG`) switches the latch target, while clicking the active deck button unlatches it.
- **Seamless Focus Restoration & Keyboard Hotkeys**: Restores keyboard navigation focus to selected items after clicking routing buttons. Added instant hotkeys `Q` (append to Play Queue) and `Shift+Q` (append to Background Queue) alongside `1`–`4` deck quick-load keys.
- **Column Title Bars & Full-Width Filter Bars**: Added top header title bars across all four columns (`Presets`, `Playlists`, `Queue`, `BG Queue`), allowing search input and playlist dropdowns to span full column width.

#### 4. Symmetrical Background Queue Management & Modulation Parity (`llm.slop.liquidlsd.presets`)

- **Complete Playlist & Queue Parity**: Added BG Queue context menu options ("Play now in BG Queue", "Insert into BG Queue after current", "Add to bottom of BG Queue"), bidirectional routing between queues, and dedicated `.lsdplay` export.
- **Modulation & MIDI Auto-Advance**: Added `Mixer/bgQueuePrev` and `Mixer/bgQueueNext` modulatable parameters with MIDI CC inputs (`Global/bgQueuePrev`, `Global/bgQueueNext`).
- **Robot Icon Queue Toggles**: Replaced text checkboxes with robot toggle buttons (`Icons.BOT` / `Icons.BOT_OFF`) for both A/B Queue (`AUTO-VJ`) and Background Queue (`AUTO-BG`).
- **Deck BG Dirty State Protection**: Symmetrically guards BG Queue auto-advances with `PresetManager.isDeckDirty` respecting `UITheme.autoVjDirtyBehavior`.

#### 5. Consolidated Audio Engine Settings & UI Polish (`llm.slop.liquidlsd.ui`, `llm.slop.liquidlsd.cv`, `llm.slop.liquidlsd.audio`)

- **Decoupled Audio-Rate CV History Pushing**: Directly appends audio RMS and onset signals (`audio_amp`, `audio_bass`, `audio_mid`, `audio_high`, `trigger_onset`, `trigger_accent`) to `CvHistoryBuffer` ring buffers inside `AudioEngine.processAudio()` at the audio block rate (~86–344 Hz). Eagerly caches buffer references on `AudioEngine` to maintain zero-allocation, lock-free JACK callback safety, making audio oscilloscopes immune to UI frame drops, GC pauses, or render-thread hitches.
- **Frame-Delta Beat Clock Extrapolation**: Replaced the static flatline clamp (`safeBeats = current`) in `CVRegistry.getSynchronizedTotalBeats()` with elapsed frame-delta forward extrapolation (`current + frameDtSec * (bpm / 60.0)`), completely eliminating periodic oscilloscope freezes, flatlines, and stutter on `beatSine`, `beatPhase`, and beat-synced LFO modulators.
- **Anchor Block Duration Alignment**: Fixed beat anchor timestamps in `AudioEngine.kt` to reflect `currentTime + blockDurationNs`, perfectly aligning `anchorTimeNs` with `totalBeats` calculated at the end of the processed block.
- **Two-Column Audio Engine Settings Tab**: Consolidated driver selection, JACK auto-reconnect, beat detection settings, interactive dual-headed BPM range slider, input gain, and sound-derived CV oscilloscopes into a balanced 2-column layout in Settings.
- **Zero-Lag Oscilloscope Slicing**: Fixed `CvHistoryBuffer.copyTo()` to display the true latest chronological window without latency delay, and expanded the trace buffer to 400 samples.
- **Hardware Device Caching**: Cached ALSA/JavaSound device introspection in `AudioEngine.kt` to prevent per-frame querying handle leaks and out-of-memory crashes.
- **Full Audio Engine Settings Persistence**: All Audio Engine configurations—including audio backend selection (`AUTO`, `JACK_ONLY`, `JAVASOUND_ONLY`), hardware input device selection, manual BPM lock toggle, manual BPM slider, onset target frequency band (`LOW`, `MID`, `HIGH`, `UNFILTERED`), beat tracker presets, and BPM search range floor/ceiling—are now serialized to `lsd-settings.properties` and restored on startup.
- **Suppressed Watchdog Loop on Startup Failure**: When JACK is unavailable or fails to start at launch, automatic watchdog reconnect attempts are now cleanly suppressed to prevent log noise on systems without an active JACK daemon, while retaining manual reconnection on demand in the Audio Engine panel.
- **Theme High-Contrast Palette**: Refined frame borders and contrast across Boring, Solarized, Lunarized, and Neon themes.
- **Deck PV Standardization**: Replaced all remaining legacy "Deck C" references across codebase, UI, and documentation with "Deck PV" (Preview).

---

### 📜 Full Commit History (v1.0.0-beta.30 → v1.0.0-beta.31)

- `ea3bddd` fix(ui): prevent window dragging on slider click-drag and standardize settings sliders
- `b03064b` Fix Audio Engine oscilloscope display lag, zero-center BeatSine, and expand history window
- `ae82e39` fix(audio,ui): eliminate beat clock hesitation, enforce monotonic sync extrapolation, and refine audio settings layout
- `d5ec95a` feat(audio,ui): add low-signal 120 BPM fallback, tempo stability gating, and theme contrast enhancements
- `1d55d71` fix(audio): cache input hardware devices and prevent OOM crash in AudioEnginePanel
- `6457da1` refactor(deck): remove legacy Deck C compatibility layer and enforce Deck PV across codebase
- `65cd5ff` Replace AUTO-VJ and AUTO-BG checkboxes with robot icon toggle buttons
- `6b41f59` fix(ui): fix ColorTuner z-order, close handling, double scrollbar, and column clipping
- `0058614` ui: consolidate Audio Engine into Settings tab with zero-allocation monitor drawer
- `1bc689f` feat(ui,library): add seamless focus restoration, continuous arrow navigation, and Q/Shift+Q queue hotkeys
- `07e37ac` docs(library): update user guide and release notes for column title bars and button layout
- `458e5bd` feat(ui,browser): add panel title headers and full-width search/dropdown bars across library views
- `92c5903` refactor(ui,presets): unify deck transition guards across all load and new preset pathways
- `b670b1d` fix(presets,ui): resolve false dirty state after preset load and clean up browser toolbar layout
- `0a269a5` feat(ui,browser): center action toolbar in menu bar and enable focus-based keyboard navigation
- `c89f920` feat(ui,browser): add unified library menu bar action strip and quick audition lock
- `c818573` feat(ui,grid): add grid shortcuts, middle-click mute, deck quick-load keys, and shortcuts settings page
- `bb2f7a2` feat(audio,sync): normalize audio CV follow scaling and add desktop-to-web sync tooling

---

## Version 1.0.0-beta.30

> [!NOTE]
> **Release 1.0.0-beta.30** introduces live WebSocket broadcasting from Liquid LSD Desktop, the standalone browser-based WebGL2 visualizer with 10+ shader ports, real-time Web Audio DSP streaming, an interactive retro CRT TV shell with phosphor/scanline post-processing, and a stateless Node.js relay server with 24/7 Autopilot fallback.

---

### Key Highlights

#### 1. Live Web Broadcasting & Desktop WebSocket Broadcaster (`llm.slop.liquidlsd.broadcast`)

- **Zero-Impact Asynchronous Architecture (`BroadcastEngine.kt`)**: Decoupled WebSocket broadcaster running on a dedicated daemon background thread (`BroadcastEngine-IO`), ensuring 0 ms impact on JACK audio processing and GLFW/OpenGL frame rates.
- **Non-Blocking WebSocket Dispatch**: Protected asynchronous transmission using `CompletableFuture` to prevent transmission queue buildup, memory leaks, and `IllegalStateException` on high-latency or slow network connections.
- **Throttled Parameter Delta Streaming**: Dispatches full state snapshots (`state_full`) upon initial handshake or preset switching, and lightweight differential patches (`state_delta`) throttled at a configurable rate (default 25 Hz) during live parameter adjustments. Includes JSON `null` deletion semantics when swapping visual source types.
- **Live Modulation Tracking**: Transmits real-time modulated parameter values (`param.value`) instead of static knobs, reproducing dynamic audio reactivity on remote TV clients.
- **Dedicated Web Broadcast Settings & Menu Bar HUD**: Added "Web Broadcast" category in `SettingsPanel.kt` (relay URL, auth token, auto-connect, rate limits) and a live `[LIVE]` status indicator with one-click broadcast toggle in `MenuBar.kt`.

#### 2. Standalone WebGL2 Core Visualizer & Multi-Shader Parity (`web/`)

- **Zero-Dependency Browser Pipeline**: Complete browser-based WebGL2 / GLSL ES 3.0 port of the core multi-pass rendering pipeline (`Mandala`, `DynamicSpiral`, `feedback.frag`, `mixer.frag`, `blit.frag`).
- **Full Visual Source Parity (10+ Shaders)**: High-performance WebGL GLSL ports for `Mandala` (vert/frag), `DynamicSpiral`, `AttractorFeedback`, `Chladni`, `Gyroid`, `HyperSlice`, `Icosahedron`, `IcosaDodeca`, and `IcosaV3`.
- **Ping-Pong Feedback FBOs**: Implemented `RGBA16F` half-float framebuffer textures with `EXT_color_buffer_float` and automatic fallback to `RGBA8`.
- **Mathematical Geometry Engine (`web/icosahedron_math.js`, `web/evaluator.js`)**: Client-side mathematical evaluation for complex plane math, Du Val stellation planes, and $H_3$/$H_4$ symmetry folding.

#### 3. Retro TV Shell & CRT Post-Processing (`web/tv.css`, `web/ui.js`, `web/shaders/crt_post.frag`)

- **Interactive Retro TV Shell**: Wrapped the browser visualizer in a realistic retro CRT TV bezel with an illuminated LED station indicator (`SPAZ RADIO • CH.1` / `SPAZ RADIO • LIVE`), clickable physical power toggle, and mouse/touch draggable rotary volume dial.
- **CRT Warmup & Cold-Boot Sequence**: Animated high-frequency static snow on cold boot; toggling power initiates a 1.5s raster warmup sequence with expanding green-tinted beam line and phosphor decay flash.
- **Comprehensive CRT Shader Pipeline (`crt_post.frag`)**: Single-pass post-processing shader replacing final blit with barrel distortion curvature, scanlines, 3-pixel RGB phosphor shadow mask triad, corner vignette, chromatic aberration channel splitting, and ambient phosphor persistence.
- **Draggable Rotary Volume Dial & Fullscreen Mode**: Drag up/down on the rotary dial controls audio output volume via Web Audio `GainNode` with a perceptually linear squared response curve ($V^2$). Double-clicking the screen expands the visualizer to borderless fullscreen projection mode.

#### 4. Web Audio DSP & Live Stream Integration (`web/dsp.js`)

- **Live Stream DSP**: Connected `https://radio.spaz.org:8060/radio.ogg` to real-time Web Audio graph via lowpass (bass), bandpass (mid), highpass (high), and broadband RMS analysers.
- **Beat Detection & Phase Tracking**: Implemented dual-average onset detection with IOI history for adaptive BPM calculation and beat-synced LFO signals.
- **Audio-Reactive Uniforms**: Wired live CV channels (`audio_amp`, `audio_bass`, `audio_mid`, `audio_high`, `beatPhase`, `beatSine`, `trigger_onset`) to dynamically modulate Deck A & Deck B shader parameters in standalone web mode.
- **Click-to-Start Gesture UX**: Autoplay policy compliance with single-click unlock overlay and AudioContext auto-resumption.

#### 5. WebSocket Relay Server & 24/7 Autopilot Scheduler (`server/`, `web/autopilot.js`)

- **Stateless WebSocket Relay (`server/server.js`)**: Lightweight Node.js relay server featuring role-based token authentication (`role=broadcast&key=...`), `state_full` payload caching, and fan-out distribution to all active web viewers with zero transcoding latency. Includes `server/lsd_relay` CLI runner.
- **24/7 Autopilot Scheduler (`web/autopilot.js`)**: Autonomous client-side playlist scheduler executing smooth fade-through-black transitions across curated presets when offline.
- **Seamless Live Broadcast Handshake**: Automatically transitions web viewers from the 24/7 Autopilot to the live broadcast when the VJ connects, updating the station LED badge to `SPAZ RADIO • LIVE`.

#### 6. Dynamic Spiral Continuous Phase Tracking & Stability Hotfixes

- **Continuous Dead-Reckoning Integration**: Synchronizes `integratedTime` and `integratedShear` from desktop to WebGL while maintaining local dead-reckoning between updates, eliminating 60fps stutter.
- **WebSocket URL & Encoding Robustness**: Correctly URL-encodes tokens and handles base URLs with fragment identifiers.
- **Safe Fallback for Unknown Sources**: Safely maps unknown visual sources to `"unknown_source"`.

---

### 📜 Full Commit History (v1.0.0-beta.29 → v1.0.0-beta.30)

- `50b047b` fix(broadcast): resolve WebSocket sync, phase tracking, and state serialization issues
- `5eae5c6` feat(broadcast): add live WebSocket broadcasting, web math/evaluator modules, and shader parity
- `ac95831` feat(web): add standalone WebGL2 core visualizer, Web Audio DSP, retro CRT TV shell, and relay server

---

## Version 1.0.0-beta.29

> [!NOTE]
> **Release 1.0.0-beta.29** delivers high-performance live video recording with real-time audio muxing, deterministic time virtualization for offline rendering, hardware encoder prioritization, and a fully resizable settings panel with automatic persistence.

---

### Key Highlights

#### 1. Live Video Recording with Zero-Allocation Audio Muxing

- **Real-Time Audio Tapping (`AudioEngine.kt` & `RealtimeRecorder.kt`)**: Zero-allocation audio tapping directly inside `AudioEngine.processAudio` using a pre-allocated pool of `AudioBlock` instances on the real-time audio thread (Linux/JACK & cross-platform Java Sound).
- **Asynchronous Audio PCM Writer & Lossless Remuxing**: Background worker streams 16-bit PCM WAV audio during recording and losslessly multiplexes it into the final container using FFmpeg (`-c:v copy -c:a aac -b:a 320k -shortest`) upon stopping.
- **Master Preview Tally Overlay**: Pulsing red `REC MM:SS` badge rendered dynamically on the Master preview monitor.
- **Recording Hotkey (`Ctrl+R`) & OS Standard Directory**: Toggle live recording anytime with `Ctrl+R`. Default recording folder automatically resolves to the system Videos directory (`~/Videos/liquid-lsd` or `~/Movies/liquid-lsd`).

#### 2. Deterministic Time Virtualization (`TimeSource.kt`)

- **Centralized Simulation Time Provider**: Replaced non-deterministic OS/GLFW time queries across all shaders (`uTime`), `CVRegistry` evaluators (`AudioFollowerTracker`), `DynamicSpiral`, and `Mixer` with `TimeSource`.
- **Sample-Accurate Audio/Visual Synchronization**: In `OfflineRenderStudio`, `TimeSource.setSimulatedTime(subFrameTimeSec, subFrameDt)` ensures complete deterministic frame-accurate lockstep between audio DSP analysis and visual motion curves regardless of render speed.

#### 3. Hardware Encoder Prioritization with Dynamic Probing

- **GPU Hardware Acceleration**: Automatically probes and prioritizes hardware encoders (`h264_nvenc`, `h264_qsv`) for high-throughput exporting.
- **Seamless Software Fallback**: Validates encoder functionality with 1-frame probe and automatically falls back to `libx264`, `libx265`, or `prores_ks` if GPU hardware is unavailable.

#### 4. PBO Readback & Zero-Allocation Buffer Pipelines

- **Fast DMA Transfers**: Replaced row-by-row CPU vertical flipping with `MemoryUtil.memCopy` block DMA transfers and delegated vertical flip to FFmpeg filter graph (`-vf vflip`).
- **Zero-Allocation Stream Buffer**: Reused persistent class-level 64 KB stream chunk buffers in `FFmpegProcessPipe`, eliminating ~4 MB/s GC heap churn during recording.

#### 5. Offline Render Studio Enhancements (`VideoExportModal.kt`)

- **Integrated File Browser**: Modal file picker (`ImGuiFileBrowser`) for audio tracks, output paths, and preset/setlist snapshots.
- **Match Project Canvas**: Option to match internal project render resolution or standard presets (1080p, 4K, 720p, 9:16 vertical, 1:1 square).
- **Progress Metrics & Error Diagnostics**: Live speed (FPS), elapsed time, ETA, estimated output file size, and multi-line FFmpeg error reporting.

#### 6. Resizable Settings Panel with Automatic Persistence

- **Interactive Sizing**: Enabled free resizing of the Settings modal with minimum bounds and display-clamping constraints.
- **Dynamic Flexible Layout**: Sidebar navigation and content panes stretch seamlessly to fill window dimensions.
- **Auto-Save Dimensions**: Window width and height are preserved across sessions in `lsd-settings.properties`.

---

### 📜 Full Commit History (v1.0.0-beta.28 → v1.0.0-beta.29)

- `45eb36e` feat(export): upgrade live video recording with audio muxing, deterministic time virtualization, and resizable settings
- `88d0760` docs: align architecture, user guide, and developer docs with deck architecture and preset naming
- `bdd3b80` Fix video recording freeze and FFmpeg broken pipe issues

---

## Version 1.0.0-beta.28

> [!NOTE]
> **Release 1.0.0-beta.28** is a major milestone release that includes all features, architectural additions, visual sources, DSP engines, and workflow enhancements developed since **v1.0.0-beta.26** (incorporating all updates from beta 27 and beta 28).

---

### Key Highlights

#### 1. Dedicated Background (BG) Layer & Deck PV (Preview) Pipeline

- **Dedicated Background Deck (`Deck BG`)**: Added a 4th rendering deck `deckBG` rendered beneath the crossfaded Deck A & Deck B composite in GLSL (`mixer.frag`):
  $$\text{Composite} = \text{Blend}(A, B) + \text{BG} \cdot (1.0 - \text{Blend}_{\alpha})$$
  allowing transparent, generative foregrounds to float naturally over dynamic background visuals.
- **Dedicated Preview Deck (`Deck PV`)**: Dedicated preview deck (`Deck PV`) across the entire UI, parameter tree (`Deck PV/...`), and rendering engine for visual auditioning and staging.
- **Expanded Modulatable Parameter Tree**: Added first-class parameter routing for `Deck BG/...`, `Deck PV/...`, `Mixer/randDeckBG`, and `Mixer/randDeckPV`.

#### 2. Symmetrical 2x2 Preview Monitor Matrix

- **Balanced 2x2 Grid Layout**:
  - **Top Row**: `Deck A` (Electric Blue) & `Deck B` (Warm Orange).
  - **Bottom Row**: `Deck BG` (Amber/Gold) & `Deck PV` (Mint Green).
  - Equal aspect ratios and sizes across all four decks with letter overlay badges (`A`, `B`, `BG`, `PV`).
  - Interactive top preset status bars, `Save`, and `Eject` buttons on each monitor.
  - Full drag-and-drop routing and right-click Move/Copy/Swap menus between all 4 decks.
- **Momentary Mixer Controls Bar**: 7 quick action buttons beneath the master crossfader: `< Prev`, `Next >`, `Rand A`, `Rand B`, `Rand BG`, `Rand PV`, `Rand All`.

#### 3. 4-Column Library Layout & Unified Top Action Toolbar

- **4-Column Side-by-Side Library**:
  - **Column 1 (Presets Pool)**: Real-time search and tag filtering across all `.lsd` presets.
  - **Column 2 (Playlist Editor)**: Setlist inspection, drag reordering with mint-green insertion feedback, and instant auto-save.
  - **Column 3 (A/B Play Queue)**: Live Auto-VJ queue with automated crossfading, repeat (`🔁`), and shuffle (`🔀`).
  - **Column 4 (Background Queue)**: Dedicated playlist queue for `Deck BG` featuring automated cycling (`AUTO-BG`) and smooth single-deck dip-to-black fade transitions.
- **Unified Top Action Toolbar (`[A] [B] [BG] [PV] [Q] [BGQ] [+]`)**:
  - Direct routing buttons located cleanly above the Presets and Playlist Editor columns.
  - Removed cluttered inline buttons from individual preset/playlist rows.
  - Mutual selection: Selecting a preset in the Presets column automatically deselects in Playlists (and vice versa).
  - `[+]` button dropdown to quickly initialize a new blank preset on any deck (`[A]`, `[B]`, `[BG]`, or `[PV]`).

#### 4. 4D Polychoron Visual Sources: Hyper-Mesh & Hyper-Slice

- **4D Hyper-Mesh (`hyper_mesh`)**:
  - Real-time GPU-accelerated 4D Polychoron rendering covering the **600-cell** (120 vertices, 720 edges) and **120-cell** (600 vertices, 1,200 edges, dual polytope).
  - Continuous 4D hyper-rotations across the $XW$, $YW$, and $ZW$ planes for inside-out polytope cell inversions and multi-axis tumbling.
  - 4D perspective and conformal stereographic ($S^3 \to \mathbb{R}^3$) projection modes with modulatable focal distance ($d \in [1.05, 5.0]$).
  - Pre-computed Hopf fibration coordinates ($S^3 \to S^2$) per vertex, enabling dynamic harmonic color waves rippling along Hopf tori.
  - Screen-space extruded anti-aliased tube ribbons and billboard joint nodes with zero heap allocation on the render loop ($< 0.3\,\text{ms}$ GPU frametime on Intel Iris Xe).
- **4D Hyper-Slice (`hyper_slice`)**:
  - Real-time raymarched 3D cross-sections ("MRI scan") through 4D 600-cell and 120-cell polychora using $H_4$ Coxeter reflection group symmetry folding (order 14,400).
  - Modulatable `Slice Offset` along the 4D $W$-axis to sweep 3D cutting hyperplanes through 4D solids to witness continuous polyhedral births, morphs, and subdivisions.
  - Full $XW$, $YW$, and $ZW$ 4D hyper-rotations with continuous 600-cell $\leftrightarrow$ 120-cell Wythoff facet normal slerp morphing.
  - Blinn-Phong specular lighting, Fresnel rim reflections, edge crease detection, and translucent crystal interior reveal.

#### 5. Analytic 32-Stellation Du Val Poset Manifold & CSG Visual Sources

- **Icosahedron 32-Stellation (`icosahedron`)**:
  - GPU $k$-th max deduplicating SDF raymarcher extracting the top 6 distinct plane distances across all 60 $H_3$ planes.
  - Continuous 2D morph pad ($uControlX, uControlY$): $Y$-axis slerps the generator vector between Icosahedron and Dodecahedron; $X$-axis continuously extrudes geometry outward through 1st, 2nd, 3rd, and 4th order Kepler-Poinsot star stellations.
  - In-place zero-allocation normal deduplication on the CPU, eliminating GC pauses on the render loop.
- **Icosa-Dodeca ($H_3$ Coxeter Symmetry Folding IFS SDF)**:
  - Mathematically pure $H_3$ Coxeter symmetry folding shader collapsing all 60 polyhedral faces into single base-plane evaluations in the fundamental chamber.
  - Continuous 4-phase cyclic morph slerping along the spherical fundamental triangle arc ($C_3 \leftrightarrow C_5$) through Icosahedron $\to$ Icosidodecahedron $\to$ Dodecahedron $\to$ Great Stellated Dodecahedron $\to$ Great Icosahedron with $C^2$ `smootherstep` pacing.

#### 6. Per-Band Audio Envelope Followers & Dual-Trace Oscilloscope

- **Independent Dynamics Followers**: Independent envelope followers for all 4 audio bands (`audio_amp`, `audio_bass`, `audio_mid`, `audio_high`), allowing punchy transient response on one parameter and long sustained decay swells on another.
- **Musical Dynamics Presets**: `Raw (Instant Jitter)`, `Punchy (Fast)`, `Smooth Swell`, `Slow Pulse`, `Ambient Drift`, and `Custom` (with $0\text{ ms} \dots 500\text{ ms}$ Attack and $10\text{ ms} \dots 3000\text{ ms}$ Decay sliders).
- **Dual-Trace Oscilloscope**: Renders raw incoming audio energy in a ghosted trace ($35\%$ alpha) beneath the solid smoothed follower curve.

#### 7. Multi-Band Autocorrelation Beat Engine & Benchmarking Suite

- **Cross-Spectral Autocorrelation Engine (`BeatDetectionMode.AUTOCORRELATION`)**: Zero-allocation primitive ring buffers on the real-time audio callback thread.
- **Harmonic Comb Unwrapping**: Eliminates half-tempo and double-tempo octave traps by verifying fundamental beat periods.
- **Sub-Block Parabolic Lag Interpolation**: Parabolic curve fitting across correlation peaks achieving floating-point tempo tracking within $\pm 0.1$ BPM.
- **Synthetic Audio Benchmark Suite (`BeatDetectorBenchmarkTest.kt`)**: Automated synthetic audio tests for 120 BPM House, 128 BPM EDM, 140 BPM Dubstep, 100 BPM Hip-Hop, and silent breakdowns.

#### 8. Master Crossfader Manual Takeover & Auto-VJ "Jump the Line" Staging

- **Instant Manual Takeover**: Interacting with the master crossfader via mouse or MIDI CC disarms Auto-VJ and temporarily mutes conflicting crossfade CVs for 1:1 physical control.
- **CV Auto-Centering**: Unmuting any CV modulator on `Mixer/crossfade` automatically centers `crossfade.baseValue` to `0.0`.
- **Standby Deck Staging ("Jump the Line")**: Manually loading a preset into the inactive deck while Auto-VJ is running stages it for the next automated crossfade without overwriting the queue sequence.

#### 9. Sticky Oscilloscope, Cell Muting, GUI Scaling & Engine Polish

- **Sticky Oscilloscope in Cell Config**: Parameter title, CV tab switcher, and live oscilloscope remain pinned at the top while modulator controls scroll independently below.
- **Cell Muting System**: Toggle any CV modulation cell (LFO, Audio, Trigger, MIDI) from sending values to live parameters (`Value`) while keeping the oscilloscope live and animated. Middle-clicking any active or muted cell toggles its mute state.
- **Percentage-Based GUI Scaling (75%–200%)**: Continuous scaling slider in Settings with 5% increments, `Ctrl+-` / `Ctrl+=` hotkeys, and automatic OS content-scale factor detection on launch.
- **Resizable Settings Panel with Automatic Persistence**: Settings modal is now freely resizable with dynamic sidebar and content resizing, bounded by display constraints and automatically saved to `lsd-settings.properties`.
- **Pitch Black Backgrounds**: Enforced solid opaque black OpenGL clear color across GUI mode, clean mode (`f`), and preview monitors.

#### 10. High-Performance Live Video Recording & Deterministic Offline Studio

- **Live Audio Recording & Muxing**: Real-time audio stream capture from `AudioEngine` backed by a zero-allocation pre-allocated block pool on the real-time audio thread. Background worker writes temporary 16-bit PCM WAV audio and losslessly remuxes it with FFmpeg (`-c:v copy -c:a aac -b:a 320k -shortest`) upon stopping. Configurable toggle in Settings.
- **Deterministic Time Virtualization (`TimeSource`)**: Centralized simulation clock eliminating audio/visual desync across all shaders (`uTime`), `CVRegistry` evaluators, `DynamicSpiral`, and `Mixer` during offline rendering.
- **Hardware Encoder Prioritization & Probing**: Probes and prioritizes GPU hardware encoders (`h264_nvenc`, `h264_qsv`) with automatic software fallback (`libx264`, `libx265`, `prores_ks`).
- **Direct Memory Copy & Zero-Allocation Pipelines**: Replaced line-by-line CPU vertical flips with direct `MemoryUtil.memCopy` block transfers and FFmpeg `-vf vflip`. Reused persistent 64KB chunk buffers in `FFmpegProcessPipe`, eliminating 4 MB/s GC heap churn.
- **Live Recording HUD & Settings**: Pulsing red `REC MM:SS` tally badge overlaid on the Master preview monitor, `Ctrl+R` hotkey, and automatic OS standard Videos folder resolution (`~/Videos/liquid-lsd` or `~/Movies/liquid-lsd`).
- **Offline Studio Upgrades**: Integrated `ImGuiFileBrowser` for audio and destination selection, "Match Project Canvas" resolution option, preset/playlist snapshotting, detailed progress & ETA metrics, and multi-line FFmpeg error diagnostics.

---

### 📜 Full Commit History (v1.0.0-beta.26 → v1.0.0-beta.28)

- `ea862c6` Add Background Deck, Deck PV preview, 2x2 monitor matrix, and 4-column library layout
- `159db62` feat(source): add 4D Hyper-Slice raymarched visual source with H4 domain folding
- `b9a19fa` feat(source): add 4D Hyper-Mesh polychoron visual generator (600-cell & 120-cell)
- `4c2e487` fix(icosa-v3): Lock lighting to screen center in camera space
- `d088f80` fix: Prevent icosa-v3 unbounded growth at high Control X values
- `2182751` feat: Upgrade Control X to endless slerp for infinite stellations
- `0f31f62` feat: Add Icosahedron V3 CSG visual source
- `f150640` feat(shaders): implement analytic 32-stellation Du Val poset manifold for icosahedron
- `cea75ef` feat(visuals): add Icosahedron 32-Stellation 2D Du Val poset manifold visual source
- `a6bab1a` feat(modulation): add per-modulator audio envelope followers, UI sections, and dual-trace oscilloscope
- `304ba02` feat(icosa_dodeca): add geometric Wythoff vertex truncation and edge cantellation to Support H
- `06dc5d2` feat(shaders): implement continuous stellation plane tilting for icosa_dodeca
- `f8f6aaf` docs: document H3 Coxeter IFS engine and polyhedral morphs for icosa_dodeca
- `b679aac` fix(ui): enforce solid black background on all 4 preview monitor screens
- `e14ab61` feat(shaders): add smootherstep C2 morph transitions, cross-faded symmetry sectors, and raymarch optimizations for icosa_dodeca
- `1e9565d` feat(shaders): unify icosa_dodeca into continuous 4-stage cyclic morph and add finite cone bounds
- `56e99d7` feat(shaders): improve icosa_dodeca stellation cones, symmetry sectors, and raymarch stepping
- `60ae86c` docs: update release notes and documentation for v1.0.0-beta.27
- `fc1ad3f` Remove GPU-heavy visual sources (clifford_torus, kifs, mandelbox, pseudo_kleinian, mandelbulb)
- `2a53f99` feat(library): add Delete key shortcut, permanent deletion warning, and reference cleanup to playqueue and playlist
- `bc8a5b8` refactor(ui): extract BrowserDeckButtons helper and simplify preset grid UI buttons
- `59bcbb0` feat(library): consolidate library browser and playlist editor with unified subtabs and asset actions
- `193e9b9` feat(presets): integrate manual deck preset loading with Auto-VJ and PlayQueue line-jumping
- `7e819dd` Add Master Mixer momentary controls for playlist navigation and randomization
- `242c426` feat(mixer): improve crossfader manual takeover, CV modulation, and Auto-VJ transition behavior
- `476610d` chore(logging): set default log level to warn
- `3fe8258` feat(ui): make oscilloscope sticky at top of Cell Config panel with scrollable modulators
- `835eb7d` fix(ui): increase analytical step resolution on LFO oscilloscope to eliminate pixelation
- `7c5c7b6` feat(ui): improve LFO oscilloscope rendering, BPM-aware timebase, and seam alignment
- `dcb6243` refactor(ui): place modulator titles on top row above controls in cell config
- `2537cad` refactor(ui): refine LFO section layout and preserve modulator bypass state on depth changes
- `d835368` fix(ui): percentage-based GUI scaling, font atlas GC stability, and window resize bounds
- `9e260d7` feat(ui): add 'b' keybinding to toggle background video output
- `7f0f915` feat(ui): add cell mute toggle with live oscilloscope preview and ASCII window title
- `b40b399` feat(audio): overhaul multi-band autocorrelation beat engine and add benchmark test suite
- `e768ed0` refactor(audio, ui): update beat detection settings and UI panel controls

---

## Version 1.0.0-beta.26

> [!NOTE]
> **Release 1.0.0-beta.26** is a major cumulative milestone rolling up all features, architectural enhancements, performance optimizations, and UI overhauls since `v1.0.0-beta.21`.
> Highlights include user-configurable render resolutions with multi-aspect ratio output scaling (16:9, 4:3, 1:1, custom), live zero-downtime FBO resizing, a multi-scale calibrated oscilloscope engine with real-time future projection, deterministic frame-synced LFOs, a spectral-flux beat detection flywheel overhaul, UI architecture modularization with live theme color tuning, industry-standard "Preset" terminology with unified `library/` storage, dedicated `SavePresetModal` with overwrite safety, unipolar modulation and dial calibrations, resolution-independent UI scaling, and comprehensive zero-allocation render loop hot-path optimizations.

---

### Key Highlights (Rollup since v1.0.0-beta.21)

#### 1. Configurable Render Resolution & Multi-Aspect Output Pipeline

- **Resolution Presets & Custom Dimensions**: Added user-configurable internal rendering resolutions under **Settings -> Video & Display**, featuring standard 16:9 presets (1080p, 720p, 540p, 1440p, 4K UHD), 4:3 presets (UXGA 1600x1200, XGA 1024x768, SVGA 800x600), 1:1 square presets (1080x1080, 800x800, 600x600), and custom dimensions ($128 \times 128$ to $7680 \times 4320$).
- **Live Zero-Downtime Pipeline Resizing**: Decks and Mixer support dynamic reallocation (`Deck.resize` and `Mixer.resize`) on the main OpenGL thread without interrupting playback or losing preset state.
- **GPU Performance Scaling**: Downscaling from 1080p to 720p or 540p reduces raymarching pixel evaluation by 55%–75%, allowing heavy distance-field raymarchers (KIFS, Mandelbulb, Pseudo-Kleinian) to run at solid 60 FPS on laptops and integrated GPUs.
- **Display Output Scaling Modes (`ViewportHelper`)**:
  - **Fit (Letterbox / Pillarbox)**: Preserves exact aspect ratio of the render target with border bars when outputting to mismatched monitor aspect ratios.
  - **Fill (Crop)**: Centers and crops edges to fill the display with no black bars.
  - **Stretch**: Stretches the image to fill the output display.
- **Aspect-Aware UI Previews & Splitter Clamping**: `MixerMonitorLayoutCalculator` and `MixerMonitorPanel` dynamically scale Deck A, Deck B, Deck PV, and Master preview heights to match the active render aspect ratio. Splitter positioning clamps Column 3 width to the maximum preview capacity given window height, eliminating letterbox dead space.
- **Opt-In Secondary Video Output & Menu Control**: Secondary window is strictly opt-in on single-monitor setups (no unsolicited popups on startup). Added an **"Output Window"** item in the main menu bar to toggle external/secondary output window, and removed the Spacebar hotkey to prevent accidental triggers.

#### 2. UI Architecture Modularization & Interactive Developer Tools

- **`DeckPresetController` Extraction**: Decoupled deck preset file actions (Save, Save As, Rename, Duplicate, Overwrite, Eject, Reset), file dialog handling, and save status notifications from `UIManager` into a dedicated controller class.
- **`UIThemeStyler` Extraction**: Extracted dynamic ImGui theme application, custom color palette mapping (`BORING`, `DARK_SOLARIZED`, `LIGHT_SOLARIZED`, `DARK_LUNARIZED`, `LIGHT_LUNARIZED`, `NEON`), window background alpha/video blending, neon gradient rendering, and proportional `ImGuiStyle` size scaling.
- **`SplitterManager` Extraction**: Extracted multi-column workspace splitter state, drag interaction tracking, cursor hinting (`ResizeEW`/`ResizeNS`), double-click reset positions, and window-level draw-list divider rendering from `UIManager`, ensuring splitters remain properly layered below floating windows, dialogs, and tools.
- **Library Panel Renaming**: Refactored and renamed the 3-column Preset, Playlist, and Play Queue dock from "Asset Browser" to **"Library"**, standardizing terminology with DJ/VJ performance software, and modernizing `LibraryPanel`, `LibraryMode` (`FULL`, `HALF`, `HIDE`), and backward-compatible settings persistence.
- **Live Theme `ColorTunerPanel`**: Added interactive non-modal color tuner accessible via the top menu bar ("Color"), allowing real-time assignment of palette swatches across all 17 themed ImGui elements with live updates and instant Kotlin code generation for clipboard export. Canonical HEX palettes enforced for Solarized and Lunarized themes. Fixed close button synchronization, eliminated duplicate outer window scrollbars, widened the Alpha column to prevent text clipping, and ensured proper z-order above workspace divider lines.
- **Background Video Keybinding (`B`)**: Added a global hotkey `B` to instantly toggle master video background rendering behind the semi-transparent UI with synchronized settings persistence.
- **Linux Window Title & X11 Class Hints**: Replaced multi-byte Unicode em-dash (`—`) in GLFW window title with standard ASCII hyphen (`-`) and explicitly configured `GLFW_X11_CLASS_NAME` ("Liquid LSD") and `GLFW_X11_INSTANCE_NAME` ("liquid-lsd"), preventing mojibake/corrupted garbage characters in Linux alt-tab task switchers.

#### 3. Multi-Scale Calibrated Oscilloscopes & Signal Visualization

- **Dynamic FPS Sync for Frame-Based LFOs**: Fixed frame-synced LFO lookahead projection, auto-timebase calculations, and history sampling across `Evaluators`, `ModulatableParameter`, and `OscilloscopeDrawer` to dynamically bind to the configured target frame rate (`CVRegistry.getTargetFps()`) rather than assuming 60 FPS. At 30 FPS, setting an LFO to 30 frames now correctly oscillates at exactly $1.0\text{ Hz}$ ($1.0\text{s}$ period).
- **Multi-Scale Calibrated Timebases**: Oscilloscopes support selectable physical time windows spanning from fast transients to circadian cycles: `1s` ($250\text{ms/div}$), `10s` ($2.0\text{s/div}$), `100s` ($20\text{s/div}$), `15m` ($3\text{m/div}$), `2.5h` ($30\text{m/div}$), and `24h` ($4\text{h/div}$). Time range dropdown combo widths and spacing dynamically autoscale with font size.
- **Real-Time Lookahead Future Projection**: Real-time forward waveform projection for deterministic LFO modulators rendered in front of the `NOW` playhead.
- **Decoupled Per-Scope Timebases**: Timebase selections across individual CV scopes (LFO, Audio, Trigger, MIDI) and the Value parameter oscilloscope are completely decoupled. Changing the time window on one tab no longer changes the scale of other tabs.
- **Auto Scale Exclusively for LFO**: The `Auto` timebase option (which dynamically fits $1\text{–}2$ periods of the active waveform) is offered exclusively on the **LFO** oscilloscope. **Audio**, **Trigger**, **MIDI**, and **Value** default to **`10s`** (displaying the full recorded history window) and provide fixed physical options (`1s` to `24h`).
  
  #### 4. Cell-Level Mute & Live Oscilloscope Preview
- **Cell Mute / Preview System**: Users can mute any CV modulation cell (LFO, Audio, Trigger, MIDI) from sending values to live parameters (`Value`) while keeping the Oscilloscope 100% live and animated in Cell Config for real-time waveform previewing.
- **Preset Grid Visual Indicators**: Muted cells in the Preset Grid drop knob arc/meter opacity to **35%** and display a centered sans-serif **'M'** inside the knob.
- **Master Scope Mute Toggle**: Cell Config features a master `[ LIVE ]` / `[ MUTED ]` toggle button in the top-right corner of the Oscilloscope header bar, with an amber `[SCOPE LIVE — OUTPUT MUTED FROM VALUE]` watermark when muted.
- **Middle-Click Shortcuts**: Middle-clicking any active or muted cell in the Preset Grid immediately toggles its Mute/Unmute state without clearing modulators or losing dial settings.
- **Brightened Grid Ticks & Dynamic Timestamp Badges**: High-contrast, crisp grid division ticks and legible timestamp numbers with dynamic height positioning for clear readability across all themes and zoom levels (`-250ms`, `-2s`, `NOW`, `+2s`, `+15m`, `+4h`, etc.).
- **Unified Oscilloscope Architecture**: Consolidated all oscilloscope rendering into `OscilloscopeDrawer`, eliminating duplicated drawing code across UI panels.

#### 4. Real-Time Multi-Band Beat Detection Engine & Automated Benchmark Testing

- **Multi-Band Cross-Spectral Autocorrelation Engine (`BeatDetectionMode.AUTOCORRELATION`)**: Upgraded beat detection to maintain zero-allocation primitive FloatArray ring buffers (`bassHistory`, `midHistory`, `highHistory`, 2048 blocks). Computes cross-spectral correlation over candidate lags (40–200 BPM) without allocating memory on the JACK/audio callback thread.
- **Harmonic Comb Unwrapping**: Implemented harmonic comb unwrapping to evaluate half-lags ($d/2$). Eliminates half-tempo (60 BPM) and double-tempo (200 BPM) octave traps by verifying fundamental beat periods, ensuring 120, 128, 140, and 100 BPM tracks lock precisely to their true fundamental tempo.
- **Sub-Block Parabolic Lag Interpolation**: Fits a 2nd-order parabola over lag correlation points $(d-1, d, d+1)$ to extract sub-block fractional lag offsets $\delta$, achieving floating-point precision within $\pm 0.1$ BPM.
- **Gaussian Tempo Weighting**: Applies a subtle Gaussian curve centered at 120 BPM ($\sigma = 80$ BPM) to bias candidate selection towards natural musical tempos.
- **Automated Synthetic Audio Benchmark Test Suite (`BeatDetectorBenchmarkTest.kt`)**: Built an automated audio benchmark test suite that generates multi-band synthetic audio for 120 BPM House, 128 BPM EDM, 140 BPM Dubstep, 100 BPM Hip-Hop, and 4-beat silent drum breakdowns. Automatically validates convergence time (< 3.0s), lock accuracy (< 1.5 BPM error), and flywheel momentum retention.
- **UI Analysis Length Slider**: Restored the `Analysis Window Length` slider in `AudioEnginePanel` when `AUTOCORRELATION` mode is active, allowing live tuning of the correlation history window from 1.0 to 10.0 seconds.

#### 5. Deterministic Frame-Synced LFOs (LFO 1 & LFO 2)

- **Frame Frequency Mode**: Added a third frequency clocking mode, `FRAME`, alongside `TIME` and `BEAT` in the unified LFO generator. Frame-synced LFOs oscillate deterministically based on elapsed render frame count (1 to 10,000 integer frames), enabling artifact-free feedback buffer harmonization, per-frame stroboscopic/flicker effects, sample-and-hold per-frame noise, and deterministic video frame captures.
- **Integer-Locked Sliders & Dual Readouts**: Both primary carrier (LFO 1) and modulator (LFO 2) support independent frame sync with integer-locked range sliders and duration readouts (e.g. `120 frames (2.00s)`).

#### 6. Modulation Architecture & Calibration

- **Unipolar CV Modulation & Zero Silence Baseline**: Fixed modulation evaluation formulas for unipolar sources (Audio RMS, Bass/Mid/High frequency bands, Triggers, and MIDI CC). Silence ($cv = 0.0$) remains strictly at $0.0$ without introducing artificial DC offset shifts when increasing Depth, restoring full modulation dynamic range.
- **CV Modulation "Depth" Terminology Standardization**: Standardized the term for the value assigned to a CV modulator from "amplitude" (and legacy JSON "weight") to **"Depth"** across domain models (`CvModulator.depth`, `depthMin`, `depthMax`, `randomizeDepth`), evaluation logic, UI controls (Cell Config Depth range slider, LFO 2 AM Depth mode/tooltips), and documentation.
- **Preset Grid Cell Dial Calibration**: Calibrated knob meters in `PresetGridRenderer` for unipolar audio, trigger, and MIDI cells so dial needles and indicator arcs accurately reflect the true parameter modulation range ($0.0 \dots 1.0$) rather than resting at $0.5$ on silence.
- **Consolidated Modulation Evaluator**: Centralized parameter modulation evaluation into `Evaluators.kt` (`evaluateModulatedValue`), eliminating duplicate evaluation routines across UI panels.

#### 7. Preset & Library Architecture Modernization ("Patch" → "Preset")

- **Industry Standard 'Preset' Terminology Refactor**: Refactored visual parameter snapshots across the codebase from 'Patch' to 'Preset' (`PresetManager`, `DeckPresetDto`, `GlobalPresetDto`, `PresetGridPanel`, `PresetGridState`, `PresetGridRenderer`, `PresetGridTabs`, `PresetGridUndo`).
- **Unified `library/` User Storage Directory**: Standardized user data root to `library/` (`library/presets/*.lsd`, `library/midi/*.json`, `library/playlists/*.lsdplay`, `library/sources/`, `library/last_session.json`).
- **Codebase Streamlining & Legacy Code Removal**: Removed legacy backwards compatibility shims across data models, serialization, session management, and UI browsers. Standardized `ModulatorDto` serialization to directly serialize `depth`, `depthMin`, `depthMax`, and `randomizeDepth` without legacy `@SerialName("weight")` aliases. Removed obsolete `GlobalPresetDto` and legacy conversion methods.

#### 8. UI & UX Refinements, SavePresetModal & Responsive Layouts

- **Dedicated SavePresetModal**: Replaced the floating `DeckPresetBrowser` popup with a clean, dedicated `SavePresetModal` for entering preset names and comma-separated tags directly when selecting "Save As..." (or "Save" on an untitled deck). Dynamic action titles (`Save Preset As`, `Rename / Edit Preset Tags`, `Duplicate Preset`) render cleanly in the ImGui modal title bar without redundant body text.
- **Universal Overwrite Safety**: Added file existence detection and overwrite protection across all preset modal flows (`Save As...`, `Rename`, `Duplicate`). `Save As...` defaults to `${activeName}_copy` to create new files by default, and typing an existing file name prompts with an explicit amber warning badge and `[ Overwrite ]` confirmation button.
- **Library New Preset Creation**: Added a dedicated `[Create new preset...]` row with `[ A ] [ B ] [ BG ] [ PV ]` buttons positioned above the preset list in the Library. Clicking a deck button ejects/resets the deck and switches Preset Grid focus directly to that deck.
- **Mixer Monitor Left-Click Deck Focus**: Left-clicking any deck preview monitor (`Deck A`, `Deck B`, `Deck BG`, or `Deck PV`) in the Mixer Monitor panel directly focuses the Preset Grid to that deck (`activeTopTab`).
- **Redesigned Deck Monitor Toolbar**: Combined the top preset header row and bottom patch label across Deck A, Deck B, Deck BG, and Deck PV preview monitors into a unified interactive toolbar (`[Save] [Eject] [Preset Bar]`) with corner letter badges (`A`, `B`, `BG`, `PV`).
- **Mixer Monitor Vertical Scrollbar Elimination**: Overhauled `MixerMonitorLayoutCalculator` to comprehensively calculate non-aspect vertical chrome, eliminating unwanted vertical scrollbars while preserving aspect preview monitors.
- **Robust Panel Splitters**: Replaced dummy ImGui splitter windows with direct mouse hit-testing and foreground draw list rendering, ensuring resize cursors and drag interactions remain active at all times.
- **Preset Grid Knob Indicators**: Refined circular knob meters across `MONOPOLAR`, `BIPOLAR`, `ENDLESS`, and `DISCRETE` modes in `PresetGridRenderer` by replacing the solid value circle with an elongated inward radial needle pointer (`trackRadius * 0.3f`), boosting background track arc/circle brightness, and adding a vibrant yellow cross-track tick mark.
- **Resolution-Independent Grid Scaling**: Replaced hardcoded cell pixel dimensions with a dynamic `GridMetrics` geometry token system that scales Preset Grid cells and circular readout knobs automatically with global UI font size (`baseSize`). Added a **"Grid Knob Cell Scale"** setting slider (0.70x to 2.00x) in **Settings -> Appearance**.
- **Comprehensive Font Autoscaling**: Dynamic font-scaling across settings modals, empty deck launchpads, cell config tab rows, range sliders, and Lucide icons.
- **Library Live Auto-Refresh**: Real-time filesystem change monitoring across `LibraryPanel` and `ImGuiFileBrowser`, removing redundant manual Refresh buttons and automatically updating file listings when on-disk files change.
- **Playlist Menu Bar Streamlining**: Removed action buttons from the playlist editor menu bar in Library and consolidated them into the right-click context menu.

#### 9. Performance & Zero-Allocation Hot-Path Optimizations

- **Oscilloscope & Modulation GC Optimization**: Replaced per-call `HashSet` instantiation in `isCvSourceBipolar` with a zero-allocation branch, eliminating over $180{,}000$ GC object allocations per second on the 60 FPS render path during anti-aliased waveform rendering.
- **Render-Loop Hot-Path Cleanups**: Preallocated immutable timebase lists/arrays in `OscilloscopeDrawer` and reused persistent `ImInt` wrappers across oscilloscope timebase combos and `ModulatorHeaderRow` operator selectors, ensuring strict ImGui zero-allocation draw rules.
- **Eliminated Dead Multi-Trace History Loops**: Removed unused per-frame modulator history evaluation loops and unreferenced `modulatorHistories` buffers in `ValueParamSection` and `CellConfigPanel`.
- **Preserved Scope Timebases Across Clones**: Fixed `ModulatableParameter.clone()` to preserve custom per-scope timebase zoom settings across preset cloning, undo/redo snapshots, and deck preset duplication.
- **30 FPS User Setting Frame Rate Limiting**: Restored two-stage CPU-efficient sleep frame rate pacing in the main render loop bound to `session.uiTheme.maxFps`, properly enforcing the 30 FPS power-saver limit when enabled.
- **Comprehensive Unit Testing**: Added unit tests for target-FPS frame-synced LFO calculations, scope timebase cloning, source classification helpers, UITheme settings round-trips, ViewportHelper scaling modes, and CV history buffer interpolations.

---

### 📜 Cumulative Commit History (v1.0.0-beta.21 → v1.0.0-beta.26)

- `c23d180` Fix Deck A and Deck B preview monitor sizing to match active render aspect ratio
- `ec1ad47` Limit Mixer/Monitor panel width to maximum preview capacity
- `1037b37` Add configurable render resolution, display scaling modes, and opt-in output window
- `3ec54e0` Refactor ParameterResolver to use ParameterOwner interface and update UIThemeStyler
- `6716812` Restore NoteEditorModal reference in ARCHITECTURE.md ui tree
- `c27f569` Refactor 3-column dock panel and settings from Asset Browser to Library
- `7c491ed` fix(ui): enforce exact canonical HEX codes and all 16 swatches for Lunarized
- `8457753` fix(ui): enforce exact canonical HEX codes and all 16 swatches for Solarized
- `09bdd9d` Enhance ColorTunerPanel swatch dropdowns and layout sizing
- `e431dc7` feat(ui): add live Theme ColorTunerPanel and update release notes for v1.0.0-beta.25
- `c0b2a3e` refactor(presets): remove legacy GlobalPresetDto and unused global preset methods
- `49e8b5c` refactor(ui): extract DeckPresetController from UIManager
- `fcaf0b8` refactor(ui): extract UIThemeStyler and SplitterManager from UIManager
- `8bf8f2a` fix: restore 30 FPS frame rate limiter in render loop
- `a67eb73` docs: add comprehensive beta 24 release notes rolling up changes since beta 21
- `bc02868` Refactor CV evaluators, consolidate oscilloscope rendering, and add tests
- `06acbc7` docs: finalize release notes with decoupled timebase and history details
- `1aa2e2d` feat(ui): default oscilloscope timebase to 10s for all non-LFO tabs
- `11fd129` feat(ui): restrict Auto timebase option exclusively to LFO oscilloscope
- `386c306` feat(ui): decouple oscilloscope timebase selection across individual CV tabs and Final
- `8d14cc8` fix(ui): ensure flat zero baseline outside recorded history on long timebases
- `71b44ad` feat(ui): update Final parameter oscilloscope to always display 100% true recorded history
- `914781f` docs: update RELEASE_NOTES.md with modulation, dial calibration, and oscilloscope envelope highlights
- `f178ab5` fix(ui): implement peak-detect anti-aliasing envelope on long-timebase LFO oscilloscopes
- `2929f94` fix(ui): isolate future lookahead projection strictly to deterministic LFO modulators
- `5114e29` fix(ui): fix preset grid cell knob display value mapping for unipolar audio/midi modulators
- `1ca993a` fix(audio): fix unipolar audio modulation formulas, physical timebase scaling, and zero-baseline bypass
- `c1ace45` fix(ui): eliminate oscilloscope quivering, fix playhead signal binding, and preview live audio CV
- `9ee45f9` feat(ui): implement hybrid oscilloscope with true history replay and context-aware playheads
- `4d6e5c5` fix(ui): autoscale oscilloscope timebase combo and brighten grid ticks and numbers
- `5d226a3` refactor(ui): lock oscilloscope to symmetrical centered playhead and clarify lookback/lookahead tooltips
- `d10602e` fix(ui): calibrate past history rendering to selected timebase
- `33d8ded` feat(ui): add multi-scale calibrated oscilloscopes with future projection and interactive playhead
- `aa8ef1f` Refine preset grid knob meters with needle pointers, yellow base ticks, and brighter tracks
- `cb3ab78` Focus Preset Grid deck tab on monitor left-click
- `aac3f81` fix(ui): dynamic font-scaling for CellConfig sliders, dropdowns, and layouts
- `29ab8b9` fix(ui): vertically center Lucide icons with scaled glyphOffset in UITheme
- `c00e3b2` Fix font scaling for empty deck launchpad and Cell Config tab row buttons
- `a0e1a06` feat(ui): add create new preset row to asset browser
- `e987585` ui: replace DeckPresetBrowser with SavePresetModal and context-aware metadata flows
- `665857b` Fix LFO 1 time slider visibility on Frame sync and compute frame durations using configured maxFps
- `d2ab1f3` feat(audio): overhaul real-time beat detection and phase flywheel tracking
- `dbd7fac` feat(core): remove backwards compatibility code and implement frame-synced LFOs
- `954b32a` fix(ui): improve mixer monitor layout and fix panel splitters
- `b0294c3` refactor(cv): rename modulation amplitude to Depth across domain models, UI, and docs
- `861f323` docs(architecture): update architecture docs to reflect zero-alloc volatile beat clock & library paths
- `a0ef6bc` fix(settings): isolate test settings file cleanup to prevent resetting user column visibility on startup
- `a772b8f` feat(ui): add resolution-independent GridMetrics scaling and adjustable Grid Knob Cell Scale setting
- `47450db` fix(ui): position combined preset bar above Deck A/B/C preview monitors
- `8ebbeb6` refactor: complete patch to preset terminology migration across UI and docs
- `7c71375` refactor: replace internal patch references in audio, notes, and docs
- `b244c90` refactor: rename Patch terminology to Preset and presets/ directory to library/
- `fe9f57b` feat(ui): redesign Deck preview monitor preset bottom bar
- `9c0ef28` refactor(ui): remove playlist menu bar buttons and move actions to right-click menu
- `413b0e6` fix(ui): increase Settings modal content height by 25% to prevent scrolling on Patch Grid settings
- `d481bf8` fix(ui): eliminate modal scrollbars and auto-fit Settings window around content and Close button
- `4e5d97a` fix(ui): reduce Settings modal default height and lock Close button inside visible bounds
- `10b0c90` feat(ui): auto-resize Settings modal window, sidebar, and button heights dynamically with font scale
- `c989432` feat(ui): overlay letter badges on monitor lower-left corners and remove redundant text headers
- `009ab16` feat(ui): implement real-time media browser auto-refresh and remove manual refresh buttons

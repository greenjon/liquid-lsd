# Gasket FX plan (2026-12-03)

Status: built 2026-12-03, ships in v1.0 (owner, 2026-12-03, an exception to the 2026-09-25 feature freeze). Name
Gasket, no colour-by-depth (owner). As built, differing from the plan below:
- Mirrors / Circle Size / Circle Distance became **Tile Sides**, **Tiles Per Vertex** (3..8 each, the (2,P,Q) triangle,
  Q raised to `4/(P-2)+3` when the pair can't tile, as in the Hyperbolic Tiling source) and **Bend** (the circle's
  distance x 0.92..1.41, exact at 0.5). Free size + distance knobs made most rolls ugly; this way every roll tiles and
  Bend breaks it. Below x 0.92 the fold collapses into mush, hence the one-sided range.
- The circle's centre sits on the x-axis mirror (the textbook triangle), not the wedge bisector.
- Added **Drift** (disk Moebius shift, -1..1; the stock default sways it over 64 beats) and a rim mirror: outside the
  disk the picture is mirrored in the unit circle.
- No `textureGrad`: FX inputs have no mipmaps. Instead the footprint `J * pixel / L * window` fades tiles to a 5-tap
  average of the window (smoothstep 0.04..0.25), and points that run out of Depth take that colour.
- `centroid` is a GLSL 3 keyword (caught by the web compile); the variable is `triMid`.
- Checked: CPU contact sheets (numpy port), `render_check` of the one chain on the web, a desktop GL 3.3 compile,
  ISFFilterTest / StockDefaultsTest / BundledIsfRangesTest, web content + reactivity tests. GPU cost not timed.

A new 2D FX that folds the incoming picture with mirrors and a circle inversion, repeatedly, so any source
becomes nested circles packed inside circles: Apollonian-style gaskets, Poincaré-disk tilings, and with the
knobs off the "tidy" settings, shattered recursive prisms. Not a change to the KIFS source: the 3D
fold-plus-inversion look already exists as Mandelbox, Apollonian, Pseudo-Kleinian and Kali Set; what the app
lacks is doing it to *video*. Kaleidoscope (one dihedral fold), Wallpaper (17 flat groups) and Mirror Sphere
(one reflection) never recurse into circles.

Idea source: a one-paragraph pitch the owner pasted (plane folds `p -= 2*min(0, dot(p,n))*n` plus circle
inversion `p / |p|^2` on texture UVs). No code. Everything below is textbook: circle inversion, reflection
groups, the Poincaré disk, escape-time folding. Clean-room ledger row: "idea from a text pitch, own
implementation".

## Name

Working id `gasket`, label **Gasket**. Avoid anything with "invert" (the colour Invert FX exists). Alternative
if the owner prefers: `circle_kaleidoscope` / **Circle Kaleidoscope**. Decide before step 1; the id is stored in
presets and chains.

## The fold

Per pixel, `p` = aspect-corrected screen position about Center X/Y, divided by Zoom, turned by Rotation +
SpinPhase.

```
n = 0                      // inversions done
J = 1                      // accumulated scale (for anti-aliasing)
for i < Iterations:
    p = rot(Twist * i) * p                      // optional; Twist 0 = a true reflection group
    p = dihedralFold(p, Mirrors)                // fold the angle into the wedge [0, pi/Mirrors]
    d = p - C;  r2 = dot(d, d)
    if r2 >= R*R: break                         // outside the circle: p is in the fundamental domain, done
    k = R*R / r2;  p = C + d * k;  J *= k;  n++ // invert in the circle
if loop ran out: near the limit set -> fade toward Limit shade
```

- `C = (Circle Distance, 0)` rotated to the wedge bisector, `R` = Circle Size. With the right pair the mirrors
  and circle generate a proper group and the picture tiles a Poincaré disk ({p,q} tilings); off that pair you
  get overlapping, broken shards. Both are wanted: the free knobs are the feature.
- The exit is "no more reflections apply", the standard escape-time fold for reflection groups, so it stops
  early in most of the frame (cheap) and only reaches Iterations near the limit set.
- The final `p` maps to a texture window (Source X / Y / Size) with mirror-wrap, like Wallpaper, so
  neighbouring cells meet without seams. Reuse Wallpaper's window + mirror-wrap code.
- **Anti-aliasing**: cells shrink toward the boundary circle and shimmer. Sample with `textureGrad` scaled by
  `J` (web is `#version 300 es`, desktop GL has it too) and fade by depth: `shade = mix(1, LimitShade, n / Iterations)`.
  Hard cap `J` to avoid inf.
- Desktop and web shaders identical except the usual ISF header differences (sync_manifest pair).

## Inputs

| Name | Label | Range / default | Notes |
|---|---|---|---|
| `mirrors` | Mirrors | long 2..8, default 4 | wedge angle pi/N; rolls all |
| `circleSize` | Circle Size | 0..1, 0.5 | R; random roll in the "pretty" zone |
| `circleDistance` | Circle Distance | 0..1, 0.6 | centre along the bisector |
| `iterations` | Depth | 1..16 STEP 1, 10 | max inversions |
| `twist` | Twist | -1..1, 0 (IDENTITY 0) | per-level turn; spirals the gasket |
| `zoom` | Zoom | 0..1, 0.5 (IDENTITY 0.5) | Metaknob target, so no randomizeBase |
| `rotation` | Rotation | -pi..pi, 0 | |
| `spinSpeed` | Spin Speed | -1..1, 0 | `LSD_PHASES {"SpinPhase": ["spinSpeed"]}` |
| `centerX`, `centerY` | Center X / Y | -1..1, 0 | |
| `sourceX`, `sourceY`, `sourceSize` | Source X / Y / Size | as Wallpaper | texture window |
| `depthShade` | Depth Shade | 0..1, 0.3 | darkens deeper levels; also hides limit-set noise |

Defaults: pick Circle Size/Distance so the default is a clean {4,5}-style disk tiling; the numbers come out of
step 1. Order of inputs is final once a preset stores them.

## Steps

1. **CPU prototype** (numpy, scratchpad): port the fold; check (a) it terminates and the fundamental domain is
   reached, (b) continuity across each mirror and the circle (no seams with mirror-wrap), (c) the default pair
   gives a proper tiling; render a contact sheet over Mirrors 2..8 x a few Size/Distance pairs on a test image.
   Pick defaults and the random roll ranges from it.
2. **Shader**: `src/main/resources/default_filters/gasket.fs` + `web/shaders/fx/gasket.fs`; MIT header like
   Wallpaper. Measure cost at Depth 16 on the Intel iGPU (single frame, not render_check).
3. **Wiring**: `ISFFilterRegistry.kt` list; `ISFFilterTest.kt` param list; `web/sync_manifest.json`;
   `web/catalog.json`.
4. **Stock default** `src/main/resources/stock_defaults/filters/gasket.json`: Metaknob on Zoom; kick punch on
   Zoom (small); Twist on a slow beat-locked sine (bypassed); Circle Size breathing on a bar LFO; drop punch
   bypassed. Mirrors + Size/Distance roll. Run StockDefaultsTest.
5. **Factory chain** `web-gasket` via `scripts/gen_web_presets.py` (tags e.g. gasket, symmetry, kick, bar);
   add to web TV rotation in `web/settings.json`; bump `TV_VERSION` in `web/ui.js`.
6. **Docs**: user guide section after Wallpaper in `docs/user_guide/visual_sources.md` (plain words: what each
   knob does, how it differs from Kaleidoscope and Wallpaper); chain row in `presets_and_library.md`;
   `RELEASE_NOTES.md` + `docs/release_notes.md`; `docs/licenses/SHADERS_LICENSE.md` row;
   `docs/developer/clean_room_provenance.md` row; regenerate the bundled HTML docs + search index.
7. **Verify** without the full render check: unit tests, web shader compile, CPU contact sheet vs. a
   single-frame GPU still (Xvfb or tour render of one chain), frame hash stable across two runs.
8. **App checklist** item in `.planning/app-checklist.md` section 6: step Mirrors, sweep Size/Distance through
   tidy -> shattered, check shimmer near the rim at Depth 16, Spin, Metaknob, kick.
9. Commit, push, publish web TV. Android `lsd-visuals` picks the FX up on its next vendor sync.

## Open questions for the owner

- Name: **Gasket** or **Circle Kaleidoscope**?
- Colour by depth (hue step per inversion) as well as Depth Shade? Adds a knob; Gradient Map after it in a
  chain already does something similar. Proposed: leave it out.

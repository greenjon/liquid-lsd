# Voronoi upgrade + Voronoi Dive plan (2026-12-03)

Status: Part A shipped 15f1cc6 (TV v81). Part B built 2026-12-03 (TV v82); as-built notes in docs/developer/rendering.md
("Voronoi Dive"). Differences from this plan: LSD_COST 2 (15 to 21 ms on Intel UHD at 1080p, not 8); the third level
only draws in the second half of a generation; the "ramp" is a TRIANGLE LFO at slope 1 and morph 1 (no SAW waveform).

Inspired by an animation the owner saw (an endless zoom into Voronoi cells, the distance rule changing each
generation: ordinary, taxicab, chessboard, star-shaped, cracks, power diagrams). Only the idea was seen, no
code; every technique below is textbook (Worley noise, Minkowski p-norms, power / weighted Voronoi, octave
zoom). Clean-room ledger row: "idea from a video, own implementation".

Two parts, A first: B reuses A's distance function.

## Part A: Voronoi Cells gets a continuous metric and site weights

### Metric becomes continuous (presets migrated)

Beta software: the only presets are the bundled ones, so the stepped Metric is replaced outright (owner,
2026-12-03).

- `SurfaceType` (Metric, 0..2 steps) is removed. New **Shape** input (0..1, default 0.55), log-mapped
  Minkowski exponent: 0 = p 0.4 (four-point star), ~0.3 = p 1 (diamond / taxicab), 0.55 = p 2 (round),
  1 = p -> inf (square / chessboard). One knob sweeps every shape in the video except power diagrams.
- New **Weight** input (0..1, default 0 = today's look). Each site gets a hashed weight `w = Weight * u * 0.45`
  and distance becomes `metric(d) - w` (additively weighted; for Euclid this is the familiar "some cells
  push out further"). True power diagram (`|d|^2 - w^2`) only suits Euclid; the additive form works for
  every p, so use it everywhere and call the knob Weight.
- Migrate the bundled presets (all four sit on Euclid today): `stock_defaults/sources/voronoi_cells.json`
  (random roll Shape 0.15..1, Weight 0..0.6), `library/presets/voronoi-{ambient,groove,hard}.lsd` and their
  web copies via `scripts/gen_web_presets.py` plus `web/presets/stock-voronoi_cells.lsd`. `voronoi-hard`'s
  square LFO that flipped the metric becomes a square LFO on Shape between round and square (or star).
  Grep the repo and the Android `lsd-visuals` assets for any other `SurfaceType` on voronoi_cells.
- No loader migration code: an old user file would just lose its Metric value and fall back to the default.

### Shader notes

- `metric(d, p)`: `pow(pow(|x|,p) + pow(|y|,p), 1/p)`; p > 12 -> `max`; p == 1, 2 fast paths. 9 pow pairs per
  sample, fine on Intel UHD; measure at Quality 3 (4x AA = 36).
- Normalise so cell interiors look the same size across p: divide by the unit-square diagonal under that
  norm (`2^(1/p)`), otherwise Edge Width visibly changes as Shape moves.
- Weight above ~0.45 cell lets a site's region reach past the 3x3 neighbourhood: clipped cells. Cap at 0.45
  and add a still at Weight 1 to the check.
- Mirror to `web/shaders/voronoi_cells.frag`; Android `lsd-visuals` picks it up on the next vendor sync.

### Stock default and presets

Stock default: Shape on a slow sine LFO (8 bars), Weight on kick hit (cells bulge on the kick). Groove and
hard presets get their own Shape movement; ambient stays round.

## Part B: new source `voronoi_dive` (Voronoi Dive)

### The trick: a looping octave zoom

Draw 3 levels (generations) at once. Level i (i = 0, 1, 2) is a Voronoi field at frequency `base * K^(i + f)`
where `z = DivePhase`, `g = floor(z)`, `f = fract(z)`, K = cells across a parent (Depth). When f wraps 0 -> 1,
level i becomes level i-1 exactly, so the zoom is seamless. Everything per level is keyed on the absolute
generation `g + i`:

- seed (new random sites each generation, so the dive never repeats),
- distance rule (from Part A's metric: a table or hash picks p and weight per generation),
- hue (parent hue + Hue Step).

Level opacity: level 0 fades out as f -> 1 (its edges are now huge and off-screen), level 2 fades in from 0.
Each inner level draws only inside the cells of its parent naturally because parent edges stay on top,
thicker. "Zooming into a cell": offset each level's lattice so the site nearest the origin sits exactly
at the zoom centre, so the camera always dives into the middle of one cell.

`DivePhase` precision: hash on `g mod 4096`, keep `f` from the phase fract, so hours of running don't
stutter.

### Beat sync (owner: yes)

A shader can't see the BPM, so sync follows the Mutant Automaton pattern (a beat-clocked LFO drives an
input; a persistent pass counts):

- **Sync** toggle (default on). On: zoom position comes from a **Dive Clock** input (0..1). The stock
  default drives it with a SAW LFO, `genUnit` BEAT, subdivision 16 (one generation per 4 bars; 8 = 2 bars,
  32 = 8 bars as noted alternatives). Each generation then starts on a bar line, and a tempo change just
  changes the slope.
- A 1x1 persistent `ctrl` pass keeps the generation counter: Dive Clock falling by more than 0.5 since last
  frame = wrap, `g += 1` (rising by more than 0.5 = a reversed saw, `g -= 1`, zooming out). Without the
  counter every cycle would replay the same generation.
- Off: free running, `DivePhase` integrated from Dive Speed (negative zooms out), same counter.
- Optional ease: Dive Clock passes through a smoothstep blend (**Ease** 0..1) so the zoom surges on the
  downbeat and glides before the next one; 0 = constant speed.
- Risks: any parameter smoothing on Dive Clock would smear the wrap (check what the modulation path does to
  a saw edge); the web LFO must honour `genUnit` BEAT the same way (check `web/` before relying on it).

### Controls (draft)

| Input | Range | Meaning |
|---|---|---|
| Sync | toggle | On: Dive Clock (beat LFO) sets the zoom; Off: Dive Speed |
| Dive Clock | 0..1 | Position inside one generation; driven by a BEAT saw LFO |
| Ease | 0..1 | Surge on the downbeat, glide after |
| Dive Speed | -1..1 | Free-run rate (`DivePhase`) when Sync is off; 0 = hold |
| Depth | 2..8 cont. | Cells across a parent cell (K); low = few big children, high = many |
| Rule | Fixed / Cycle / Random | Per-generation distance rule. Cycle walks Round > Taxicab > Square > Star > Cracks > Weighted |
| Shape, Weight | 0..1 | As Part A; used when Rule = Fixed, scale the table otherwise |
| Style | Cells / Cracks / Facets | Part A's shading per level (no Rings: too busy at three levels) |
| Edge Width, Edge Glow | 0..1 | Parent edges drawn thicker than children |
| Spin | -1..1 | Rotation per generation (a twist as you dive) |
| Jitter, Wobble | 0..1 | Site placement; Wobble = site orbit speed (`SpeedPhase`) |
| Hue Step | 0..1 | Hue shift per generation |
| Palette, Hue Offset, Saturation, Brightness, Quality | | as Voronoi Cells |

### Cost

3 levels x 9 neighbours = 27 distance evaluations (2x Voronoi Cells), 108 at Quality 3. Skip a level whose
opacity < 0.01. Target: <= 8 ms default on Intel UHD 1080p, then decide TV rotation. Probably no `LSD_COST`.

### Audio (stock default)

- Dive Clock: BEAT saw, 4 bars per generation (see Beat sync).
- Edge Glow: kick hit (cracks flash on the kick).
- Hue Offset: slow drift.
- Spin: audio_drop ADD (a twist on the drop).

## Touchpoints

Part A: both `voronoi_cells.fs` copies (library + default_sources), shipped_source_hashes, web frag,
BundledIsfRangesTest (Metric MAX 3), SourceDocRegistry tooltips (Metric Free, Shape, Weight), random ranges
the stock default and preset migration (see above), gen_web_presets.py, TV_VERSION bump, user guide +
both release notes (Metric replaced by Shape).

Part B: follow 5bf4d1d (Superformula): library + default_sources, shipped_source_hashes, stock_defaults,
VisualSourceRegistry, SourceDocRegistry, GeneratorDefaultsTest, BundledIsfRangesTest, web shader /
sync_manifest / catalog / stock preset / 2 web presets / playlist, TV_VERSION, docs (both release notes,
visual_sources, macros_and_rack, rendering, clean-room ledger, SHADERS_LICENSE, DECISIONS count), app
checklist.

Verify: unit tests; headless stills (Part A: Shape 0 / 0.3 / 0.55 / 1, Weight 1; Part B: f = 0, 0.5, 0.99
and the next generation's f = 0 must match the previous 0.99 frame within a pixel); web shader compile;
GPU timing on the integrated GPU. No full render check.

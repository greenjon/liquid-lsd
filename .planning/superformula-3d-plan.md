# Superformula 3D source plan (2026-12-01)

Separate source `superformula_3d`, raymarched, heavy (`LSD_COST` 3, like mandelbulb). First cut built
2026-12-01 (web TV v77, heavy rotation only); jagged fin edges fixed the same day (v78, see docs/developer/rendering.md:
lobe-wide slope bound, true-max normalisation, bigger step budget). Phase 2 and later are open. Keeps the 2D knob names so mappings and
presets carry over; the formula helpers (`lr`, `makeShape`, palette, `blackToAlpha`) are duplicated, not shared.

## The shape

Spherical product of two superformulas (Gielis 2003): r1(theta) around the equator (lobes = Symmetry),
r2(phi) pole to pole (lobes = Tiers).

Inside test, closed form (the 2D polar test applied twice):

```
theta = atan(p.y, p.x)
q     = vec2(length(p.xy) / r1(theta), p.z)   // undo the equator shape
phi   = atan(q.y, q.x)
f     = length(q) - r2(phi)
```

`f` is not a distance. As built: scaled by min(r1, 1) and divided by sqrt(1 + s1^2 + s2^2), s = r'/r by
forward difference on each axis (the 2D slope correction); without it thin fins showed comb artefacts. A core
sphere (radius 0.2) is joined in so needle-thin settings stay visible.
Both radii stay in log2 space and are normalised by their largest value, as in 2D, so the shape fits a
bounding sphere of radius 1 x Size.

## Marching

Supershapes are star-shaped from the centre, so:

1. Intersect the ray with the bounding sphere; miss = transparent.
2. Steps through the sphere interval testing the sign of `f`, length clamp(0.7 f, 6%, 100% of twice the even
   spacing), Quality 40..128 steps (fixed steps alone left stair steps on grazing silhouettes).
3. About 5 bisection steps at the first sign change.
4. Normal from the gradient of the corrected `f` (4 evaluations, tetrahedral).

This is chosen over sphere tracing because high Spike makes `f` overestimate and sphere tracing skips thin
spikes. The cost is fixed and predictable.

## Controls

| Input | Range | Meaning |
|---|---|---|
| Symmetry (m1) | 1..16 | Equator lobes; Clean / Broken exactly as 2D |
| Tiers (m2) | 1..16 | Pole-to-pole lobes; 2 = a 2D shape spun round its axis |
| Broken | toggle | Raw formula on both axes, seams show (torn fruit) |
| Spike, Pinch, Bulge, Link, Stretch | as 2D | Shared by both axes |
| Tiers | 1..8 (built) | |
| Round Poles | 0..1 | 0 = poles use the same exponents; 1 = pole curve is a circle (keeps spiky equators, sane poles) |
| Twist | -1..1 | Equator angle turns with height (twisted columns) |
| Morph, Morph Speed | as 2D | `MorphPhase` |
| Rotate Speed | -1..1 | Spin about the shape axis, `RotPhase` |
| Orbit Speed, Tilt | | Camera orbit (`OrbitPhase`), elevation (no Zoom: Size does it) |
| Size | 0..1 | Shape scale |
| Thickness | 0..1 | Solid: rim light; Wire: line width |
| Facets | 0..1 | Smooth colour flow to one colour per lobe |
| Style | Solid / Wire | Solid: diffuse + rim + soft AO-ish term. Wire: latitude/longitude lines on the surface (3D Outline) |
| Palette, Hue Offset, Saturation, Brightness, Quality | | as 2D; colour per lobe |

Colour per lobe: lobe ID = floor of the sector index in theta and in phi; hue from the ID (faceted, gem-like).

Clean-mode whole-number crossfade runs only inside the transition window, per axis, so the common case is
one evaluation per axis, not four.

## Phase 2 (built 2026-12-01, TV v79)

Built as planned: Style 2 = Glass, Rings 1..4 (Glass only), shells composited outermost first (not a sorted hit
list: it made the shader much heavier to compile). Stock: drop adds a shell, energy speeds the flow.

- Style Glass: see-through shells with rim glow; the only style that shows inner shells.
- Rings, Ring Spacing, Ring Lag, Flow Speed as 2D, capped at 4 shells in 3D; inner shells marched only in Glass.

## Later (modes or presets, separate decision)

- Inside: camera inside a huge supershape (cave), Flow pulls through shells.
- Field: grid of small supershapes by domain repetition, each with its own phase.
- 2D link preset: flatten Tiers so the equator slice matches the 2D source.

## Audio (stock default)

Same idea as 2D: Spike on kick hits (audio_flux_bass, SNAP, ADD); Symmetry a new count every 4 bars
(RANDOM LFO, 100% hold); Tiers a new count every 8 bars, offset; Size bass pulse; Hue slow drift; Orbit from
audio_energy. Random roll ranges keep Broken off and exponents in the pretty band.

## Touchpoints

Same list as 2D (follow its commit): library + default_sources mirror, shipped_source_hashes, stock_defaults,
VisualSourceRegistry, SourceDocRegistry, GeneratorDefaultsTest, BundledIsfRangesTest (Symmetry, Tiers),
web shader / sync_manifest / catalog / stock preset (heavy rotation only) / TV_VERSION bump, docs (both
release notes, visual_sources, macros_and_rack, rendering, clean-room ledger, SHADERS_LICENSE, DECISIONS
count), app checklist.

Verify: unit tests; a few headless stills (all n = 2, m1 = m2 = 4 is a sphere; m1 = 5, Tiers 2, high Spike a
spiky star solid; Twist on); web shader compile. No full render check.

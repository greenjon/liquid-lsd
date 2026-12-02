# Superformula source plan (2026-12-01)

Two separate sources, lite first:

1. **`superformula`** (this plan): 2D, single pass, integrated-GPU and web TV friendly, no `LSD_COST`.
2. **Superformula 3D** (later, separate source): raymarched spherical product of two superformulas, heavy
   (`LSD_COST` 3). Reuses the same knob names (Symmetry, Broken, Spike, Pinch, Bulge, Link, Stretch) so
   mappings carry over; the 5-line formula is simply duplicated.

## The formula

`r(phi) = ( |cos(m phi / 4) / a|^n2 + |sin(m phi / 4) / b|^n3 )^(-1/n1)` (Gielis 2003; published maths).

## Controls

| Input | Range | Meaning |
|---|---|---|
| Symmetry (m) | 1..16 continuous | Clean: sits on whole numbers and crossfades quickly between neighbours. Broken: used as is |
| Broken | toggle | Off: every lobe identical, the curve always closes. On: raw formula, fractional m, seam shows |
| Spike (n1) | 0..1, log 12..0.15 | Low = puffy, high = spiky |
| Pinch (n2) | 0..1, log 16..0.25 (0.5 = 2) | High = concave, pinched lobes |
| Bulge (n3) | 0..1, log 0.25..16 (0.5 = 2) | High = square, bulging lobes; Pinch = Bulge = 0.5 is a circle |
| Link | toggle | n3 follows n2 |
| Stretch (a/b) | -1..1 | Aspect of the two terms |
| Rings | 1..12 | Nested echo copies |
| Ring Spacing | 0..1 | Scale step between copies |
| Ring Lag | 0..1 | How far behind in time each outer copy runs (morph and rotation) |
| Flow Speed | -1..1 | Copies grow out of (or into) the centre (`FlowPhase`) |
| Rotate Speed | -1..1 | `RotPhase` |
| Morph, Morph Speed | 0..1, -1..1 | Internal wobble of Spike / Pinch / Bulge (`MorphPhase`) |
| Size, Thickness | 0..1 | Overall scale; outline width and glow |
| Style | Fill / Outline / Glow | |
| Palette, Hue Offset, Saturation, Brightness, Quality | | as other light sources; Quality >= 0.5 = 2x2 AA |

Clean mode evaluates one sector (2 pi / m) and mirrors no lobes; a linear radius correction makes both
sector ends meet when Stretch != 0. Radii are computed in log2 space, clamped and normalised by the
largest of r(0), r(pi/4), r(pi/2) so a spiky setting never overflows or leaves the screen.

## Audio (stock default)

- Spike: kick hit (audio_flux_bass, SNAP) ADD, so the shape bristles on kicks.
- Symmetry: a new lobe count every 4 bars (RANDOM LFO, 100% hold); one LFO per parameter.
- Rings: audio_drop ADD (more copies on the drop).
- Size: bass pulse; Hue: slow drift; Flow: audio_energy.
- Random roll ranges keep Broken off (baseMax 0) and exponents in the pretty band.

## Touchpoints

Follow b287103 (cyclic_mutant): library + default_sources mirror, shipped_source_hashes, stock_defaults,
VisualSourceRegistry, SourceDocRegistry, GeneratorDefaultsTest, BundledIsfRangesTest (Symmetry, Rings),
web shader/sync_manifest/catalog/stock preset/playlist, TV_VERSION v76, docs (both release notes,
visual_sources, macros_and_rack, rendering, clean-room ledger, SHADERS_LICENSE, DECISIONS count),
app checklist. Verify: unit tests, a few headless stills (m=4 + n=2 is a circle; m=5 + high Spike a star),
web shader compile. No full render check.

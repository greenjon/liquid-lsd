# OpenGL Rendering Pipeline & Visual Sources

This document details the OpenGL graphics rendering pipeline, Framebuffer Object (FBO) ping-pong architecture, shader management, `SourceDocRegistry`, and visual source math in Liquid LSD.

---

## Per-Deck FX Chain & ISF Transition Pipeline

Following the 100% ISF Pipeline Migration (see `ARCHITECTURE.md` §3), each Deck's render path is a single generator pass into `cleanFBO` followed by a chain of 3 modular ISF FX slots. There is no separate hardcoded 3D-projection pass and no Deck-level ping-pong feedback loop — both are now ordinary ISF filters a performer loads into any FX slot (`default_filters/3d_elevation.fs`, `default_filters/feedback.fs`). The legacy `tri_planar.*`/`tetra_kaleido.*` shaders and the old `Deck.fbGain`/`fbDecay`/etc.-driven `feedback.frag` ping-pong stage were retired from the render path in Phase 6 and their files have since been deleted from `src/main/resources/shaders/`. The matching deck-level `fb*` and 3D-view parameters (`view3DMode`, `viewRotateX/Y`, `viewPersp`, ...) are gone from `Deck` too: old presets may still carry them under `feedbackParameters` / `viewParameters`; `DeckPresetDto` no longer has a `feedbackParameters` field, so that key is dropped on load (unknown keys are ignored), and the dead `viewParameters` keys are never read or written. Only `viewZoom` and `viewRotateZ` remain.

**Source instances.** `VisualSourceRegistry` holds the master of each source (it owns the shader). A deck holds one clone, made fresh from the registry on every pick or preset load (`VisualSourceRegistry.find`); setting `Deck.source` disposes the clone it replaces. A clone's `dispose()` only frees its own buffers (feedback FBOs, ISF pass targets, the flame engine, an external-video receiver), and all of them are re-created on the next render, so undo can put a disposed clone back.

```
[VisualSource (Mandala / DynamicVisualSource / ISFVisualSource / ExternalVideoSource)]
                 │
                 ▼
     [Renderer.render()] — 2D View Pass: uZoom / uRotateZ applied directly in vertex space
     (skipped for native-3D sources — Renderer.renderDeck() forces zoom=1.0/rotateZ=0.0
     when deck.source.is3D, since those sources handle their own camera transform)
                 │
                 ▼
            [deck.cleanFBO]  (Composited clean source frame)
                 │
                 ▼
     [FX Slot 1] (deck.fxSlots[0] — any ISF filter: Kaleidoscope, Radial Blur,
                  RGB Split, Polar Tunnel, Color Levels, Gradient Map, Bloom, Glitch, Mirror, Feedback, etc.)
                 │
                 ▼
     [FX Slot 2] (deck.fxSlots[1])
                 │
                 ▼
     [FX Slot 3] (deck.fxSlots[2])
                 │   (slots ping-pong through fxPingFBO / fxPongFBO; the chain's
                 │    Dry/Wet blends the result against cleanFBO into fxOutFBO)
                 ▼
     [Mixer.kt Transition Stage] — Renderer.renderMixer()
     [mixer.transitionFilter (ISF)] -> [mixer.blendFBO] -> [mixer.frag composite over Deck BG]
                 │
                 ▼
            [mixer.masterCompositeFBO]
                 │
                 ▼
     [Master FX chain] (mixer.masterFxChain, same renderFxChainPass)
                 │
                 ▼
            [mixer.masterFBO] ──► Screen / recorder / streamers
```

### Execution Steps
1. **Source Render & View Stage** (`Renderer.render()` / `Renderer.renderDeck()`):
   - **2D Sources (`!source.is3D`)**: The active 2D source renders directly into `cleanFBO` via `blit.vert` (or the source's own multi-pass topology), passing `uZoom` (`deck.viewZoom`), `uRotateZ` (`deck.viewRotateZ`), and `uAspectRatio` directly into the vertex shader.
   - **Native 3D Sources (`source.is3D == true`)**: e.g. `icosa_h3`. These handle their own rotation (`Rotate X/Y/Z`) and camera zoom internally and render straight into `cleanFBO`; `renderDeck()` forces the Deck's `viewZoom`/`viewRotateZ` to identity (`1.0`/`0.0`) for these sources rather than routing through a separate projection FBO.
   - **External Video Ingest Sources (`ExternalVideoSource`)**: Ingest live video streams from external applications via Spout2 (Windows), Syphon (macOS), or PipeWire 0.3 (Linux) (`PipeWireReceiverImpl` in `TextureReceiver.kt` and `fetchPipeWireStreams()` in `ExternalVideoDiscovery.kt`). `Renderer.renderExternalVideoSource()` blits the active incoming texture (`currentTextureId`) via `view2DShader` straight into `cleanFBO`, applying the same `uZoom`/`uRotateZ`/`uAspectRatio` uniforms as 2D sources.
   - **Persistent-history folder sources**: a folder-style source whose `meta.json` sets `feedback: true` (none shipped; ISF generators keep history with `PERSISTENT` passes instead) maintains its own `fb1`/`fb2` ping-pong pair directly on the `DynamicVisualSource` instance (not on `Deck`), lazily (re)allocated by `Renderer.render()` to match `cleanFBO`'s dimensions.
2. **FX Slot Chain (Serial Processing Stage)**: `Renderer.renderDeck()` calls `renderFxChainPass` when the chain's `effectiveChainWet()` is above 0. It loops over the `FxChain.SLOT_COUNT` (3) slots; each slot with an effective wet above 0 renders the running texture (starting from `cleanFBO.texture`) through its `ISFFilter` into the ping or pong FBO, then blends dry (previous stage's output) against wet via `glBlendColor(..., 1.0 - dryWet)` when `dryWet < 1.0`. Last, the whole chain's output is blended against the clean texture by the chain Dry/Wet into `fxOutFBO`, which becomes the deck's effective output (`Deck.getOutputTexture()`); with the chain off or every slot dry, `cleanFBO` passes through unchanged.
3. **Mixer Transition & Compositing** (`Renderer.renderMixer()`): Deck A and Deck B's effective output textures feed the active ISF transition filter (`mixer.transitionFilter` — `Renderer.kt` caches a `linear_crossfade` instance so an unassigned transition never allocates/disposes filters mid-frame) into `mixer.blendFBO`, then a composite pass (`mixer.frag`: levels A/B/BG and master level, no bloom) blends that over Deck BG into `mixer.masterCompositeFBO`. The Master FX chain then runs over it (`renderFxChainPass` with `mixer.masterFxChain` and the master ping/pong/out FBOs), and the result is blitted into `mixer.masterFBO`. With the crossfader fully on one side (progress exactly 0 or 1, `Renderer.restingTexture`) the transition pass is skipped and that deck's texture is copied into `blendFBO` instead, so the resting picture is exact and costs one copy. Transition parameters and their modulators keep updating, so a fade starts from their current values.

### Render budget (`DeckRenderBudget`)
Decks the output can't show cost less. `Main` calls `DeckRenderBudget.nextFrame()` each frame, resizes PV to `pvSize` (half the output size unless PV is streamed), updates every deck, and renders a deck only when `shouldRender(slot, mixer)`: with `UITheme.offAirHalfRate` on, an off-air deck (one the master can't show now; `isOffAir` uses the same crossfader ends at which `renderMixer` copies the visible deck instead of running the transition) renders every other frame, so its monitor runs at half rate and frame-stepped simulations and feedback trails advance at half speed until it comes on air. A deck sent out over Spout / Syphon / PipeWire always renders in full.

---

## Dynamic Render Resolution & Viewport Scaling

Liquid LSD supports arbitrary user-defined render resolutions and aspect ratios (e.g. 1080p, 720p, 540p, 4K, 4:3 UXGA 1600x1200, 1:1 Square 800x800, or Custom) configured via `UITheme`:

- **Dynamic Pipeline Resizing**: `Mixer.resize(width, height)` and `Deck.resize(width, height)` reallocate `cleanFBO` and `masterFBO` on the main OpenGL thread without interrupting playback or dropping preset states; each `DynamicVisualSource`'s own persistent-history `fb1`/`fb2` pair (see above) is disposed and lazily recreated on next render rather than eagerly resized.
- **Shader Aspect Awareness**: Generative fragment shaders evaluate `float aspect = uResolution.x / uResolution.y;` from `targetFBO` dimensions, rendering undistorted geometry across any aspect ratio.
- **Display Scaling with `ViewportHelper`**: [`ViewportHelper.kt`](https://github.com/greenjon/liquid-lsd/blob/main/src/main/kotlin/llm/slop/liquidlsd/rendering/ViewportHelper.kt) computes letterbox, pillarbox, and fill coordinates for secondary monitor outputs and background video blits:
  - `FIT`: Preserves exact content aspect ratio with letterboxing or pillarboxing.
  - `FILL`: Centers and crops edges to completely fill the target screen.
  - `STRETCH`: Stretches content to fill the target viewport.
- **Aspect-Adaptive UI Previews**: `MixerLayoutCalculator` dynamically adjusts Deck A, Deck B, Deck PV, and Master preview monitor heights to match the active render aspect ratio.

---

## FBO-Count & GPU-Memory Telemetry

`FBO.kt`'s companion object tracks every live `FBO` instance app-wide in a `ConcurrentHashMap<framebufferId, estimatedByteSize>`, populated on construction and cleared on `dispose()`. Byte size is format-aware (`GL_RGBA8` = 4 bytes/px, `GL_RGBA16F` = 8, `GL_RGBA32F` = 16). This is exposed as `PerformanceStats.fboCount` / `PerformanceStats.fboMemoryMB` and rendered in the menu bar telemetry HUD as `GPU buffers: N (X MB)` (`MenuBar.kt`), covering all live FBOs in the core render pipeline (`cleanFBO`, `masterFBO`, etc.) app-wide. This instrumentation was added deliberately *before* any pooled FBO allocator, so a real GPU-memory bottleneck would show up in this readout first rather than being addressed speculatively.

> The 19" Modular Video Rack chassis UI (`rack/`, `rack/ui/`), including its `RackMicroMonitor` confidence-preview downscaling and `RackPipeline` ping-pong stage buffers, was removed when the workspace was replaced by the Perform view (`PerformanceMatrixPanel.kt`); see `docs/archive/modular_video_rack_proposal.md` for retired design history.

---

## Source Documentation Registry (`SourceDocRegistry.kt`)

[`SourceDocRegistry.kt`](https://github.com/greenjon/liquid-lsd/blob/main/src/main/kotlin/llm/slop/liquidlsd/rendering/SourceDocRegistry.kt) is an immutable singleton repository storing documentation for visual sources and parameters:

- **Source Descriptions**: `sourceDescriptions: Map<String, String>` keyed by `sourceId`, one line per stock source. Add one when a source is added.
- **Parameter Descriptions**: `paramDescriptions: Map<String, String>` keyed by `"<sourceId>/<paramName>"`, `"view/<paramName>"` (deck framing, and the fallback for camera parameters such as RotateX or Zoom) or `"mixer/<paramName>"`.
- **UI Lookup API**: read by `ParametersRenderer` (`getParamDescription`, `getMixerParamDescription`) for the parameter tooltips.

---

## Pluggable Dynamic Visual Sources (`VisualSourceRegistry.kt`)

The engine loads its generators from `library/sources/` (stock ones are extracted there from `default_sources/` in the jar):

- **`VisualSourceRegistry`** scans the source folders on startup. There are two kinds: an ISF `.fs` file (`<id>/<id>.fs`, loaded as an `ISFVisualSource`), which is every stock source but two, and the folder style (`meta.json` + `shader.frag`, built into a `DynamicVisualSource` and compiled against `blit.vert` or the folder's `shader.vert`), used by `mandala` (`FOLDER_STYLE_IDS`) and by the ids a `SourceExtension` bundles (`fractal_flame` in a `-Pflames=true` build; release builds have none, see [flame_source.md](flame_source.md)).
- **Shader Ownership**: The master template in `VisualSourceRegistry` owns the OpenGL shader program (`ownsShader = true`). Deck clones share shader program handles safely (`ownsShader = false`) to eliminate duplicate compilation overhead.
- **Polymorphic Draw Topology**: Visual source rendering in `Renderer.render()` is fully polymorphic with zero source-type checks (`is Mandala`). Each visual generator overrides `DynamicVisualSource.drawTopology()`:
  - Default: Renders a fullscreen quad via `Geometry.drawFullscreenQuad()`.
  - `Mandala`: Binds ribbon VAO and draws triangle strips via `glDrawArrays(GL_TRIANGLE_STRIP, 0, (POINTS + 1) * 2)`.
  - `FlameSource` (`fractal_flame`, `-Pflames=true` builds only; `src/flame/`): runs `FlameEngine`'s inline iterate and splat passes (GPU point renderer, `GL_POINTS` into an fp16 density buffer) before the folder's `shader.frag` tone-maps; see [flame_source.md](flame_source.md).
- **Error Fallbacks**: If custom GLSL fails compilation, a fallback checkerboard shader is bound so the application avoids crashing.

---

## $H_3$ Coxeter Icosahedral Raymarcher (`icosa_h3`)

The `icosa_h3` visual source is a single ISF shader ([`icosa_h3.fs`](https://github.com/greenjon/liquid-lsd/blob/main/library/sources/icosa_h3/icosa_h3.fs)) that combines what were previously three separate visual sources (`icosa_dodeca`, `icosahedron`, `icosa-v3`) into one **$H_3$ Coxeter Reflection Group Iterated Function System (IFS)** raymarcher. It evaluates two independent stellation families sharing the same folded-chamber substrate and crossfades between them with the `Spike Mode` parameter, so the whole design space of the three predecessors is reachable from one shader:

- **Smooth duality-morph family** (from `icosa_dodeca`): a continuous 4-phase Icosahedron ↔ Dodecahedron ↔ Great Stellated Dodecahedron ↔ Great Icosahedron cycle, with truncation/cantellation duals.
- **Spike + blocker stellation CSG** (from `icosa-v3`): an independently-phased pole sweep that extrudes pyramid spikes and blunts their tips with a chopping plane.
- The brute-force 60-plane orbit approach of the original `icosahedron` source (which required `Icosahedron.kt` to generate the plane orbit on the CPU every frame) was dropped in favor of the GPU-only domain-folding technique below — it only ever covered the icosahedron's own stellations, not the icosahedron/dodecahedron duality, and its CPU dependency doesn't fit the ISF model.

### 1. Fundamental Mirror Planes
The $H_3$ Coxeter group (icosahedral symmetry $I_h$, order 120) is defined by three normalized mirror planes with dihedral angles $(\pi/5, \pi/3, \pi/2)$:
$$n_0 = (1, 0, 0)$$
$$n_1 = \left(-\frac{\phi}{2}, -\frac{1}{2}, \frac{1}{2\phi}\right)$$
$$n_2 = (0, 1, 0)$$
where $\phi = \frac{1+\sqrt{5}}{2} \approx 1.61803398875$.

### 2. Chamber Vertices & Slerp Generator $v(t)$
The corners of the fundamental spherical triangle represent the primary symmetry axes:
- **3-Fold Axis $C_3$** (Icosahedron face normal / Dodecahedron vertex): $C_3 = \text{normalize}(n_1 \times n_2) = \left(\frac{\phi - 1}{\sqrt{3}}, 0, \frac{\phi}{\sqrt{3}}\right)$
- **5-Fold Axis $C_5$** (Dodecahedron face normal / Icosahedron vertex): $C_5 = \text{normalize}(n_0 \times n_1) = \left(0, \frac{1}{\sqrt{\phi + 2}}, \frac{\phi}{\sqrt{\phi + 2}}\right)$
- **2-Fold Axis $C_2$** (Edge midpoint): $C_2 = (0, 0, 1)$

The generator vector $v(t)$ continuously slerps between $C_3$ and $C_5$:
$$v(t) = \frac{\sin((1-t)\Omega)}{\sin\Omega} C_3 + \frac{\sin(t\Omega)}{\sin\Omega} C_5,\quad \Omega = \arccos(C_3 \cdot C_5) \approx 0.652358\text{ rad}$$

### 3. Kaleidoscopic Symmetry Folding
Any raymarching sample point $p \in \mathbb{R}^3$ is folded iteratively into the fundamental chamber:
```glsl
vec3 foldH3(vec3 p) {
    for (int i = 0; i < 16; ++i) {
        p -= 2.0 * min(0.0, dot(p, n0)) * n0;
        p -= 2.0 * min(0.0, dot(p, n1)) * n1;
        p -= 2.0 * min(0.0, dot(p, n2)) * n2;
    }
    return p;
}
```

### 4. Signed Distance Field & Continuous Stellation Plane Tilting
In folded chamber space ($p' = \text{foldH3}(p)$), the generator vector $v(t)$ defines the face normal.
Its adjacent reflection normal vector $v_{\text{adj}}(t)$ (derived from $C_3$ reflected across $n_0$ and $C_5$ reflected across $n_2$) defines the sloping stellation facet:
$$C_3^{\text{adj}} = (-C_3.x, 0, C_3.z),\quad C_5^{\text{adj}} = (0, -C_5.y, C_5.z)$$
$$v_{\text{adj}}(t) = \text{slerp}(C_3^{\text{adj}}, C_5^{\text{adj}}, t)$$

The continuous stellation plane vector $v_{\text{morph}}$ tilts continuously between the flat face $v(t)$ at $s=0$ and the Kepler-Poinsot star facets $v_{\text{adj}}(t)$ at $s=1$:
$$v_{\text{morph}} = \text{normalize}(\text{mix}(v(t), v_{\text{adj}}(t), s))$$
$$SDF(p) = p' \cdot v_{\text{morph}} - h$$

- **Convex Core ($s=0$)**: Evaluates flat Platonic/Archimedean faces.
- **Kepler-Poinsot Stellations ($s=1$)**: Tilts face planes into intersecting star pyramids with exact sharp apexes at $r = h / (v \cdot v_{\text{adj}})$.
- **Smooth Emergence ($0 < s < 1$)**: Spikes grow out of the face centers with continuous facet tilting.

### 5. Independent Spike + Blocker Stellation CSG
A second stellation family shares the same `foldH3` substrate but is driven independently of `Morph`: `Spike Phase` sweeps a pole `corePole` around the $C_3$–$C_5$ arc (via a general `slerpArc(p0, p1, t)` valid for $t$ outside $[0,1]$, unlike the fixed-angle $v(t)$ generator above), which is then reflected across $n_0$ and $n_2$ to obtain two adjacent spike poles. `Spike Sharpness` tilts each spike pole from its flat core position toward the reflected (fully extruded) position, and the two resulting half-spaces are intersected (`max`) to form the spike shape. A third `blockerPole` — the same arc sampled one phase-step ahead — chops the spike tips off, with `Blocker Size` controlling how much survives:
$$SDF_{\text{spike}}(p) = \max\big(\max(d_{\text{spike1}}, d_{\text{spike2}}),\ d_{\text{blocker}}\big)$$
This is the same domain-folded CSG technique as the old `icosa-v3` source (evaluating only a handful of dot products instead of brute-forcing 60 planes), now running as one branch of `mapSDF` alongside the duality-morph family above.

### 6. Family Crossfade & Facet-Aware Coloring
`Spike Mode` linearly crossfades the two families' SDF values, edge-seam distances, and a per-family "which half-space is dominant" index (`mix(dSmooth, dSpikeFinal, mode)`, etc.), producing a continuous blend between the smooth duality morph and the spiky CSG rather than a hard switch between two shaders. The dominant-half-space index feeds a dedicated `Color Mode = 0` ("Facet Family") coloring path that assigns each active facet family its own stable hue, on top of the inherited Chamber Sectors / Depth Gradient / Normal Spectrum modes and a new animated Fresnel-driven Iridescent mode.

### 7. Multi-Layer Crystal Raymarching
- **Under-Relaxation**: Ray steps use a conservative $0.5\times$ scaling factor on miss (`t += dist * 0.5`), tuned to stay stable on the acute needle ridges the spike family can produce.
- **Front-to-Back Transparency**: Steps through transparent outer faces (`Opacity` 0.6–0.8) to accumulate color and reveal inner self-intersecting facets without depth sorting.

---

## Heavy Fractal Raymarchers (`mandelbox`, `kifs`, `mandelbulb`, `pseudo_kleinian`, `apollonian`)

Five stock ISF generators ([`library/sources/<id>/<id>.fs`](https://github.com/greenjon/liquid-lsd/tree/main/library/sources), identical copy in `src/main/resources/default_sources/`) share one structure with `icosa_h3` and `gyroid_hyperspace`: a distance-estimated raymarch, `LSD_COST` 3, `is3D` with their own `Zoom`/`RotateX/Y/Z`, orbit-trap palettes selected by `ColorMode`, a tetrahedral-difference normal, a small AO tap set and a signed `FlightSpeed`. There is no include mechanism, so each file inlines its helpers. They target an NVIDIA RTX A2000 as the floor and are desktop only: GLSL 3.30 core, no `web/sync_manifest.json` entry. Per-source derivations and known issues are in `.planning/heavy-sources-notes/<id>.md`.

Every one exposes a normalised `Quality` input that remaps to live loop counts under constant caps (`for (i = 0; i < MAX; i++) { if (i >= n) break; }`), so Quality trades fidelity for speed during a set.

| Source | Algorithm | Constant caps | Default Quality: steps / iterations / AO taps |
|---|---|---|---|
| `mandelbox` | Box fold + sphere fold + scale, running-derivative DE (`z <- s * sphereFold(boxFold(z)) + c`, `DE = norm(z) / dr`) | march 128, fold 12, AO 4 | 0.5: 88 / 9 / 2 (range 48-128 / 6-12 / 0-4) |
| `kifs` | Fold into a fundamental domain, scale about the IFS fixed vertex, per-iteration rotation, base-shape SDF / s^n; five constructions via `SurfaceType` (4 = icosahedral: three rounds of `abs` plus one H3 mirror reach the chamber, scale about `Vertex`-chosen point on the chamber edge, base = convex hull of that point's orbit) | march 112, fold 12, AO 4 | 0.5: 80 / 9 / 2 (range 48-112 / 5-12 / 0-4) |
| `mandelbulb` | Triplex power map `z^n + c` in spherical coordinates, DE `0.5 log(r) r / dr`; analytic bounding sphere skips misses | march 80, iter 10, AO 4 | 0.5: 64 / 8 / 3 (range 48-80 / 6-10 / 2-4) |
| `pseudo_kleinian` | Periodic triangle-wave slab fold, sphere inversion scale capped at `kmax`, offset, DE `(norm(p) - core) / dr` | march 120, iter 12, AO 4 | 0.33: 72 / 8 / 2 (range 48-120 / 6-12 / 1-4) |
| `apollonian` | Cell wrap, optional y twist, capped sphere inversion, same DE form | march 120, iter 12, AO 4 | 0.08: 54 / 6 / 1 (range 48-120 / 6-12 / 1-4) |

`escape_time` (2D, below) is a sixth heavy generator in the same registry but is not a raymarcher.

**`kifs_storm`** (`library/sources/kifs_storm/kifs_storm.fs`, `LSD_COST` 3, `is3D`) is a port of the first KIFS, removed in `fc1ad3f`, and deliberately breaks the rules above: no `Quality`, no bounding volume, no AO or fog, a fixed 80-step march with full steps and a 0.001 hit distance, and its own camera at `z = -3 / Zoom_`. Per level: `z = R * z`, a six-way kaleidoscope fold (`abs` on x and y, one mirror across the 60-degree line in xy, `abs` on z, softened by IQ `smin`/`smax` when `Smoothness` > 0), `z -= 2 * (FoldX, FoldY, FoldZ)`, `z *= 1 + 3 * Scale`. Distance = a blend of cube, sphere, tetrahedron, dodecahedron and truncated-icosahedron SDFs (`ShapeMorph`) over the accumulated scale. `R` is built from `FoldAngleX/Y/Z` plus per-shape symmetry angles (the old `Kifs.kt` table, now in the shader) plus `TumblePhase` (`LSD_PHASES`) at 0.5, 0.309 and 0.191 rad per unit on the three axes, each wrapped at 2 pi. Repetition fixes two bugs in the original (`mix(1e10, s, Repeat3D)` quantised y at 0 and cancelled to a 0 period, NaN, at 1): x and z always repeat, y only when `Repeat3D` is on, and the x and y lattice is offset half a cell so the camera sits in a corridor between copies. Colour is additive: IQ cosine palette `0.5 + 0.5 cos(2 pi ((2, 1, 0) t + (0.5, 0.2, 0.25)))`, `TrapGlow_ / (0.01 + trap)` crease glow and linear step-count glow, then black-to-alpha. Measured on the Intel UHD (TGL GT1) at 960x540: about 13 ms default, 22 ms with a frame-filling roll, 25 ms in a 3D lattice.

Worst case per pixel is steps x iterations estimator passes (for example 88 x 9 = 792 for the Mandelbox default, 1536 at Quality 1); rays that miss or hit early cost far less. No shader uses textures, float buffers or extra passes.

**Measured cost** (RTX A2000 Laptop GPU via PRIME offload, `GL_RENDERER` confirmed, 1920x1080, hidden GL 3.3 context, offscreen RGBA8, glFinish-timed average of several frames; indicative only, GPU clocks not locked, single deck, no compositing):

| Source | Default | Quality 1 | Quality 0 | Notes |
|---|---|---|---|---|
| `mandelbox` | 7.7 ms | 8.4 ms | 5.0 ms | closest-camera, Zoom 1, Quality 1 corners 14 to 42 ms |
| `kifs` | 4.8 ms | 5.7 ms | 2.1 ms | corners not searched; icosahedral type 5.4 / 7.4 / 2.8 ms, Zoom 1 at Quality 1 10.1 ms (2026-11-03, Menger re-measured 7.8 / 9.2 / 3.8 the same run) |
| `mandelbulb` | 5.2 ms | 5.7 ms | 4.5 ms | corners not searched |
| `pseudo_kleinian` | about 11.2 ms | 14.8 ms | 8.1 ms | everything-max corner 27.7 ms |
| `apollonian` | 8.7 ms | 27.3 ms | 7.8 ms | the earlier default 0.25 cost 15.5 ms; lowered to 0.08 for two-deck headroom |

**`escape_time`** (`library/sources/escape_time/escape_time.fs`): 2D escape-time iteration `z <- fold(z)^p + k` or relaxed Newton on `z^3 - 1`. `FractalType` picks the fold: none (Classic), `abs` (Burning Ship), conjugate (Tricorn) or Hybrid, whose `Rule` changes the fold by step parity (`abs`/conjugate/swap `x <-> y` alternating, or a three-step cycle) or by the sign of `z.x` or `z.x*z.y` (Split, Glitch; Glitch is discontinuous across the axes by design). `Plane` 0 iterates from `z0 = p` with the animated `k = c` (Julia), 1 from `z0 = 0` with `k = p` (Mandelbrot, framed per family with a fixed centre offset and 1.3x wider for the folded ones); Newton ignores it. Iteration cap `Detail` 48 to 400 under a constant `MAX_IT`; escape radius 256 for smooth colouring `n + 1 - log(log|z|)/log(p)`; Newton stops within 1e-5 of a root. `Detail` above 0.75 adds 2x2 supersampling. It supplies its own `Zoom` (0.3x to 3000x), `CenterX/Y` and `Rotation`; fp32 limits useful magnification to about 1e3 to 1e4. Measured on the RTX A2000 Laptop GPU at 1080p: Julia 0.4 ms, Newton 0.9 ms, Mandelbrot 1.5 ms at the default Detail, Julia at Detail 1 (with antialiasing) 1.2 ms; the folded Julia sets 0.3 to 0.6 ms and their Mandelbrot sets 1.5 to 4 ms (Hybrid Three-Way the slowest, 2026-12-03); interior-heavy deep views cost far more because every pixel runs the full cap.

Defaults sit inside a 60 fps budget on one deck; two heavy decks plus a crossfade is the case to watch. Zooming in until every pixel hits, or an extreme parameter set, is what pushes a source toward 30 fps. The stock audit (`StockGpuCostAuditTest`) asserts all five carry `LSD_COST` 3; it does not measure frame time.

**Volume and simulation generators** (`nebula_volume`, `reaction_diffusion`, `fluid_ink`, `lenia`). `nebula_volume` is a raymarched emission/absorption volume (`LSD_COST` 3, `is3D`, own camera): domain-warped ridged value-noise fbm with a 0 to 4 tap light march, interleaved-gradient-noise jitter and empty-space leaping, caps 72 view steps, 4 light taps and 5 octaves (default about 28 steps, 2 taps, 2 octaves). The other three are the first stock generators to use `PASSES`: persistent `FLOAT` ping-pong grids of fixed size, so cost does not depend on output resolution. Each sim sub-step is its own pass with its own persistent target (`rdA..rdD`, `lnA..lnD`, `prs1..prs4`), because two passes sharing one target would share one slot and `resizePassFBOs` would allocate it twice. A persistent target reads the most recently written buffer, so chained targets see the same frame's output. Buffers are zeroed on allocation and on resize, so each sim re-seeds itself when its state is empty and never relies on `FRAMEINDEX`. `reaction_diffusion` is 512 x 512 with 4 sub-steps per frame (Gray-Scott, 9-point Laplacian, `Du*dt` capped at 1.2), `fluid_ink` is 384 x 384 with an RK2 semi-Lagrangian velocity pass, 4 Jacobi pressure passes (warm-started across frames) and a dye pass, and `lenia` is 256 x 256 with 4 steps per frame and a 27 x 27 tap window at most. Steps are per frame, not `TIMEDELTA`-scaled, so the simulations run faster at higher frame rates. The three sims are declared `LSD_COST` 2 and show no badge. Measured on the RTX A2000 Laptop GPU at 1080p, default settings: `reaction_diffusion` about 0.5 ms, `fluid_ink` about 0.7 ms, `lenia` about 2 ms, `nebula_volume` about 17 ms (Quality 1, Detail 4, Lighting 1 about 68 ms). Known limitation: `lenia` does not reproduce the published gliding creatures; it makes bubbles, rings and stripes.

**Light generators** (`quasicrystal`, `thin_film`, `tunnel_scenes`, `video_feedback`, `hyperbolic_tiling`). These target integrated graphics and carry no `LSD_COST` tag: the absence of the browser triangle is the signal. All are 2D, so the deck View zoom and rotate apply. Four are single pass with no texture reads and a constant-bound loop (`quasicrystal` 8 gratings, `thin_film` 4 octaves, `tunnel_scenes` 3 layers, `hyperbolic_tiling` 16 folds) with a Quality input that lowers the cap. `video_feedback` is the only multipass one: a persistent 512 x 512 RGBA8 state pass plus a bilinear display pass, re-seeding itself when the buffer is empty. Measured on an Intel UHD (TGL GT1) at 1080p, one deck, defaults: about 3 to 4 ms for the single-pass sources (`thin_film` about 6 ms, `tunnel_scenes` wormhole about 5 ms) and 2 to 4 ms for `video_feedback`. All five are also web sources (`web/sync_manifest.json`), transpiled to GLSL ES 3.00 by `syncWeb`. Time-driven phases come from host-integrated `LSD_PHASES` uniforms (section 6) and are wrapped (`mod(SpeedPhase * k, period)`) so they stay precise in long sessions.

**More light generators** (`cyclic_ca`, `metaballs`, `wave_ripples`, `aurora_ribbons`, `isometric_voxels`, `halftone_matrix`, `kali_set`, `girih_stars`, `glitch_blocks`, `voronoi_cells`). Same rules as above: no `LSD_COST`, web sources, a Quality input. Only `cyclic_ca` is multipass: four chained persistent 256 x 256 RGBA8 sub-step passes plus a display pass, reseeding when the grid is empty (never `FRAMEINDEX`), with the generation rate derived from `TIMEDELTA` and capped at 4 per frame. Measured at 1080p on the Intel UHD (TGL GT1) when the GPU was otherwise idle, roughly 2x the figures in the first batch because the machine was running slower: `cyclic_ca` 4 to 5 ms, `voronoi_cells` 7 to 9, `glitch_blocks` 6 to 9, `kali_set` 10, `girih_stars` 9 to 12, `isometric_voxels` 10 to 14, `wave_ripples` 10 to 16, `aurora_ribbons` 14 to 20, `halftone_matrix` 7 to 17; `metaballs` and `harmonograph` were 19 to 27 and 22 to 26 before optimisation. `harmonograph` now evaluates its 65 curve vertices once into a 65 x 2 float strip (pass 0; row 1 holds a bounding box per chunk of 8 segments) and the display pass skips chunks outside the glow radius (about 7 ms average). `metaballs` uses a monotonic dome height with a flat-top attenuation for its shading and a default Quality of 0.3 (single sample, about 11 ms); Quality of 0.5 or more turns on 2 x 2 antialiasing, which quadruples the field evaluations.

**Voronoi Cells distance** (`voronoi_cells`, 2026-12-03). Shape 0..1 maps piecewise in log2 to a Minkowski exponent p (0 -> 0.4 four-point star, 0.3 -> 1 taxicab, 0.55 -> 2 round, 1 -> 64, as good as chessboard), divided by `2^(1/p - 1/2)` so a diagonal neighbour stays as far as under Euclid and Edge Width looks the same at every Shape. Unweighted with p <= 16, the search compares `|x|^p + |y|^p` and takes the root of F1 and F2 only (above p 16 small distances underflow to 0 and draw false cracks, so the full max-normalised form is used). Below p 1 the search is 5x5 (axis neighbours two cells away can be nearest; a 7x7 reference differs by about 180 pixels at 960x540). Weight subtracts a hashed per-site `0.45 * Weight * u` from the distance (additively weighted Voronoi; capped so no region outgrows the search). Intel UHD at 1080p, Quality 2: about 5 ms round, 11 ms at the spikiest star; Quality 3 star about 42 ms.

**Voronoi Dive** (`voronoi_dive`, 2026-12-03, `LSD_COST` 2, web source). A looping octave zoom: level i (0, 1, 2) is generation n = G + i drawn at depth x = i - f, cells per screen height `CellScale_ * K^x` (K = Depth, 2..8), turned by `Spin_ * x`. Seed (a hashed lattice offset that puts one static site exactly on the dive centre), rule, colours, opacity `levelOpacity(x)` (1 for x <= 0, 0 from 1.5) and edge strength `levelEdges(x)` (0 at -1 and from 1.5) depend only on (n, x), so when f wraps and G steps, level i + 1 becomes level i exactly; level 2 is skipped while x >= 1.5 (the first half of a generation). Painted coarse to fine: `mix(col, fill_i, opacity)`, then the level's edges (F2 - F1 in screen heights against `EdgeWidth_ * K^(-0.35 x)`). Rules: a 6-entry (Shape, Weight) table (round, taxicab, square, star, cracks, weighted) walked by Cycle or hashed by Random (never the previous one); round, taxicab and chessboard skip the pow (`metricFast`), star searches 5x5. Site orbits use a polynomial `sinTau`. Passes: a 1 x 1 persistent RGBA8 `ctrl` texel holds the 16-bit generation counter and last frame's Dive Clock byte; a fall of more than half a byte range is +1, a rise -1 (a falling ramp). With Sync on, f = Dive Clock (the stock default: TRIANGLE LFO, slope 1, morph 1, 16 beats, depth/dc 0.5, a straight rising saw); off, G and f come from `DivePhase` (Dive Speed integrated, 0.5 generations per second at 1). Ease bends f toward `1 - (1 - f)^3`, which keeps both ends. Parameter smoothing or a deck morph that slides Dive Clock across a wrap can skip or reverse a step; harmless. `VoronoiDiveTest` renders the desktop path across a wrap (seam 0.26 vs 63 for the next generation, mean difference per channel). Intel UHD at 1080p, Quality 2: 15 ms first half of a generation, 21 ms second half, star 36 to 54 ms; Quality 3 about 4x.

**Mutant Automaton** (`cyclic_mutant`). No `LSD_COST`, web source. Passes: a 2 x 1 persistent `ctrl` target (mutation counter, stamp counter, last trigger levels, this frame's mutate/stamp events, grid level and last frame's level), four chained persistent 512 x 512 RGBA8 sub-step passes and a display pass. Rule, palette and stamps are hashes of the counters, so nothing else is stored. Triggers are rising edges of the Mutate and Stamp inputs past 0.5; the stock default drives them with a 4-beat sine LFO and `audio_flux_bass`, because shaders get no beat uniform. Cells store state and the colour count they were written with; every read rescales by phase to the current count, so a rule change never reseeds. Only the active G x G corner (G = 128 << level) is simulated; pass 0 resamples at half or double resolution when the level changes, pass 1 applies stamps. Neighbour loops are fixed -3..3 with uniform early-outs. Intel UHD at 1080p, worst case (512 grid, Wildness 1, Speed 1): median 4.5 ms, p95 10 ms.

**Bit Weave** (`bit_weave`). No `LSD_COST`, web source. Passes: a 2 x 1 persistent RGBA8 `ctrl` target (texel 0: current and previous recipe index; texel 1: dissolve progress as 16 bits; A = 0 means never written) and the display pass. Cell `c = floor((uv - 0.5) * aspect * cells + scroll) + 4096` as uint, `cells = 2^(3 + 5 Cells)`, scroll from `ScrollXPhase` / `ScrollYPhase` (`LSD_PHASES`, 8 cells a second at 1, wrapped at 32768). A recipe packs `op | A << 3 | B << 6 | K << 9 | M << 13`; `v = op(c.x A, c.y B)` with op xor / or / and / mul / `(a + b) ^ (a - b)`, level `t = ((v K) mod 4096 M) / (M (1 + Warp / 2))`, fractional part (Warp 0 is exactly `(v K mod M) / M`). The 64-entry table is written between `BEGIN RECIPES` / `END RECIPES` by `scripts/bit_weave_recipes.py`, which renders every (op, A, B, K, M) combination at 128 and 256 cells in numpy with the shader's arithmetic, rejects too empty or full, flat, striped or noisy ones (zlib ratio, neighbour agreement), scores level entropy and multi-scale block variance, deduplicates within each op family and sorts by op then modulus, so neighbouring indices are related (the mul family all read as noise and has no entries; the op stays in the shader). A Recipe change starts a dissolve: a cell shows the new recipe once `((c.x ^ c.y) & 63 + 0.5) / 64 < progress`; a change mid-dissolve restarts from the current one. Coarse / Middle / Fine multiply by `mix(1, 0.3 + 1.4 mean(bits), w)` over bits `top-1..top`, `top-3..top-2` and `top-6..top-4` of v, `top = floor(log2 cells) - 1`. Cheap: integer math, no loops beyond a 16-step bit count.

**Superformula** (`superformula`). No `LSD_COST`, web source, single pass, no textures. `r(phi) = (|cos(m phi/4)/a|^n2 + |sin(m phi/4)/b|^n3)^(-1/n1)` is evaluated in log2 space (clamped to +-24) and normalised by the largest of the radii at x = 0, pi/4 and pi/2, so a spiky setting never overflows or leaves the frame; n1..n3 are log-mapped from Spike / Pinch / Bulge (Pinch and Bulge at 0.5 give 2, a circle). Clean mode evaluates one 2 pi / m sector (x = 0..pi/2) and repeats it, with a linear radius correction so the sector ends meet when a != b, so the curve always closes; a fractional m crossfades the radii of floor(m) and floor(m) + 1 over the middle 16% of the fraction. Broken uses the raw formula with phi in -pi..pi. Up to 12 copies at exponential scales; the copy positions come from `FlowPhase` and Ring Lag delays `MorphPhase` and `RotPhase` by the copy's position. Distance to the curve is `(rho - r) / sqrt(1 + (r'/r)^2)` with r' by forward difference and the slope taken at the curve (at the pixel radius it drew spokes), floored at `rho - scale` so thin spikes cast no glow rays; a copy is skipped where `rho > 2 scale + reach`. Intel UHD at 1080p: about 5 ms at the defaults, 9 ms glow, 25 ms with 12 copies and Quality 1 (2 x 2 AA). The heavy 3D version is its own source, below.

**Superformula 3D** (`superformula_3d`). `LSD_COST` 3, web source (in `heavySources`), single pass, no textures. The spherical product of two superformulas: r1(theta) around the equator (Symmetry lobes), r2(phi) pole to pole (Tiers lobes, so m2 = 2 x Tiers), with the 2D source's log2 radii, Clean sector folding and whole-count crossfade on each axis (latitude measured from the south pole so whole tier counts close at both poles). Each axis samples one lobe at 25 points once per pixel: the largest radius normalises it (the 2D source's three samples miss the peak of some bulging lobes, which then poked out of the bound) and the steepest step gives a slope bound L (|dr/dx|, times m/4 per radian, the count rounded up). The inside test has a closed form: q = (|p.xy| / r1(theta), p.z), inside when |q| < r2(atan(q.y, q.x)). That value becomes a distance lower bound: f = (|q| - r2) min(r1, 1), divided by sqrt(1 + max(local, global)), where local is (r'/r)^2 by forward difference on each axis and global is (L1^2 + L2^2) / |p|^2 plus Twist's shear (L1 x 2.4 Twist)^2; the local slope alone missed a razor fin next to a flat valley floor and left combs on fin edges. It is raised to |p| - 1.1 (the normalised shape stays inside) and joined with a core sphere of radius 0.2 so needle settings stay visible. Rays are clipped to a bounding sphere of radius 1.15 and march on the bound (step at most 1/40 of the chord, at least half a pixel), then bisect 7 times at the first sign change; the normal is the tetrahedral gradient of the same field. Quality is the step budget, 160 to 800: most rays finish in a few dozen steps, but rays grazing a spiky shape crawl and a small budget left holes. Round Poles mixes the pole curve's n2, n3 toward 2 and a / b toward 1 in log space (a circle for any n1). Twist rotates p.xy by an angle proportional to p.z before the test. Occlusion is free: valleys sit closer to the centre, so brightness follows |p|. Glass (Style 2) marches up to 4 shells laid out as in the 2D source (scale exp(gap - (1 - u) n gap), so the largest fully visible shell matches the solid; Flow moves u, Ring Lag delays each shell's morph and spin), each with its own shapes and slope bounds, and composites them front to back outermost first: a film with alpha mix(0.2 + 0.25 Thickness, 1, fresnel), so face-on is clear and grazing opaque. Interpenetrating shells composite in nesting order, not ray order; a sorted hit list made the shader much heavier to compile. Solid and Wire ignore Rings (one shell). The shell loop is bounded by n, not a constant, so it is not unrolled into four marches; even so its presence costs the single-shell styles about 10% on NVIDIA and 55% on Intel (register pressure). Rays that miss a shell's bounding sphere skip its shape setup (50 superformula samples per shell). RTX A2000 at 1080p: about 10 ms at the defaults, 16 to 20 ms very spiky, 18 to 20 ms for 3 or 4 glass shells (so Glass defaults to 2, the drop adds a third), 31 ms for 4 spiky shells. Intel UHD: about 60 ms default, 115 ms very spiky, up to 185 ms for glass. Plan: `.planning/superformula-3d-plan.md`.

**Kuramoto Field** (`kuramoto`). No `LSD_COST`, web source. The Kuramoto model on a torus with phase lag (Sakaguchi-Kuramoto), optional nonlocal coupling, noise and a global drive: `dθ/dt = ω_i + K/n Σ_j [sin(θ_j − θ_i − α) + sin α] + F sin(D − θ_i) + noise`. It is simulated in the frame that turns with the drive (`φ = θ − D`), so `Drive` and the host-integrated `PulsePhase` (`LSD_PHASES`) only rotate the display and the natural frequencies are zero-mean; `+ sin α` keeps a synchronised field from drifting with the lag. Passes: a 2 x 1 persistent `ctrl` target (kick counter, seed counter, last trigger levels, this frame's kick/reseed events, grid level and last frame's level), four chained persistent 512 x 512 RGBA8 sub-step passes and a display pass. Cells store the phase as 16 bits in R and G, rounded stochastically so slow drifts survive quantisation, and the 3 x 3 coherence `|mean e^{iθ}|` in B for the Defects view; no pass is `FLOAT`. Each pass integrates a quarter of `TIMEDELTA x Speed`, capped at `0.5 / (K (1 + 2 sin α) + F)` for stability. Coupling reads the 8 Moore neighbours plus, when Range > 1.5 cells, 16 sunflower taps out to the radius, turned per cell. ω_i is 60 % smooth value noise (8 blobs across the grid: pacemakers) and 40 % per-cell grain, hashed from the seed counter. Kicks stamp a winding-1 or 2 vortex, a vortex pair or a scrambled disc with a ragged edge. The display interpolates the phase as a unit vector (quintic bilinear), so it never jumps at the wrap. Intel UHD at 1080p: about 3 ms at the defaults, 7.6 ms at Grid 512 with full Range.

**Multipole Flow** (`multipole`). No `LSD_COST`, web source. The complex potential of N poles, `W = Σ q_k log(z − p_k)` with `q_k = s_k (1 + i b_k)`, `s_k = ±1` (Pattern, times −1 when Flip > 0.5) and swirl `b_k`. Streamlines are contours of `ψ = Im W = Σ s_k (θ_k + b_k ln r_k)`: the θ part jumps by `2π s_k` at the atan cut, so with L whole lines per 2π the lines and the line index mod L (per-line style and hue) are seamless; for that the real part of every charge stays ±1, and Order moves only positions and `b`. Dashes are cut from `φ_a = Σ s_k ln r_k`, the potential without the swirl term: single valued, rising along the flow, so they march with it for any swirl. Line, dash and dot widths come from the analytic gradients (`|∇ψ| = |W'|`, `∇φ_a`), not `fwidth`, which spikes at the cuts; lines packed tighter than a few pixels fade, and dashes too fine to draw become their average. Passes: `poles` (32 x 2 RGBA8, every frame: positions as 16 bits over [−3, 3], swirl, sign; computing the wandering poles once instead of per pixel halved the cost), `ink` (1024 x 1024 persistent RGBA8 over [−1.8, 1.8]²: semi-Lagrangian advection by `conj(W')` soft-capped near the poles plus curl-of-sines turbulence when Order < 1, exponential plus a small linear fade, dithered, single-texel speckles sprayed near every pole with hue running with time, ink inside a pole removed) and the display (lines, dotted equipotential rings, pole eyes, ink squared for contrast so the resampling haze drops). Intel UHD at 1080p: about 6.6 ms at the defaults (6 poles), 19 ms with Two Rings of 12.

**Audio visualizers** (`spectrogram`, `scope`). Light, no `LSD_COST`, on the web TV too: they read the ISF `audioFFT` / `audio` inputs (see section 7 below), which `web/audiotex.js` provides there. Both keep their state in fixed-size persistent passes and advance by `TIMEDELTA`, so speed is per second, not per frame. No pass is `FLOAT`: the web renders FLOAT passes as RGBA8 when the browser lacks `EXT_color_buffer_float`, so every stored number is 8-bit-safe.
- `spectrogram`: a 1x1 `headState` pass holds the write head as a column position wrapped at 512, stored as byte values (column / 32, column % 32, fraction); last frame's head is recomputed from this frame's step (`headStep()`, identical in every pass); a 512 x 512 RGBA8 `history` ring takes the current spectrum in every column the head entered this frame, and the column it is still inside keeps the peak (so a slow scroll keeps every transient). The display reads two adjacent columns for a smooth sub-column scroll and maps screen frequency to a bin through a linear-to-log blend (bins 1.5 to 512 x Range). Floor and Gain do the level mapping; the texture is not auto-gained.
- `scope`: a non-persistent 1x1 `trigger` pass finds the first rising zero crossing in the first 256 waveform samples (stored as index / 255); a persistent 1024 x 1024 RGBA8 `trails` pass inverse-warps the previous frame (zoom, rotation, sine warp), fades it, screen-blends the trace in at 0.45 and dithers against 8-bit stall; the display upsamples the trails and draws the current trace again at full resolution. The trace is a distance field: `|y - h(x)| / sqrt(1 + h'^2)` (lines) or the radial equivalent with the slope measured at the ring radius (rings; at the pixel radius it drew spokes near the centre). The waveform gets a 5-tap binomial low-pass (Smoothing = tap spacing). Hue cycling is an `LSD_PHASES` phase.
- Defaults were tuned on real music (a synthetic test signal reads much quieter): Spectrogram Floor 0.6 / Gain 0.2.

**Stock registration touchpoints** for a new stock source: `VisualSourceRegistry.DEFAULT_SOURCE_IDS`, a shipped default `src/main/resources/stock_defaults/sources/<id>.json` (knobs and audio response) + `GeneratorDefaultsTest.stockInputNames`, `SourceDocRegistry` (description plus `"<id>/<Param>"` tooltips), the `StockGpuCostAuditTest` heavy allowlist, `Source3DModeTest`, the licence and provenance rows, and the user-guide pages. Both `.fs` trees must be identical (`diff -rq library/sources src/main/resources/default_sources`).

---

## Video Recording & Deterministic Offline Studio

Liquid LSD includes both a zero-lag live capture pipeline and a sample-accurate offline rendering studio in the `llm.slop.liquidlsd.export` package.

### 1. Zero-Copy DMA Readback (`PboReadbackPipeline`)
- **Ping-Pong PBO Ring Buffer**: Uses two `GL_PIXEL_PACK_BUFFER` objects. While PBO $A$ is mapped into CPU memory via `glMapBufferRange(GL_READ_ONLY)`, PBO $B$ executes an asynchronous GPU DMA transfer via `glReadPixels(..., 0)`.
- **Direct Memory Copy**: Frame transfers use direct C-pointer block copies (`MemoryUtil.memCopy`) to eliminate CPU overhead on Thread 0. Vertical flipping is delegated to the FFmpeg filter graph (`-vf vflip`).

### 2. Live Session Recording (`RealtimeRecorder`)
- **Background Frame Queue**: Bounded `ArrayBlockingQueue<ByteBuffer>(10)` prevents frame capture from stalling the main OpenGL render loop. If disk I/O stalls, frames are cleanly dropped with a live HUD counter and percentage indicator.
- **Lock-Free Zero-Allocation Audio Tapping**: Live audio blocks from `AudioEngine.processAudio` are captured into a pre-allocated pool of `AudioBlock` instances via a lock-free, wait-free Single-Producer Single-Consumer (`SpscQueue`) ring buffer without heap allocations or mutex acquisitions on the real-time audio thread. Audio is written to a temporary PCM WAV file on a background worker thread and losslessly remuxed with FFmpeg (`-c:v copy -c:a aac -b:a 320k`) upon stopping.
- **Live REC Tally Badge**: Pulsing red record badge overlaid directly on the master preview monitor with elapsed timer (`REC MM:SS`).

### 3. Deterministic Time Virtualization (`TimeSource`)
- **Central Time Authority**: All shaders (`uTime`), `CVRegistry` evaluators, `PhaseIntegrators`, `FlameEngine` and `Mixer` query `TimeSource.getTimeSec()` and `TimeSource.getTimeNanos()`.
- **Offline Simulation Clock**: During `OfflineRenderStudio` passes, `TimeSource.setSimulatedTime(subFrameTimeSec, subFrameDt)` is set before stepping DSP analysis and deck rendering, guaranteeing sample-accurate synchronization between audio frequencies and visual animations regardless of rendering speed.

### 4. Offline Render Studio (`OfflineRenderStudio`)
- **Frame-Accurate Stepping**: Iterates frame-by-frame on Thread 0 while yielding to GLFW events.
- **Multi-Pass Motion Blur (`AccumulationBuffer`)**: Supports up to 8x temporal super-sampling, blending sub-frame passes to generate cinematic motion blur.
- **Automatic Encoder Prioritization & Fallback**: Automatically probes and prioritizes hardware encoders (`h264_nvenc`, `h264_qsv`) with transparent fallback to software encoders (`libx264`, `libx265`, `prores_ks`).

---

## Desktop-to-Web Shader & Asset Synchronization

To ensure continuous parity between desktop visual sources and the browser-based WebGL2 visualizer (`web/`), an automated synchronization subsystem tracks file changes and translates shader dialects.

### 1. Dialect Conversion
- **GLSL 3.30 Core $\rightarrow$ WebGL2 (GLSL ES 3.00)**:
  - Desktop shaders in `src/main/resources/shaders/` and the folder sources' `shader.frag` use `#version 330 core`; the ISF sources (`library/sources/<id>/<id>.fs`) carry no `#version` line.
  - The synchronization tool turns `#version 330 core` into `#version 300 es\nprecision highp float;` (or prepends that header when there is no `#version`) and drops uniform initialisers, which ES 3.00 rejects, writing to `web/shaders/`.
- **Sole Source of Truth**: Shaders and visual sources should always be authored in desktop directories; running `./scripts/sync_web.py --apply` or `./gradlew syncWeb` mechanically updates the web client.

### 2. Algorithmic Drift Tracking
- For procedural geometry and math modules (`Evaluators.kt` $\rightarrow$ `web/evaluator.js`), `web/sync_manifest.json` tracks SHA-256 hashes.
- Whenever a desktop Kotlin algorithm is modified, running `./scripts/sync_web.py --check` or `./gradlew checkWebSync` alerts the developer to review and update the JavaScript equivalent. Once verified, `./scripts/sync_web.py --mark-synced <target>` records the updated hash.

---

## Flexible ISF Directory Architecture, Role Auto-Detection & Asset Resolution

Liquid LSD scans arbitrary user-specified directories for Interactive Shader Format (ISF) assets without forcing files into rigid `Generators/`, `Filters/`, or `Transitions/` folders.

### 1. Role Auto-Detection via JSON `INPUTS`
Shaders are classified dynamically by parsing their ISF JSON header and inspecting image inputs:
- **0 Image Inputs**: Auto-detected as **Generator** (`ISFAssetType.GENERATOR`), loaded into `VisualSourceRegistry`.
- **1 Image Input**: Auto-detected as **Filter** (`ISFAssetType.FILTER`), loaded into `ISFFilterRegistry`.
- **2+ Image Inputs** (or 1 image input with explicit `progress` transition parameter): Auto-detected as **Transition** (`ISFAssetType.TRANSITION`), loaded into `ISFTransitionRegistry`.

### 2. Folder Hierarchy Preservation
- Relative subfolder structures (e.g., `PackName/Subfolder/shader.fs`) are captured in `ISFAsset.folderPath` and mirrored into `categories` tags.
- The unified browser (`BrowserPane`) shows these folders as tree entries under each section and searches the folder names and custom tags along with the shader name.

### 3. Respecting Relative Assets (`IMPORTED`)
- Shaders remain in their original directories during execution.
- Shaders declaring static lookup tables, noise textures, or auxiliary assets in `IMPORTED` (using either JSON Object or JSON Array syntax) have their paths resolved relative to the shader's parent folder (`baseDir`).
- `ISFParser.buildGLSLFragmentShader` automatically injects `uniform sampler2D <name>;` declarations for all declared imported textures.
- `ISFTextureLoader` decodes image files into OpenGL 2D textures on Thread 0 via STBImage (`stbi_load`). During execution, pre-resolved texture units are bound with zero allocations per frame on the render thread.



### 4. Discrete (stepped) inputs
A parameter can declare a step set (`ModulatableParameter.steps` / `labels`); `evaluate()` snaps its result to the nearest step while `baseValue` stays continuous, so knobs, LFOs, audio, macros, MIDI and OSC all land on a valid value.
- `long` / `int` inputs: steps come from `VALUES` (or the whole-number `MIN..MAX` span), labels from `LABELS` when there is one per step. `bool` has 2 steps.
- `float` inputs that are really discrete take the optional Liquid LSD key `"STEP"` (for example `"MIN": 2, "MAX": 24, "STEP": 1`). The shader still receives a float uniform; other ISF hosts ignore the key. `(MAX-MIN)/STEP` must be a whole number, otherwise `STEP` is ignored and a warning is logged.
- Integer uniforms are rounded, not truncated, before they reach the shader.

### 5. GPU cost tag (`LSD_COST`)
`ISFHeader.LSD_COST` (optional Liquid LSD key, 1-3) is the author's declaration of how heavy a shader is; `ISFHeader.gpuCost` clamps it to 0-3 (0 = undeclared). The stock browser catalogs (`BrowseCatalogs`) copy it into `AssetItem.gpuCost` for stock generators and filters, and `PresetListPanel.rowSelectable(..., gpuCost, ...)` draws the heavy-GPU badge for cost 3 (`GPU_COST_HEAVY`), with `GPU_COST_TIP` in the tooltip. It is static metadata, not a measurement. Bundled sources live in `library/sources/` (the build copies them over `default_sources`), so tag both copies. `StockGpuCostAuditTest` checks range and the heavy set.

### 6. Integrated phases (`LSD_PHASES`)
A shader must never compute motion as `TIME * Speed`: when Speed changes, that product moves by `TIME` times the change, and `TIME` is the seconds since the app started, so an hour into a set even a small wobble of Speed (an LFO, audio, a knob, a morph) jumps the picture, and a modulated speed jumps it every frame. Instead the ISF header declares phases the host integrates, `"LSD_PHASES": { "FlightPhase": ["FlightSpeed"], "ShearPhase": ["Speed", "Shear"] }`: each key becomes a `uniform float` (declared by `ISFParser`) whose value is the running sum of the product of the listed inputs times the frame time. The shader uses `FlightPhase * 1.5` where it had `TIME * FlightSpeed_` (the input's scale factor moves across unchanged; an affine rate such as `0.5 + Rate * 23.5` becomes `0.5 * TIME + 23.5 * RatePhase`). A rate change then changes the slope, never the position.
- `PhaseIntegrators` (one per `ISFVisualSource` instance and per `ISFFilter`, so per deck and per FX slot) advances in `setupUniforms` / `render` from `TimeSource`, so offline export is deterministic. The first frame starts each phase at `rate * TIME`, where `TIME * rate` would have put it, so a freshly loaded source looks as it always did. A step longer than `MAX_STEP_SEC` (0.25 s), such as a deck that was not rendered for a while, counts as 0.25 s.
- Products cover a rate that another input scales (`dynamic_spiral` integrates Speed, Speed x WaveAmp and Speed x Shear). An input inside a non-linear function of the phase (`cos(WaveFreq * n) * phase`) can still jump; no stock preset modulates one.
- Every stock source and filter with a rate input is converted. `cyclic_ca` keeps `floor(TIME * rate) - floor((TIME - dt) * rate)`: both terms use the current rate, so it only counts generations and never jumps. A fixed rate (`TIME * 0.3`) is fine.
- The rate uniform itself is often no longer referenced, so the GLSL compiler drops it and `Shader` logs one "Uniform not found" warning for it; harmless.
- `web/isf.js` mirrors this (`advancePhases`, state in `ISFState.phases`, reset when the program changes). The web rotation gate (`web/tools/reactivity.test.mjs`) lets presets modulate a rate input only when its shader integrates it.

LFOs and sequencers clocked in seconds or frames had the same bug (`clock / period`); see `ClockAnchors` in [modulation.md](modulation.md#genunit).

### 7. Audio inputs and third-party compatibility
Checked against the Vidvox ISF-Files "Audio Visualizer" shaders (`ISFAudioCompatTest` covers each point):
- **`audio` / `audioFFT` inputs** are bound under the shader's own input name (`fftImage`, `waveImage`, ...) by `ISFAudioInputs`: `audioFFT` to `AudioTexture.isfFftTextureId`, `audio` to `isfWaveTextureId`, both 512x1 (the ISF spec's one image per input, one row per channel; the analysis is mono, so every channel reads the same row). An input literally named `audioFFT` gets the 1-row texture too, overriding the stacked Shadertoy one. `MAX` is not applied; shaders read the width with `IMG_SIZE`. Sources bind in `Renderer.render` through `ISFVisualSource.applyOverBuiltins`, FX in `ISFFilter.render` / `renderTransition` through `AudioTexture.active`. `ISFFilter` makes no knob for these inputs.
- **Texture units:** the three audio textures sit on fixed units 13-15 (`AudioTexture.UNIT_*`), clear of the pass, import and input-image units that count up from 0.
- **`MIN` > `MAX`** is treated as swapped (some published files declare it; other hosts accept it). Before, `evaluate()` threw on the empty range.
- **Built-in names:** the renderer sets scalars by fixed names (`time`, `mouse`, `resolution`, ...). `Shader` records its sampler uniforms at link and its float/vector setters skip them, so a pass target called `time` no longer raises `GL_INVALID_OPERATION`; a declared scalar input that shares a built-in's name is set again after the built-ins, so the shader's own input wins.
- **Intermediate passes render unblended** (`ISFVisualSource.renderTopology`); only the final pass uses the deck's blend state. A pass that wrote alpha < 1 into its own target (Radial Spectrogram's 1x1 running time) used to blend with the old value and never advance. The five stock multipass sources render pixel-identical either way.
- Shadertoy shaders reading `iChannel0` (`texture(..., vec2(x, 0.25))` or `texelFetch(..., ivec2(x, 0), 0)`) already worked. Its FFT reads dimmer than on Shadertoy (WebAudio maps -100..-30 dB; ours -80..0 dB full scale): left as is for now.
- The web player mirrors this: `web/audiotex.js` (a port of `SpectrumAnalyzer` plus the three textures, R16F) and `renderISF` binding the same names; see [web_subsystem.md](web_subsystem.md).

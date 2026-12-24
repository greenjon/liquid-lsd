# Shaders License Audit Log

This document tracks the licensing, authorship, and commercial distribution rights for all Interactive Shader Format (ISF) visual shaders, filters, and generators bundled with **Liquid LSD**.

---

> **Fractal Flame.** Release builds do not include the Fractal Flame code (owner's decision 2026-12-03, pending the provenance questions in `docs/developer/clean_room_provenance.md`); the code remains in the public source repository. It is built with `-Pflames=true`.

---

## Licensing Policy
To preserve the right to commercially distribute or monetize Liquid LSD:
1. **Permissive Licenses Only**: All bundled shaders must use permissive licenses (MIT, BSD-2/3-Clause, Apache 2.0, CC0 / Public Domain) or be original cleanroom implementations.
2. **Strictly Prohibited**: No shaders under copyleft (GPL/LGPL/AGPL), non-commercial licenses (CC-BY-NC), or all-rights-reserved copyright may be bundled.
3. **Attribution Preservation**: Copyright notices and original author attributions are preserved in the shader header metadata (`CREDIT`).

---

## Bundled Image Filters (FX)

| Filter Name | File Path | Origin / Credit | License | Commercial Viability | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Kaleidoscope** | `default_filters/kaleidoscope.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Multi-axis polyhedral folding with aspect-ratio preservation and mirror boundary reflection. |
| **Wallpaper** | `default_filters/wallpaper.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Lattice tiling in all 17 wallpaper groups: each pixel is folded into the group's fundamental domain (mirrors, glides, 2/3/4/6-fold turns) and samples a window of the input with mirror-wrap. |
| **Gasket** | `default_filters/gasket.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Poincaré-disk tiling of the input: dihedral mirror folds and repeated inversion in a circle orthogonal to the rim (the (2,P,Q) reflection triangle), with Bend and Twist to break the tiling, a disk Möbius drift and a footprint fade near the rim. |
| **Radial Blur** | `default_filters/radial_blur.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Stochastic dithered multi-tap radial zoom blur eliminating concentric stepping rings. |
| **RGB Split** | `default_filters/rgb_split.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Dual-mode chromatic aberration: 3-tap discrete RGB glitch and 12-tap spectral lens dispersion. |
| **Polar Tunnel** | `default_filters/polar_tunnel.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Aspect-preserving logarithmic polar coordinate tunnel with spiral twist and singularity depth fog. |
| **Color Levels** | `default_filters/color_levels.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Perceptual Oklab color grading (Oklab by Björn Ottosson, Public Domain) with ACES filmic rolloff and dither. |
| **Gradient Map** | `default_filters/gradient_map.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Multi-stop perceptual gradient duotone colorizer with cosine palettes (Inigo Quilez, MIT/Public Domain) and phase cycling. |
| **Directional Blur** | `default_filters/directional_blur.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Stochastic dithered motion blur with angle, exponential decay, and streak diffusion. |
| **Wave Displace** | `default_filters/wave_displace.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Dual-mode fluid displacement: Cartesian cross-waves and concentric circular droplet ripples with mirror boundary wrap. |
| **Pixelate** | `default_filters/pixelate.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Multi-lattice aspect-preserving pixelation (Square, Diamond, Hexagonal Honeycomb) with retro color depth quantization. |
| **Retro CRT** | `default_filters/retro_crt.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Analog CRT simulation with barrel tube curvature, RGB phosphor triad sub-pixel mask, and scanline raster. |
| **Pinch Bulge** | `default_filters/pinch_bulge.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Aspect-preserving spherical lens deformation with cubic Hermite smoothstep falloff (Bulge vs Pinch). |
| **Neon Edge** | `default_filters/neon_edge.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Directional Sobel edge detection with angle-to-hue glowing neon palettes (Cyber Rainbow, Cyan/Pink, Acid Green, Flame). |
| **Luma Displace** | `default_filters/luma_displace.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | 2D surface normal gradient refraction simulating liquid marbling and melting glass with chromatic dispersion. |
| **Video Strobe** | `default_filters/video_strobe.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Multi-mode rhythmic strobe and persistent freeze gate with beat flash modes and duty cycle modulation. |
| **Fluid Smear** | `default_filters/fluid_smear.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Persistent 2-pass fluid curl-noise advection simulating organic liquid melting and viscous paint smearing. |
| **Thermal Scanner** | `default_filters/thermal_scanner.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Tactical FLIR thermal camera and military night vision optics with heat bloom, sensor grain, and optic vignette. |
| **Mirror Sphere** | `default_filters/mirror_sphere.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raytraced 3D chrome mirror sphere reflecting the visual environment with surface normals, Fresnel rim glow, and specular glints. |
| **Halftone** | `default_filters/halftone.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Authentic 4-plate CMYK lithographic screen angles with anti-aliased dot rosettes, monochrome halftone, and paper texture. |
| **Anamorphic Streak** | `default_filters/anamorphic_streak.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Cinematic anamorphic horizontal exponential glare streak with chromatic dispersion and starburst cross-flare. |
| **VHS Glitch** | `default_filters/vhs_glitch.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Authentic magnetic VHS videotape degradation with tracking jitter, head-switching bar, Y/C chrominance delay, and RF static. |
| **Vortex Swirl** | `default_filters/vortex_swirl.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Logarithmic gravitational accretion vortex swirl with aspect-ratio preservation, smooth Hermite falloff, and angular dispersion. |
| **Faceted Glass** | `default_filters/faceted_glass.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Dynamic cellular Voronoi crystal gem facets with 3D prism refraction, surface normal glints, and bevel highlights. |
| **3D Elevation** | `default_filters/3d_elevation.fs` | Liquid LSD Engine | MIT | Approved | Displaces image vertices into a 3D isometric plane with pitch/yaw/roll camera rotation. |
| **Bloom** | `default_filters/bloom.fs` | Liquid LSD Engine | MIT | Approved | Multi-pass bright-threshold isolation with separable horizontal/vertical blur passes. |
| **Feedback** | `default_filters/feedback.fs` | Liquid LSD Engine | MIT | Approved | Multi-pass persistent feedback loop with transform, zoom, and rotation. |
| **Invert** | `default_filters/invert.fs` | Liquid LSD Engine | MIT | Approved | Fast color inversion filter. |
| **Luma Key** | `default_filters/luma_key.fs` | Liquid LSD Engine | MIT | Approved | Luminance-based alpha masking filter. |

---

## Bundled Visual Sources (Generators)

| Source Name | File Path | Origin / Credit | License | Commercial Viability | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Dynamic Spiral** | `library/sources/dynamic_spiral/dynamic_spiral.fs` | Liquid LSD Engine | MIT | Approved | Procedural phyllotaxis and logarithmic spiral generator with audio modulation. |
| **Icosa H3** | `library/sources/icosa_h3/icosa_h3.fs` | Liquid LSD Engine | MIT | Approved | Raymarched hyperbolic icosahedral geometry. |
| **Mandala** | `library/sources/mandala/shader.frag` | Liquid LSD Engine | MIT | Approved | Procedural rotating kaleidoscopic mandala generator. |
| **Mandelbox** | `library/sources/mandelbox/mandelbox.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched Mandelbox (box fold, sphere fold, scale) with a running-derivative distance estimate and orbit-trap colouring, derived from the defining mathematics; no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **KIFS** | `library/sources/kifs/kifs.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched kaleidoscopic IFS fractal (Menger, Sierpinski, octahedral, mixed, icosahedral) with per-iteration rotation, orbit-trap colouring and self-similar flight; textbook IFS mathematics, no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **KIFS Storm** | `library/sources/kifs_storm/kifs_storm.fs` | Liquid LSD Engine | MIT | **To confirm** | Port of the project's first KIFS (commits `144f22e` to `164b474`, removed in `fc1ad3f`): per-level rotation before a six-way kaleidoscope fold, morphing base-shape SDFs, orbit-trap neon. Helper functions (`smin`/`smax`, cosine palette, box and sphere SDFs) follow Inigo Quilez's published articles. Not a clean-room rewrite; see `docs/developer/clean_room_provenance.md`. GPU-heavy (`LSD_COST` 3). |
| **Mandelbulb** | `library/sources/mandelbulb/mandelbulb.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched Mandelbulb from the published triplex power map and distance estimate; own implementation, no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **Pseudo Kleinian** | `library/sources/pseudo_kleinian/pseudo_kleinian.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched Kleinian-style fractal: periodic mirror fold plus capped sphere inversion with a distance estimate derived from the mathematics of reflection and inversion groups; no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **Apollonian** | `library/sources/apollonian/apollonian.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched Apollonian-style sphere gasket: lattice wrap plus capped sphere inversion with a distance estimate derived from the mathematics of sphere packings; no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **Escape Time** | `library/sources/escape_time/escape_time.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | 2D escape-time fractals (Classic, Burning Ship, Tricorn and hybrid fold mixes as Julia or Mandelbrot sets; relaxed Newton on z^3 - 1) from the defining iterations, with smooth escape-count and orbit-trap colouring; no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **Nebula Volume** | `library/sources/nebula_volume/nebula_volume.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched emission/absorption volume through domain-warped ridged value-noise fbm with a light march and starfield; standard volume-rendering mathematics, own hash, no third-party shader code. GPU-heavy (`LSD_COST` 3). |
| **Reaction Diffusion** | `library/sources/reaction_diffusion/reaction_diffusion.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Gray-Scott reaction-diffusion on a persistent 512 x 512 float grid (4 sub-steps per frame) from the published equations; own seeding and relief rendering, no third-party shader code. `LSD_COST` 2 (no badge). |
| **Fluid Ink** | `library/sources/fluid_ink/fluid_ink.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Stable-fluids ink on a persistent 384 x 384 float grid (semi-Lagrangian advection, Jacobi pressure projection, vorticity confinement) from the published method; own emitters, noise and rendering, no third-party shader code. `LSD_COST` 2 (no badge). |
| **Lenia** | `library/sources/lenia/lenia.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Single-channel Lenia continuous cellular automaton on a persistent 256 x 256 float grid from the published kernel and growth formulas; own seeding and rendering, no third-party shader code. `LSD_COST` 2 (no badge). |
| **Quasicrystal** | `library/sources/quasicrystal/quasicrystal.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Sum of 5 to 8 rotated cosine gratings with drifting phases (quasi-periodic interference), cosine palettes. |
| **Thin Film** | `library/sources/thin_film/thin_film.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Thin-film interference colours from a flowing domain-warped noise height field, with a specular sheen. |
| **Tunnel Scenes** | `library/sources/tunnel_scenes/tunnel_scenes.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Analytic ray-plane and ray-cylinder tunnel scenes (grid, Truchet, polygonal wormhole) with no ray marching. |
| **Video Feedback** | `library/sources/video_feedback/video_feedback.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Video-feedback loop on a persistent 512 x 512 frame with zoom, rotation, drift, decay and seed shapes. |
| **Hyperbolic Tiling** | `library/sources/hyperbolic_tiling/hyperbolic_tiling.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Poincare-disk {P,Q} tiling by Coxeter-triangle mirror folds and circle inversion. |
| **Cyclic CA** | `library/sources/cyclic_ca/cyclic_ca.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Cyclic cellular automaton on a persistent 256 x 256 grid (Moore, von Neumann and extended neighbourhoods). |
| **Mutant Automaton** | `library/sources/cyclic_mutant/cyclic_mutant.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Cyclic cellular automaton whose rule mutates on a trigger without reseeding, with pinwheel, ring and static stamps and a 128 / 256 / 512 grid. |
| **Kuramoto Field** | `library/sources/kuramoto/kuramoto.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Kuramoto coupled-oscillator field on a persistent grid with phase lag, nonlocal coupling, noise, drive and kick stamps. |
| **Multipole Flow** | `library/sources/multipole/multipole.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Field lines of a ring of complex log poles (sources, sinks, swirls) with marching dashes, equipotential dots and advected ink. |
| **Metaballs** | `library/sources/metaballs/metaballs.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | 2D metaball field from 4 to 12 orbiting balls with shaded, contour, neon and two-tone styles. |
| **Bit Weave** | `library/sources/bit_weave/bit_weave.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Integer bit-operation pixel patterns (x XOR y and friends, modulo a small number) from a curated recipe table, with a bit-ordered dissolve between recipes. |
| **Superformula** | `library/sources/superformula/superformula.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Gielis superformula shape as 1 to 12 nested echo copies with fill, outline and glow styles. |
| **Superformula 3D** | `library/sources/superformula_3d/superformula_3d.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Raymarched Gielis supershape (two superformulas) with solid, wire and glass (nested shells) styles, twist and per-lobe colour. |
| **Wave Ripples** | `library/sources/wave_ripples/wave_ripples.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Interference of 2 to 8 travelling circular waves from orbiting sources. |
| **Aurora Ribbons** | `library/sources/aurora_ribbons/aurora_ribbons.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Layered aurora curtains over a starfield, with mountain and water-reflection options. |
| **Isometric Voxels** | `library/sources/isometric_voxels/isometric_voxels.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Isometric cube field with analytic per-layer occlusion. |
| **Halftone Matrix** | `library/sources/halftone_matrix/halftone_matrix.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Procedural halftone, LED-matrix, line-screen and CMYK-screen dot generator. |
| **Kali Set** | `library/sources/kali_set/kali_set.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | 2D inversion-fold (Kali family) fractal with orbit-trap colouring. |
| **Girih Stars** | `library/sources/girih_stars/girih_stars.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Girih / Hankin strapwork on square, hexagonal and 4.8.8 lattices via wallpaper-group folding. |
| **Glitch Blocks** | `library/sources/glitch_blocks/glitch_blocks.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Procedural glitch generator (block displacement, tearing, RGB split, posterise). |
| **Voronoi Cells** | `library/sources/voronoi_cells/voronoi_cells.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Animated Worley / Voronoi cells with F1 and F2 shading styles; continuous Minkowski distance (stars to squares) and weighted sites. |
| **Voronoi Dive** | `library/sources/voronoi_dive/voronoi_dive.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Endless zoom into nested Voronoi cells, a new distance rule per generation, beat-synced. |
| **Spectrogram** | `library/sources/spectrogram/spectrogram.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Scrolling spectrogram of the live audio in a 512-column ring buffer. |
| **Scope** | `library/sources/scope/scope.fs` | Liquid LSD Engine (Cleanroom) | MIT | Approved | Audio oscilloscope (waveform or spectrum trace) in a zoom / rotate / warp feedback loop. |
| **Celestial Engine** | `library/sources/celestial_engine/celestial_engine.fs` | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom procedural visual sources"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Flower of Life folding, harmonic interference rings, torus knot stereographic projection and moire fringes. |
| **Chladni Cymatics** | `library/sources/chladni_cymatics/chladni_cymatics.fs` | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20; fully rewritten e9cbbee, 7516ac8, 5d628ff (2026-11-15), see the ledger row | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Sand on the nodal lines of a square plate, round (Bessel) plate or water dish, with Pitch Follow. Maths: plate modes, Bessel functions, Chladni's law (textbook physics); no third-party shader recorded. |
| **Domain Warp Fluid** | `library/sources/domain_warp_fluid/domain_warp_fluid.fs` | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Domain-warped fluid with multi-scale curl noise, vorticity, specular normals and iridescent marbling. |
| **Gyroid Hyperspace** | `library/sources/gyroid_hyperspace/gyroid_hyperspace.fs` | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Raymarched triply periodic minimal surfaces (Gyroid, Schwarz P, Neovius) with morphing and camera flight; GPU-heavy (`LSD_COST` 3). |
| **Hyper Slice** | `library/sources/hyper_slice/hyper_slice.fs` | Liquid LSD (header CREDIT); added 159db62 2026-08-25 (before the ledger existed); basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Raymarched 3D cross-section through 4D 120-cell and 600-cell polychora by H4 Coxeter domain folding; GPU-heavy (`LSD_COST` 3). |
| **Fractal Flame** | `library/sources/fractal_flame/shader.frag` (tone-map pass; the genome and chaos game are Kotlin, `FlameGenome`, `FlameSource`) | Draves and Reckase, "The Fractal Flame Algorithm"; see Algorithm Credits below and `docs/developer/clean_room_provenance.md` (shader added f53bd84 2026-10-10) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Log-density tone mapping with mip-based density-estimation blur. Not in release builds (built only with `-Pflames=true`). Variations 46-48 and 49-97 have open ledger items. |

---

## Bundled Transitions

| Transition Name | File Path | Origin / Credit | License | Commercial Viability | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linear Crossfade** | `default_transitions/linear_crossfade.fs` (web copy `web/shaders/transitions/linear_crossfade.fs`) | Liquid LSD (header CREDIT); file added c5f1d64 2026-09-09, reworked c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Smooth, linear and equal-power mixes. |
| **Cyber Datamosh** | `default_transitions/cyber_datamosh.fs` (web copy `web/shaders/transitions/cyber_datamosh.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Glitch envelope peaking at the crossfade midpoint. |
| **Film Burn** | `default_transitions/film_burn.fs` (web copy `web/shaders/transitions/film_burn.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Value-noise burn. |
| **Kinetic Zoom** | `default_transitions/kinetic_zoom.fs` (web copy `web/shaders/transitions/kinetic_zoom.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Deck A rushes toward the camera, deck B swoops in from wide. |
| **Liquid Displacement** | `default_transitions/liquid_displacement.fs` (web copy `web/shaders/transitions/liquid_displacement.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Luminance-derived displacement with a wave envelope. |
| **Luminous Flash** | `default_transitions/luminous_flash.fs` (web copy `web/shaders/transitions/luminous_flash.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Smoothstep crossfade with a Gaussian flash at the midpoint. |
| **Noise Dissolve** | `default_transitions/noise_dissolve.fs` (web copy `web/shaders/transitions/noise_dissolve.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Domain-warped noise dissolve. |
| **Vortex Swirl** | `default_transitions/vortex_swirl.fs` (web copy `web/shaders/transitions/vortex_swirl.fs`) | Liquid LSD (header CREDIT); added c7ed16e 2026-09-20, whose message calls the batch "cleanroom"; per-shader basis not recorded (**To confirm**) | Unlabelled (no LICENSE key; see audit L7-1) | Pending L7-1 | Swirl angle peaking at the midpoint. |

---

## Algorithm Credits

- **Mandelbox** (`mandelbox`): the construction (box fold, sphere fold and scale applied to a point and iterated) was introduced by Tom Lowe (known as Tglad), around 2010. Only the published definition is used; the shader was written from the mathematics and no code of his or anyone else's was used.
- **Mandelbulb** (`mandelbulb`): the triplex power map in spherical coordinates is due to Daniel White and Paul Nylander (2009). Only the published formulas are used; no shader code was copied.
- **Orbit traps** (`escape_time`, `mandelbox`, `mandelbulb`, `kifs`, `pseudo_kleinian`, `apollonian`): the colouring idea of recording an orbit's closest approach to a chosen set is due to J. C. Hart.
- **Apollonian and Kleinian structures** (`apollonian`, `pseudo_kleinian`): the sphere packings of Apollonius of Perga and F. Soddy, and the reflection and inversion groups of Poincare and Klein, are textbook mathematics; the shaders were derived from them directly.
- **KIFS** (`kifs`): iterated function systems (Menger sponge, Sierpinski tetrahedron) and the icosahedral reflection group H3 (Coxeter) are textbook mathematics; no third-party shader code was used.
- **Reaction Diffusion** (`reaction_diffusion`): the Gray-Scott model is due to P. Gray and S. K. Scott, and the pattern map to John E. Pearson (1993). Only the published equations and the commonly published (feed, kill) regimes are used; no shader code was copied.
- **Fluid Ink** (`fluid_ink`): the stable-fluids method is due to Jos Stam (1999); vorticity confinement to Fedkiw, Stam and Jensen (2001). Only the published method is used; no shader code was copied.
- **Lenia** (`lenia`): the continuous cellular automaton is due to Bert Wang-Chak Chan (2019). Only the published kernel and growth formulas are used; no code was copied.
- **Quasicrystals** (`quasicrystal`): the sum of cosine plane waves with 5-fold or higher rotational symmetry as a model of quasi-periodic order is due to de Bruijn (1981) and the physics of quasicrystals (Shechtman 1984). Only the mathematics is used.
- **Thin-film interference** (`thin_film`): the optical path difference 2 n d cos(theta) is textbook optics.
- **Hyperbolic tilings** (`hyperbolic_tiling`): Coxeter reflection groups and the Poincare disk model are textbook mathematics; no code was copied.
- **Cyclic cellular automata** (`cyclic_ca`, `cyclic_mutant`): the cyclic CA is due to David Griffeath and colleagues (1990s), and the Hodgepodge machine to Gerhardt and Schuster (1989). Only the published rules are used.
- **Coupled oscillators** (`kuramoto`): the Kuramoto model (Kuramoto 1975), its phase-lag form (Sakaguchi & Kuramoto 1986) and nonlocal coupling (Kuramoto & Battogtokh 2002). Only the published equations are used.
- **Potential flow** (`multipole`): the complex potential of point sources and vortices, W = sum q log(z - p), is textbook fluid dynamics and electrostatics. The idea came from watching a video by another artist (tkz, "HEXAPOLE"); no code was seen.
- **Metaballs** (`metaballs`): the blobby-objects field model is due to Jim Blinn (1982).
- **Bit Weave** (`bit_weave`): integer bit-operation patterns such as `(x ^ y) % 9` are folklore of demoscene and pixel art; the source was written from that general idea (prompted by a NaNFinite Instagram reel) without reading anyone's code. The recipe table is generated by `scripts/bit_weave_recipes.py`.
- **Superformula** (`superformula`, `superformula_3d`): the superformula and its 3D spherical product (the supershape) are due to Johan Gielis (2003, American Journal of Botany). Only the published formulas are used.
- **Cellular noise** (`voronoi_cells`, `voronoi_dive`): Steven Worley (1996). Only the published definition is used; the Minkowski p-norm and additively weighted Voronoi diagrams are textbook geometry.
- **Kali set** (`kali_set`): named after the Kali (Kaliset) inversion-fold iteration of the demoscene; only the mathematical definition z -> |z|/(z.z) - c was used.
- **Girih and Hankin strapwork** (`girih_stars`): Hankin's polygons-in-contact method (described by Kaplan and others); only the geometric construction is used.
- **Fractal Flame** (`fractal_flame`): implemented from the published description in Scott Draves and Erik Reckase, "The Fractal Flame Algorithm" (2003, revised 2008): the iterated function system with non-linear variations, the log-density tone mapping and the 49 variation formulas of its Appendix A. The 46 further variations (ids 49-97 apart from the four not built) were implemented from a written mathematical specification (`.planning/flame-variations-spec.md`), not from any flame renderer's source. How that specification was produced is recorded, with its open items, in `docs/developer/clean_room_provenance.md`; check it before relying on this paragraph for a release. No source code of flam3, Apophysis, Electric Sheep or any other flame renderer was read or copied (clean-room, the same approach as the beat tracker). No genome archive is bundled. Verify the exact authors, year and revision against the paper before citing it in a commercial release; a trademark search for the user-facing names is also still open.

# Visual Sources

Each deck runs one source at a time. Sources range from the built-in procedural generators to ISF shaders you drop in from the internet or write yourself, and live video from other apps. On top of the source, each deck has a chain of three effect slots.

---

## Picking a Source

Click a deck's source badge and the Library below lists sources for that deck (see [Your Workspace](your_workspace.md) / [Macros & the Modular Rack](macros_and_rack.md)). You can search by name, tag, or author. Browse automatically filters to show only sources appropriate for what you're assigning — generators for the main source slot, effects for the FX slots, and transitions for the mixer. Picks apply immediately and the list stays open, so you can try several in a row.

To empty a deck, click **Eject** on its row (its FX chain stays). A preset whose generator isn't installed, or failed to compile, won't load: you get a message naming the missing source, and the deck keeps what it was playing.

---

## Live Video Input

Besides generating its own video, a deck can show live video from another app or device. Liquid LSD receives the same GPU-sharing protocols it [sends](output_and_recording.md#sending-video-to-other-apps-spout-syphon-pipewire):

- **Windows:** Spout senders
- **macOS:** Syphon servers
- **Linux:** PipeWire video streams: other apps' video source nodes and cameras, at any size, in RGBA, BGRA, RGBx, BGRx, YUY2 (what most webcams send) or GRAY8 (IR cameras). Two sources with the same name (a laptop's webcam and its IR sensor) are listed as `Name` and `Name (2)`.

Every stream running right now is listed in Browse under **External video** (see [Presets & Library](presets_and_library.md)). The list refreshes every couple of seconds, so a stream appears shortly after its app starts sending and disappears when it stops. Load one like any other source. A live stream has a single **Gain** parameter in place of a generator's parameter list, and the deck's FX chain, levels and transitions work on it exactly as they do on a generator.

Streams are not files, so they cannot be saved as presets, added to playlists or queued.

---

## Built-In Generators

Liquid LSD includes a curated suite of 43 built-in procedural generators spanning harmonic geometry, 3D raymarching, 3D fractals, volumetric gas, 4D polytopes, organic fluid dynamics, living simulations, acoustic wavefields, two audio visualizers that draw the sound itself, and a set of light generators that run comfortably on integrated graphics.

The raymarchers (Icosa-H3, Gyroid Hyperspace, 4D Hyper-Slice, Nebula Volume, Superformula 3D and the fractals below) show a gauge mark in the browser: they are GPU-intensive and can run slowly on integrated graphics. The fractals are tuned for a mid-range discrete GPU (an RTX A2000 or better); every one has a **Quality** knob, and lowering it is the first thing to try if a deck stutters.

**Decks off air cost less.** Deck PV only feeds its monitor, so it renders at half the output size (full size when you send it out over Spout / Syphon / PipeWire). With **Off-air decks at half frame rate** on (*Preferences > General*, on by default), a deck the output can't show at the moment (A or B faded fully across, a deck or the master at level 0, and PV) renders every other frame, leaving the GPU to the decks on air. Its monitor runs at half rate, and simulations and feedback trails on it advance at half speed until it comes on air. A deck you stream always renders every frame.

**Black is transparent.** Generators let the BG deck (or any layer beneath them) show through wherever they are black: a source's alpha follows its brightest colour channel, so bright areas cover what is behind and dark areas reveal it. Over a black BG nothing changes.

**Updates.** When you install a new version, bundled generator files you haven't changed are updated to the new version; a file you edited is kept as it is (the log says so).

### Mandala (`mandala`)

The signature parametric harmonic curve engine. Mandala generates intricate symmetrical geometry using over 300 curated harmonic ratios. Built-in size normalization guarantees the outer boundary stays stable and fills your frame cleanly no matter how aggressively you modulate parameters.

- **Lobes**: Selects the petal-count harmonic group (3 to 26 lobes).
- **Recipe Select**: Browses individual frequency ratios within the active Lobes group.
- **Arm Lengths (L1–L4)**: Sets harmonic amplitude from primary outer petals down to inner detail loops.
- **3D Elevation**: Pair with the `3d_elevation` filter in any FX slot to wrap Mandala into a spherical gyro, cube cage, 6-plane intersection, or 24-chamber kaleidoscope.

### Dynamic Spiral (`dynamic_spiral`)

A high-performance particle dynamics system where particles spiral outward under radial wave, shear, and velocity damping forces.

- **Max Points**: Particle density across the visible spiral.
- **Wave Freq & Wave Amp**: Modulates particle trajectories into undulating ripple formations.
- **Shear**: Applies tangential twisting to particle velocity, creating spiral vortices.
- **Trail Decay**: Governs the longevity of particle streaks. Low decay produces luminous, silky light trails.

### Icosa-H3 (`icosa_h3`)

A native 3D Coxeter $H_3$ raymarcher combining a continuous Icosahedron/Dodecahedron duality morph with an independent spike-and-blocker stellation CSG.

- **Morph**: Continuous 4-stage cyclic Coxeter morph:
  - `0.00 – 0.25`: Icosahedron (20 triangular faces) $\to$ Dodecahedron (12 pentagonal faces).
  - `0.25 – 0.50`: Dodecahedron $\to$ Great Stellated Dodecahedron.
  - `0.50 – 0.75`: Great Stellated Dodecahedron $\to$ Great Icosahedron.
  - `0.75 – 1.00`: Great Icosahedron $\to$ Icosahedron.
- **Support H**: Wythoff facet cutting: negative values truncate vertices (e.g. $-0.15$ yields the truncated icosahedron / Buckyball), while positive values bevel edges.
- **Opacity**: Translucency control ($0.6 \dots 0.8$ reveals internal self-intersecting facets).
- **Camera Controls**: Native 3D pitch (`RotateX`), yaw (`RotateY`), roll (`RotateZ`), and `Zoom` exposed in the View tab.

### Domain Warp Fluid (`domain_warp_fluid`)

A multi-scale domain-warped fluid simulation with fractional Brownian motion (fBm) curl noise, dynamic vorticity, surface specular normals, and iridescent liquid marbling. Evokes 1960s liquid light overheads, oil-on-water marbling, and liquid metal.

- **Warp Strength & Swirl**: Dial from gentle chromatic ripples to turbulent psychedelic marbling.
- **Specular Gloss**: Computes finite-difference surface normals and specular highlights for a wet, embossed liquid look.
- **Palette Modes**:
  - `0`: Psychedelic Neon (Cyan / Magenta / Gold / Emerald)
  - `1`: Liquid Chrome / Mercury
  - `2`: Oil Slick / Prismatic Iridescence
  - `3`: Opal Sunset / Warm Fire & Dusk
  - `4`: Deep Ocean Bioluminescence

### Gyroid Hyperspace (`gyroid_hyperspace`)

A native 3D raymarcher rendering Triply Periodic Minimal Surfaces (TPMS) with continuous morphing between Gyroid, Schwarz P, and Neovius minimal surfaces, volumetric internal radiance, and camera flight.

- **Surface Type**: Smoothly morphs the minimal surface geometry between Gyroid (`0.0`), Schwarz P (`1.0`), and Neovius (`2.0`).
- **Wall Thickness & Hole Scale**: Transitions from delicate skeletal lattices to dense porous bio-sponges.
- **Wireframe Mode**: Carves open coordinate lattice struts to reveal an architectural cage.
- **Flight Speed**: Camera flight forward through the infinite labyrinth.
- **Core Glow**: Volumetric radiance accumulating inside internal chambers.

### Celestial Engine (`celestial_engine`)

A multi-symmetry sacred geometry and op-art generator combining Flower of Life overlapping circles, concentric harmonic rings, phase twisting, and moiré fringes.

- **Symmetries**: Discrete rotational symmetry fold count from 3 to 24.
- **Ring Density & Moiré Strength**: Cross-modulates radial harmonic rings to produce shimmering optical interference fringes.
- **Flower Fold**: Folds the coordinate space into intersecting Flower of Life geometry.
- **Pulse Wave**: Expanding radial shockwave ring, ideal for kick/snare CV modulation.

### 4D Hyper-Slice (`hyper_slice`)

A raymarched 3D cross-section (MRI scan) through 4-dimensional 120-cell (600 vertices) and 600-cell (120 vertices) polytopes using the $H_4$ Coxeter reflection group (order 14,400).

- **Slice Offset W**: Sweeps the 3D cutting hyperplane along the 4th dimension ($W$ axis), revealing shifting geometric cross-sections.
- **4D Hyper-Rotations (`RotateXW`, `RotateYW`, `RotateZW`)**: Rotates the polytope through 4-space, turning geometry inside-out in 3D.
- **Polychoron Morph**: Smoothly interpolates the facet normals between the 600-cell and 120-cell.
- **Support H**: Adjusts Wythoff facet cutting distance.
- **Face Opacity & Edge Highlight**: Crystal interior reveal with glowing ridge boundaries.

### Chladni Cymatics (`chladni_cymatics`)

Sand on a vibrating plate. A plate rings only at whole-number modes, and the sand collects on the lines that stay still. Pushing a mode number across a whole number changes the mode: the old pattern dissolves, the sand is thrown up and settles into the new figure.

- **Plate**: square plate, round plate, or water dish. The dish shows Faraday wave mandalas.
- **Mode M, Mode N**: the mode numbers. On the square plate they count lines across and down. On the round plate N counts rings and M sets the diameters (1 = rings only). On water they set the ring counts of two waves.
- **Pitch Follow**: lets the music pick the mode, as the driving tone does on a real plate. The loudest held note between 180 Hz and 3.5 kHz scales Mode M and N: higher notes give finer figures. A note has to be held and clearly louder than the current one to take over, so drum hits don't flicker the pattern; with typical music it changes every 2 seconds or so. 0 leaves the modes to the knobs.
- **Pitch Range**: how far a note moves the modes. 0 is a real plate (an octave up is 1.4 times the mode numbers, so only big leaps change the figure), 50 doubles the modes per octave so melodies redraw it, 100 reacts to small melodic steps.
- **Mode Mix**: blends the mode with its partner. This is the main source of variety: the same mode numbers give straight crosses, loops or lattices. The two ends look the same, so an LFO can sweep it around.
- **Symmetry**: water only, the fold count of the dish pattern (3 to 12).
- **Mode Snap**: how a mode change looks, from a slow blend across the whole step to an instant jump.
- **Line Width, Settled**: the width of the sand lines and how much of the sand has reached them. Pulling Settled down on a kick throws the sand off the lines.
- **Vibration**: how fast the loose grains hop.
- **Invert (Antinodes)**: shows the moving surface instead of the sand, lit like water.
- **Glow**: a soft halo around the sand lines.
- **Palette Mode**: Obsidian & Gold Sand, Electric Cymatic Blue, Prismatic Spectrum, and Bioluminescent Emerald.
- **Hue Offset**: turns the colours of the Prismatic Spectrum palette (the other palettes ignore it).
- **Scale**: 1x shows the whole plate; zoom in to fill the frame.

### Mandelbox (`mandelbox`)

A raymarched Mandelbox: space is repeatedly folded into a box, inverted in a sphere and scaled, producing cathedral-like chambers. The camera glides in and out and stays outside the solid. The light is camera-relative, so the lit side always faces you as the view turns.

- **Scale**: The fold scale. Right of centre gives the classic box, left of centre the inverted variants. It jumps at the centre, so avoid automating across it.
- **Fold Limit, Min Radius, Max Radius**: Box-fold size and the two sphere-fold radii; they reshape the chambers.
- **Quality**: Ray-march steps, fold iterations and ambient-occlusion taps together.
- **Flight Speed, Glow**: Signed in-and-out camera motion, and a halo from near-miss rays.
- **Color Mode**: Orbit trap (origin), orbit trap (planes), sphere-fold fraction, normal spectrum, depth.

### KIFS (`kifs`)

A kaleidoscopic iterated-function-system fractal: repeated folds, a scale and an offset toward a fixed vertex, with a rotation added at every iteration. The light is camera-relative, so the lit side always faces you as the view turns.

- **Fractal Type**: Menger-like, Sierpinski tetrahedron, octahedral, a mixed construction, or icosahedral (the same symmetry as the Icosahedron source, nested many levels deep).
- **Vertex** (icosahedral type only): where the smaller copies sit, which sets the outline: 0 icosahedron, about 0.3 truncated icosahedron (a football), 0.5 icosidodecahedron, about 0.7 truncated dodecahedron, 1 dodecahedron. Low values (0.1 to 0.25) carve deep recessed panels inside raised frames. Pair it with Color Mode 1, which on this type colours the raised frames and the recessed panels in opposite hues (Hue Offset picks the frame colour: about 0.08 gives copper frames over blue panels).
- **Scale, Offset**: Look controls on the construction; away from the centre it stops tiling exactly.
- **Twist X/Y/Z, Morph Speed**: Rotation applied to each nested level of the fractal except the outermost, so the object stays in place while its inner geometry twists (safe to modulate with an LFO). Morph Speed adds a time-driven rotation to the same twist. Morph Speed defaults to 0, so nothing moves until you raise it.
- **Flight Speed**: Endless self-similar dolly toward the fixed vertex; negative flies outward. Defaults to 0 (holds still).
- **Rotate X/Y/Z**: Turn the camera rig around the whole object; these never animate on their own.
- **Quality, Glow, Color Mode**: Detail versus speed, a grazing-ray halo, and five colourings.
- **Color Spread**: Folding makes every copy of a detail identical, so this shifts hue by fold depth, position in space and facing direction to bring in more colours. 0 is the plain ramp; the gold ramp ignores it.

### KIFS Storm (`kifs_storm`)

The original KIFS, brought back. Where KIFS builds one clean crystal and holds it still, KIFS Storm turns every fold level, the outermost included, by a free angle before a six-way kaleidoscope fold. Each level turns against the one before, so the nested cubes tumble against each other and spread across the whole frame. The colour is flat neon with no shading depth: an acid palette, glow in the creases and a halo where it is dense. GPU-heavy.

- **Fold Angle X/Y/Z**: The rotation applied at every level. Small changes swing the whole structure. Each base shape adds its own starting angles, so 0 is already twisted.
- **Tumble Speed**: Keeps the fold angles turning on their own, each axis at a different rate, so the storm never repeats. On by default; 0 freezes it.
- **Iterations, Scale, Fold X/Y/Z**: How many levels, how much each shrinks, and how far the copies are pushed apart on each axis. A low Scale (below about a third) and uneven Fold offsets give the densest storm.
- **Shape Morph, Smoothness**: The base shape (cube, sphere, tetrahedron, dodecahedron, truncated icosahedron, melting together in between), and rounded creases for organic blobs.
- **Trap Mode, Trap Glow**: What the colour measures, and neon in the creases. Trap Glow rises very fast; above about half it floods the surfaces.
- **Normal Coloring, Normal Frequency, Color Shift, Glow**: Colour bands that follow the surface and slowly scroll, how many bands, the palette's hue, and the halo.
- **Repeat Spacing, Repeat 3D, Fly Speed**: Repeat Spacing tiles the fractal into an endless lattice with the camera in a corridor between the copies (Repeat 3D on also stacks it up and down). Fly Speed then flies down the corridor. Without Repeat, Fly Speed moves the cluster away.
- **Zoom, Rotate X/Y/Z**: Camera distance and turn. Too far in and the camera enters the cluster and the frame fills with one colour.

Randomizing it rolls the full circle on every Fold Angle, as the original did, so each roll is a new storm.

### Mandelbulb (`mandelbulb`)

A raymarched Mandelbulb, the 3D analogue of the Mandelbrot set built on a power map in spherical coordinates, with a turntable camera. The light is camera-relative, so the lit side always faces you as the view turns.

- **Power**: Exponent from 2 to 16 (default 8). Non-integer values show a cut seam.
- **Power Swing**: A slow automatic oscillation of the power; 0 keeps it fixed.
- **Julia Mix**: Blends toward a Julia set.
- **Bailout**: Escape radius; higher keeps more of the set at higher cost.
- **Quality, Flight Speed, Glow, Color Mode**: Detail versus speed, turntable speed (signed), halo, five colourings.

### Pseudo Kleinian (`pseudo_kleinian`)

A fly-through of a Kleinian-style structure: a periodic mirror fold followed by repeated sphere inversion, with the camera travelling down an open channel.

- **Slab Size, Inversion Radius, Inversion Strength**: Spacing of the repeating structure, and how the inversion carves and magnifies it.
- **Offset X/Y/Z**: Shifts that reshape the channels and walls.
- **Core Size**: Wall thickness. Near the maximum the channel can fill in and the frame goes flat.
- **Quality, Flight Speed, Color Mode**: Detail versus speed, signed fly-through speed, four colourings.

### Apollonian (`apollonian`)

A fly-through of an Apollonian-style sphere gasket: space is tiled into cells and inverted in a sphere, packing smaller and smaller spheres into the gaps.

- **Cell Size, Inversion Radius, Inversion Strength**: Lattice spacing and the inversion that sets how the spheres touch. Very small radii collapse the gasket to flat walls.
- **Twist**: Per-iteration rotation that bends the lattice into spiralling forms.
- **Core Size**: Sphere thickness.
- **Quality**: Defaults low (0.08) for two-deck headroom; raise it for finer small spheres.
- **Flight Speed, Color Mode**: Signed fly-through speed, four colourings.

### Escape Time (`escape_time`)

High-iteration 2D escape-time fractals with smooth colouring and orbit traps.

- **Fractal Type**: the family.
    - **Classic**: the familiar z^p + c.
    - **Burning Ship**: folds z into one quadrant before each step, which gives sharp, ship-like edges.
    - **Newton**: relaxed Newton on z^3 - 1, one colour family per root.
    - **Tricorn**: mirrors z before each step; three-fold and spiky.
    - **Hybrid**: mixes those folds from step to step (see Hybrid Rule) for hard-edged, architectural, "glitched" shapes.
- **Set**: **Julia** draws one set for the constant c and morphs as c moves. **Mandelbrot** draws the map of every c at once; it holds still, so pan and zoom it with Center and Zoom. Newton ignores it.
- **Hybrid Rule** (Hybrid only): **Ship + Tricorn**, **Ship + Plain**, **Tricorn + Plain** and **Ship + Swap** alternate the two every step (Swap trades x and y). **Three-Way** runs Ship, Tricorn and Swap in turn. **Split** uses Ship on the left half and Tricorn on the right. **Glitch** swaps in two quadrants and folds in the other two, so the picture breaks along the axes. The dice roll the rule as well as the family.
- **Julia Radius, Julia Angle, Morph Speed**: Position of the Julia constant and how fast it orbits the origin, which morphs the set. In Newton they set the relaxation of the step. The Mandelbrot set ignores them.
- **Power**: Exponent of the iteration (2 to 6); fractional values show a seam.
- **Turbulence**: Ripples the edges of the set without moving it, from a slight wobble to torn, smeared edges. The stock default ripples on the hi-hats (a snare shake is there, off). Newton ignores it.
- **Detail**: Iteration cap (48 to 400). Above 0.75 it also turns on 2x2 antialiasing, which costs four times as much.
- **Zoom, Center X/Y, Rotation**: Own camera, magnifying 0.3x to 3000x. fp32 breaks down at the top of the range (the image goes blocky); deep zoom is not supported.
- **Color Mode, Color Cycle, Trap Glow**: Smooth escape count, orbit trap, final angle or monochrome; hue cycling speed and trap glow strength.

### Nebula Volume (`nebula_volume`)

A volumetric nebula: the camera flies through glowing gas filaments that are lit by a drifting inner light and shadow themselves, with a starfield behind.

- **Density, Coverage, Scale, Turbulence**: Gas opacity, how much of the volume is filled, the size of the structures and the warp that twists them.
- **Detail**: Noise octaves, 1 to 5.
- **Quality, Lighting**: View-ray steps and self-shadowing taps (0 to 4). These are the cost knobs; lower them first if a deck stutters. The defaults are light, and Detail 4 with Quality and Lighting at maximum is very heavy.
- **Flight Speed, Drift**: Signed camera flight and the speed at which the gas evolves.
- **Glow, Color Mode**: Emission brightness and four colourings.

### Reaction Diffusion (`reaction_diffusion`)

A Gray-Scott chemical simulation on a persistent 512 x 512 grid that grows maze, worm, coral, spot and splitting-cell patterns, lit as relief. The grid is fixed, so it costs the same at any output size and does not show the heavy-shader gauge.

- **Regime, Feed Trim, Kill Trim**: Position along the feed/kill path through the pattern types, and fine trims. The kill rate is kept inside the band where patterns exist, so extreme trims flatten out instead of going black. After a change the pattern needs a few seconds to re-form.
- **Diffusion**: Scale of the pattern.
- **Sim Speed**: Time step per frame, so the pattern evolves faster at higher frame rates.
- **Reseed**: Crossing the middle seeds the grid again once. An empty grid, for example after a resize or when the chemistry dies out, seeds itself.
- **Relief, Zoom, Color Mode**: Embossed lighting, magnification of the grid, four colourings.

### Fluid Ink (`fluid_ink`)

Ink in a persistent stable-fluids simulation (384 x 384): orbiting emitters stir and dye an incompressible flow that forms shear layers and curls.

- **Emitters, Stir Force, Swirl, Turbulence**: How many emitters (1 to 4), how hard they push, curl preservation and noise forcing.
- **Viscosity, Dye Fade**: Flow damping and how quickly the ink fades.
- **Projection**: How completely the flow is made incompressible; 1 is the proper setting.
- **Sim Speed**: Time step per frame. 0 freezes the simulation.
- **Color Mode**: Four colourings of the ink.

### Lenia (`lenia`)

A continuous cellular automaton on a persistent 256 x 256 grid. A smooth ring kernel and a bell-shaped growth rule produce soft blobs, rings and stripes. This version does not reliably produce the gliding creatures of the published Lenia; expect living textures rather than travelling organisms.

- **Growth Center, Growth Width**: The growth rule. Narrow widths at a high centre can kill the pattern; reseed if the field goes dark.
- **Kernel Radius**: Neighbourhood size, 5 to 13 cells; larger is bigger structures and costs more.
- **Sim Speed, Seed Density, Reseed**: Time step per frame, amount of seed material and a latch that reseeds when crossed.

### Quasicrystal (`quasicrystal`)

Five to eight rotated cosine gratings with drifting phases add up to Penrose-like quasi-periodic patterns. Light enough for integrated graphics, like the other generators in this group (no heavy-shader gauge).

- **Gratings**: How many gratings, 5 to 8. Six gives a plain hexagonal lattice rather than a quasi-periodic one.
- **Style, Palette**: Smooth, banded, two-tone or neon-line rendering, and four cosine palettes.
- **Frequency, Bands, Sharpness**: Detail scale, number of contour bands and edge hardness.
- **Rotation, Spin Speed, Drift Speed**: Static rotation, continuous spin and phase drift. Negative speeds reverse.
- **Quality**: From half up, 2 x 2 supersampling.

### Thin Film (`thin_film`)

Oil-slick iridescence. A slowly flowing, domain-warped noise field is read as the thickness of a thin film and coloured by interference, with a shift by view angle and a specular sheen.

- **Flow Speed, Scale, Turbulence**: How fast, how large and how marbled the flow is.
- **Film Thickness, Thickness Range, Contrast**: Where in the colour sequence the film sits, how much it varies, and how strongly the relief bends the colours.
- **Sheen**: Strength of the highlight.
- **Quality**: Noise octaves, 1 to 4.

### Tunnel Scenes (`tunnel_scenes`)

Three analytic tunnel flythroughs with no ray marching.

- **Scene**: A synthwave grid floor and ceiling with a horizon sun, a Truchet-tiled tunnel, or an N-sided wormhole.
- **Sides**: Number of sides of the wormhole, 3 to 12.
- **Speed, Twist, Camera Sway**: Forward speed (negative reverses), spiral twist, and camera drift.
- **Glow, Fog, Line Width**: Line glow, distance fade and line thickness.
- **Quality**: Layer count and antialiasing width.

### Video Feedback (`video_feedback`)

Classic video feedback as a generator. A small persistent frame is re-sampled each frame with zoom, rotation and drift, decayed, hue-shifted and re-fed with moving seed shapes, giving endless tunnels, spirals and trails.

- **Zoom, Rotation, Hue Shift**: Per-second change applied to the previous frame; negative values reverse.
- **Decay**: How quickly trails fade.
- **Seed Shape, Seed Size, Drift**: The shape fed into the loop (ring, polygon, spinning line, soft blob), its size, and the wandering of the whole image.
- **Quality**: Blur taps in the loop.
- The buffer is square, so on a widescreen output about half of its height is visible.

### Hyperbolic Tiling (`hyperbolic_tiling`)

A Poincare-disk {P,Q} tiling built by mirror folds, in the manner of Escher's Circle Limit prints, with edge glow and a drifting view.

- **Tile Sides P, Tiles Per Vertex Q**: The tiling, 3 to 10 each. If the pair is not hyperbolic, Q is raised to the nearest valid value (3,3 shows 3,7).
- **Speed, Drift, Spin**: View movement across the disk and rotation of the tiling.
- **Edge Width, Glow, Subdivision Lines**: Edge styling.
- **Color Mode, Outside Disk**: Tile colouring and what fills outside the disk.
- **Quality**: Cap on fold iterations.

### Cyclic CA (`cyclic_ca`)

A cyclic cellular automaton (a Belousov-Zhabotinsky look) on a persistent 256 x 256 grid. Noise organises itself into rotating spirals and waves; allow a few seconds for the spirals to form.

- **States, Threshold, Neighbourhood**: How many cyclic states, how many neighbours one state ahead make a cell advance, and which cells count as neighbours. Few states with a low threshold make clean spirals; many states or a high threshold can freeze into static noise.
- **Speed, Seed Density, Reseed**: Generations per second, how much of the grid starts non-zero, and a latch that restarts from fresh noise.

### Mutant Automaton (`cyclic_mutant`)

A cyclic cellular automaton whose rule keeps changing. On every **Mutate** trigger (once a bar by default) it picks a new rule (radius, threshold, number of colours, neighbourhood) and a new palette, but keeps the pattern on screen: the new rule takes over the old picture, so it morphs from one look into the next and never settles. Mutations, and **Stamp** triggers (hard kicks by default), punch pinwheels (which seed spirals), ring waves and static discs into the grid. With Grid on **Breathe** the grid steps from 128 to 256 to 512 cells and back every four mutations, so the same structures turn finer and coarser.

- **Mutate, Stamp**: Triggers. Each rise past the middle mutates the rule, or punches in one stamp. The stock default drives Mutate with a 4-beat LFO and Stamp with kick hits; bypassed alternatives mutate every two bars or on the drop.
- **Wildness**: Low keeps to spiral rules; high adds labyrinth, stripe, turbulent and lava-lamp rules and jitters their threshold and colour count.
- **Stamp Size, Stamps per Mutation**: How big the stamps are, and how many (0 to 3) each mutation adds.
- **Speed, Grid**: Generations per second; Breathe or a fixed 128, 256 or 512 grid.
- **Palette**: Random (a new palette on every mutation, sometimes with black, which shows the layer below) or one of four fixed palettes; Hue Offset, Saturation, Brightness and Quality (crisp cells or smoothed) as in Cyclic CA.

### Kuramoto Field (`kuramoto`)

A grid of coupled oscillators (the Kuramoto model). Every cell holds a phase, shown as a colour, that turns at its own natural speed and pulls towards its neighbours' phases. Weak pulling leaves shimmering static; stronger pulling grows travelling waves and then big rotating spirals, each turning around a core where all the colours meet. The colours turn with **Drive**, which the stock default drives once a bar from the beat clock, and **Entrain** pulls the whole field into step with it: the stock default turns Entrain up on the drop, so the frame snaps into one pulsing colour.

- **Coupling**: How hard each cell pulls towards its neighbours: static, then waves, then spirals. Breakdowns loosen it in the stock default.
- **Spread**: How different the cells' natural speeds are. Faster patches become pacemakers that send out rings; at 0 the field settles.
- **Noise**: Random jolts to every phase. A little keeps new spirals forming; a lot dissolves the field into static.
- **Range**: How far each cell reaches, from the 8 nearest cells up to 8 cells away: broad blobs and rings. With Twist, patches of order sit beside patches of chaos.
- **Twist**: A lag in the pull: waves travel and spirals turn tighter; high Twist breaks them into turbulence. Surges on the bass in the stock default.
- **Entrain, Drive, Pulse Rate**: Entrain pulls every cell towards the Drive phase (a little leaves islands of waves, a lot locks the frame into one colour). Drive is the clock the colours turn with; Pulse Rate adds a free-running turn on top, either way.
- **Kick, Kick Size, Reseed**: Kick is a trigger (hard kicks in the stock default): each rise past the middle punches in a spiral core, a pair of cores or a scrambled patch. Reseed scrambles everything and draws new natural speeds.
- **Speed, Grid**: Simulated time per second; a 128, 256 or 512 cell grid (finer grids make smaller waves).
- **View**: *Phase* colours by phase; *Pulse* flashes each cell as its phase passes zero, like fireflies, tinted by its natural speed; *Defects* darkens where neighbours disagree (spiral cores and packed waves; black shows the layer below); *Contours* draws lines along the wave fronts.
- **Bands, Palette, Hue Offset, Saturation, Brightness**: How many times the palette repeats around one turn, four palettes, and the usual colour controls.

### Multipole Flow (`multipole`)

The field lines of a ring of poles: each pole is a source the flow pours out of or a sink it drains into, with a swirl that twists its lines into spirals (the flow of a 2D multipole). Dashes and dots march along the lines with the flow, dotted rings sit across it, coloured ink sprays from the poles and is drawn into rainbow streaks that spiral into the sinks, and **Order** tears the perfect symmetry into chaos. The stock default reverses the whole flow every 2 bars (**Flip**), sprays ink on hard kicks and tears the symmetry on the drop. In a breakdown the ink dries up and leaves the bare lines.

- **Poles, Pattern, Layout**: 2 to 12 poles on the ring; their charges (*Alternating* source, sink, source..., *Same*: all sources, a starburst, *Pairs*); one ring, two rings (the inner one with opposite charges, turning the other way) or a ring with one more pole in the middle.
- **Radius, Swirl, Spin**: Size of the ring; how far every pole's flow twists into a spiral, either way; how fast the ring turns.
- **Order, Wander**: At 100% the picture has perfect N-fold symmetry. Lower, the poles wander off the ring, their swirls wobble and the ink churns; Wander sets how fast.
- **Flip**: Above 50% every source becomes a sink and back, so the whole flow reverses at once.
- **Lines, Dashes, Dash Length, Flow, Line Width**: Field lines per pole; how many dashes and dots along them, and how long the dashes are; how fast they march (negative: against the flow); line thickness. Each line is dashed, dotted or a faint solid line.
- **Rings**: Brightness of the dotted rings around the poles (lines of equal potential, across the flow).
- **Ink, Trail, Kick**: How much ink sprays from the poles, how long it lasts, and a burst of extra ink while Kick is up (hard kicks in the stock default).
- **Colour, Palette, Hue Offset, Saturation, Brightness**: The share of lines drawn in palette colours (the rest are white and grey), four palettes, and the usual colour controls. Black is transparent.

### Metaballs (`metaballs`)

Four to twelve balls on Lissajous orbits merge into one field.

- **Balls, Ball Size, Size Variance**: How many, how big, and how different in size.
- **Style**: Shaded blobs, iso-line contours, neon outlines or a gooey two-tone.
- **Orbit Speed, Orbit Spread, Merge, Softness**: Motion and how readily the balls fuse.

### Bit Weave (`bit_weave`)

Pixel-art squares whose colour comes from a tiny integer rule on each square's x and y position: x XOR y (or OR, AND, or (x + y) XOR (x - y)), times a small number, modulo another. XOR compares the two numbers bit by bit, so it builds blocks inside blocks. Light enough for integrated graphics.

- **Recipe**: Which of 64 curated rules colours the squares. Neighbouring numbers are related (the same operator, a nearby modulus), so a small step changes the pattern without changing its family: 0 to 26 are XOR, then OR, AND, and from 50 the diamond family. A new Recipe dissolves in square by square over **Morph Time**, in an order that is itself an XOR pattern; Morph Time 0 cuts.
- **Cells, Scroll X, Scroll Y**: How many squares fit down the frame (8 to 256), and how fast the grid slides through the pattern (signed). Sliding is what makes it move: the blocks split, merge and travel.
- **Density**: How many of the rule's levels light up; 100% colours every square.
- **Warp**: Stretches the modulus, so the levels drift into moiré bands. 0 is the exact rule.
- **Coarse, Middle, Fine**: Light the squares whose big-block, middle-block or small-detail bits are set and dim the rest. The stock default puts the bass, mids and highs on them, so each part of the music shows at its own scale.
- **Gap**: Space between the squares.
- **Palette, Hue Offset, Hue Speed, Saturation, Brightness**: As in Metaballs, plus a hue drift.

The stock default walks to a nearby rule every 4 bars, jumps further on the drop, adds squares on the kick, slides faster as the track builds and breathes the zoom over 32 bars.

### Superformula (`superformula`)

One organic shape from the Gielis superformula (circle, polygon, star, flower, starfish, pinched blob), drawn as nested copies that grow out of the centre, each a little behind in time, so every change ripples outward. Light enough for integrated graphics.

- **Symmetry, Broken**: The lobe count, 1 to 16. It sits on whole numbers and crossfades quickly between them, so an LFO steps it cleanly. With **Broken** on it runs free and the curve no longer closes: a half-finished lobe leaves a seam.
- **Spike, Pinch, Bulge, Link, Stretch**: The shape. Spike goes from puffy to spiky, Pinch pulls the lobes in, Bulge squares them out; Pinch and Bulge both at 50% draw a circle. Link makes Bulge follow Pinch; Stretch skews each lobe.
- **Rings, Ring Spacing, Ring Lag, Flow Speed**: How many copies (1 to 12), how far apart, how far behind in time each outer copy runs, and how fast they stream out of the centre (negative: into it).
- **Rotate Speed, Morph, Morph Speed**: Spin, and how far and fast Spike, Pinch and Bulge wobble on their own.
- **Size, Thickness, Style**: Size of the outer copy; width of the outline and glow; fill, outline or glow.
- **Palette, Hue Offset, Saturation, Brightness, Quality**: As in Metaballs; Quality from 50% adds antialiasing.

### Superformula 3D (`superformula_3d`)

The Gielis supershape: the superformula in three dimensions, one lit solid made from two superformulas, one around the equator and one from pole to pole. Spheres, cushions, crowns, urchins, gems, star fruit and twisted columns. GPU-heavy (gauge mark); the shape knobs have the same names as in Superformula, so a mapping carries over.

- **Symmetry, Tiers, Broken**: Lobes around the equator (1 to 16) and from pole to pole (1 to 8). Both sit on whole numbers and crossfade quickly between them; with **Broken** on they run free and the surface shows its seams.
- **Spike, Pinch, Bulge, Link, Stretch**: The shape, as in Superformula; Pinch and Bulge both at 50% make a sphere. Very spiky settings keep a small core so the shape never vanishes into needles.
- **Round Poles, Twist**: Round Poles rounds the pole-to-pole profile (at 100% Tiers has no effect and only the equator is shaped); Twist turns the lobes with height.
- **Morph, Morph Speed, Rotate Speed**: The exponents wobble on their own, the two directions out of step; the shape spins about its axis.
- **Orbit Speed, Tilt, Size**: The camera circles the shape and looks from above (Tilt positive) or below; Size scales the shape.
- **Style, Thickness, Facets**: Solid (lit, with a rim light whose strength is Thickness), Wire (glowing lines on the lobe tips, valleys and tier edges, Thickness wide) or Glass (see-through shells, clear face-on and bright at the edges; Thickness tints them). Facets goes from a smooth colour flow (0) to one colour per lobe (1).
- **Rings, Ring Spacing, Ring Lag, Flow Speed** (Glass only): 1 to 4 nested shells, how far apart, how far behind in time each outer shell runs, and how fast they grow out of the centre (negative: into it), as in Superformula. Each shell is another ray march: 2 (the default) is comfortable on an RTX A2000, 3 or 4 take a full 60 fps frame on their own.
- **Palette, Hue Offset, Saturation, Brightness, Quality**: As in Metaballs; Quality is the ray-march step budget (very spiky shapes need more; it costs more only where it is needed).

### Wave Ripples (`wave_ripples`)

Interference of two to eight travelling circular waves from orbiting sources.

- **Sources, Layout**: How many sources, arranged on Lissajous paths, one ring or two counter-rotating rings.
- **Wavelength, Wave Speed, Orbit Speed, Falloff**: The wave and how the sources move.
- **Style**: Shaded height field, banded contours, neon crests or a thin-film ramp.

### Aurora Ribbons (`aurora_ribbons`)

Aurora borealis: three to six layered curtains over a faint starfield.

- **Ribbons, Curtain Height, Wave Amplitude, Wave Speed, Shimmer**: Shape and motion of the curtains.
- **Sky Darkness, Horizon**: The sky, and whether it is sky only, a mountain silhouette or a water reflection.
- **Quality**: Noise octaves, 1 to 4.

### Isometric Voxels (`isometric_voxels`)

A Q*bert-style isometric cube field with face shading.

- **Wave**: Height pattern: ripple, noise or diagonal sweep.
- **Cell Size, Max Height, Wave Speed, Wave Scale**: Cube size and the height wave.
- **Edge Width, Face Contrast**: Line thickness and the shading difference between faces.

### Halftone Matrix (`halftone_matrix`)

A moving pattern drawn as a grid of dots.

- **Pattern, Dot Style**: Plasma, radial pulse, diagonal bands or noise, drawn as round dots, square LED pixels, line screens or a CMYK-style colour halftone.
- **Grid Density, Dot Sharpness, Pattern Speed, Pattern Scale, Grid Rotation, Contrast**: The grid and the pattern.

### Kali Set (`kali_set`)

A Kali-family inversion-fold fractal in the plane (z becomes |z| / (z . z) minus c), coloured by orbit traps, with the constant c orbiting.

- **Orbit Radius, Orbit Speed**: How far and how fast c moves; it changes the whole shape.
- **Iterations, Quality, Twist Per Step, Trap Type, Trap Scale**: Detail, per-step rotation and the colouring trap.
- **Zoom, Centre Drift**: View.

### Girih Stars (`girih_stars`)

Islamic star-and-polygon strapwork.

- **Star Points**: 4, 6 or 8 points per star; this also picks the square, hexagonal or 4.8.8 lattice.
- **Style**: Woven bands, thin lines, or coloured regions.
- **Tile Scale, Contact Angle, Angle Sweep, Morph Speed, Line Width, Interlace, Glow**: Geometry and animation.

### Glitch Blocks (`glitch_blocks`)

A glitch and datamosh look with no image input: block displacement, scanline offsets, tearing, RGB split, posterise and dropouts over a test pattern.

- **Base Pattern**: Gradient bars, test-card bars, diagonal stripes or noise.
- **Glitch Intensity, Block Size, Glitch Rate, Tear Amount, Channel Split, Crush**: The corruption. Changing Glitch Rate reshuffles the sequence.

### Voronoi Cells (`voronoi_cells`)

Animated Worley cells.

- **Style**: Flat cells, cracked-glass edges, distance rings or a faceted gem.
- **Shape**: What "nearest" means, which sets the cell shape: four-point stars at 0, diamonds (taxicab distance) near 0.3, round cells at 0.55 (the default), squares (chessboard distance) at 1. It sweeps smoothly, so an LFO on it morphs the whole pattern. It replaces the old stepped Metric switch.
- **Weight**: Gives each cell its own pull. At 0 every cell is equal; turned up, heavier cells push into their neighbours and the walls bend (a power diagram).
- **Cell Scale, Jitter, Speed, Edge Width, Edge Glow**: How many cells, how irregular, how fast they move, and the walls.
- **Palette, Hue Offset, Saturation, Brightness, Quality**: Four colourings and the usual colour controls; Quality adds antialiasing.

### Voronoi Dive (`voronoi_dive`)

An endless zoom into Voronoi cells: inside every cell are more cells, forever. Three generations are on screen at once, and the camera falls toward the middle of one cell. Each new generation brings its own cells and its own idea of "nearest", so the shapes keep changing on the way down: round, taxicab diamonds, chessboard squares, stars, bare glowing cracks, or weighted cells with bent walls.

- **Sync, Dive Clock**: With Sync on (the default), Dive Clock is the way through the current generation, 0 to 1, and every time it wraps back to 0 the dive moves on one generation. The stock default drives it with a rising ramp LFO (Triangle at slope 100%) every 4 bars, so a new generation lands on the bar line and a tempo change only changes the speed. Change the LFO's rate to 8 beats for 2 bars or 32 for 8 bars; a falling ramp (slope 0%) zooms out. Without an LFO, move Dive Clock by hand to fly in and out.
- **Dive Speed**: With Sync off, the dive runs freely at this speed; negative zooms out, 0 holds.
- **Ease**: 0 is a steady zoom; higher surges at the start of each generation (on the downbeat) and glides into the next.
- **Depth**: How much smaller each generation is than its parent, from about 2 to 8 child cells across.
- **Rule, Shape, Weight**: Rule Cycle walks the six shapes in turn, Random picks one per generation, Fixed uses Shape and Weight (as in Voronoi Cells) for every generation. Weight adds to the rule's own, so a kick on Weight works in every mode.
- **Style**: Cells (coloured glass with dark leading), Cracks (dark glass, glowing cracks) or Facets (lit gems).
- **Cell Scale, Edge Width, Edge Glow, Spin, Jitter, Wobble**: Cells across the screen, the walls (parents thicker than children), a twist from each generation to the next, how irregular the cells are and how fast they drift.
- **Hue Step, Palette, Hue Offset, Saturation, Brightness, Quality**: Colour change per generation and the usual colour controls. The stock default drains the colour in a breakdown.

Medium GPU cost (no gauge mark): about 15 to 21 ms a frame at 1080p on an Intel UHD at the defaults, more for star shapes; fine on a discrete GPU and at the web TV's size.

### Spectrogram (`spectrogram`)

The sound itself, scrolling: time runs along one axis and frequency along the other, so you can read the kick, the bassline and every note as it passes.

- **Layout**: Scroll (newest on the right), Rise (newest at the bottom), Ring (newest at the centre, flowing out) or Tunnel (newest at the rim, flowing in). **Mirror** puts the bass in the middle.
- **Scroll Speed**: About 2 to 60 seconds of sound on screen. A slow scroll still catches every hit: each column keeps the loudest moment of its slice.
- **Log Scale, Range**: Log Scale 1 gives every octave the same room, like a piano; 0 is the plain linear spectrum, where the bass is a thin strip. Range lowers the top frequency to zoom in on the bass and mids.
- **Tilt**: Music gets quieter toward the highs, so a plain spectrum is mostly bass. Tilt lifts the highs and trims the bass (0 to 6 dB per octave around 1 kHz) so the whole axis lights up; about halfway is even for most music. Each point on the axis also adds up all the sound in its slice of frequencies, the way a studio analyser does, so the highs show their full strength.
- **Floor, Gain**: The level shown as black, and the brightness. The spectrum is not auto-gained, so turn Gain up for a quiet input and Floor up to hide the background.
- **Age Fade, Palette, Hue Offset**: Darker history, and Fire, Ice, Rainbow (by frequency) or Mono colours.

### Scope (`scope`)

An oscilloscope in a feedback loop, in the spirit of classic music visualizers: the live waveform or spectrum is drawn as a glowing line or ring, and each frame the previous picture zooms, turns, warps and fades behind it, so the trace smears into tunnels, spirals and trails.

- **Trace**: Wave Line, Wave Ring, Spectrum Line (mirrored above and below the centre) or Spectrum Ring. A steady tone stands still on the wave traces instead of sliding.
- **Amplitude, Smoothing, Thickness, Ring Size**: The trace. Smoothing calms the waveform so cymbals don't fill it in.
- **Zoom, Rotation, Warp, Decay**: The feedback, per second: positive Zoom flows outward, negative inward; low Decay leaves long trails.
- **Hue Speed, Hue Offset**: The trace colour and how fast it cycles.
- The trails buffer is square, so on a widescreen output about half of its height is visible.

### Fractal Flame (`fractal_flame`, experimental)

**Not in release builds for now.** Where some of the variations came from is not settled, so the downloads leave the Fractal Flame out. Everything below describes a build made with `-Pflames=true` (see `docs/developer/flame_source.md`). Without it, there is no Fractal Flame source, no Flame rows in Preferences and no Import Flame item, and flame presets (Garden, imported flames) show ⚠ in the browser and won't load.

A fractal-flame generator: millions of points are pushed through a handful of randomly chosen transforms (xforms), splatted into a density buffer and tone-mapped, which gives the feathered, glowing filaments the technique is known for. It is the one generator built around **evolving** a look rather than just tweaking it. The math follows Draves & Reckase, "The Fractal Flame Algorithm" (credited in the licenses page, under Algorithm Credits).

**The genome.** A flame is up to six xforms (`X1`..`X6`) plus an optional final xform (`XF`). Each xform has a weight and colour, a *pre* and a *post* affine (rotate, scale, shear, move) and four variation slots. A variation is one of 98 shape functions: the paper's 49 (linear, sinusoidal, spherical, swirl, julia, blob, ...), 46 more (exp, log, the trigonometric and hyperbolic family, wedge, curve, bipolar, flux, ...), hemisphere, plusrecip and pre_blur (which blurs the point before the other variations act, so pair it with one); slots with parameters show them under variation-specific names. Every field is an ordinary parameter, so modulators, macros and MIDI/OSC learn work on all of them.

**Editing.** Open the deck's Edit row, SRC sub-tab. The tab strip has **Look** (camera, tone, quality), **Mods** (the performance handles below and `Mutation`), one tab per active xform and **XF**. `+ Xn` at the end reveals the next unused xform.

- **Units.** Every flame control reads 0-100 or -100-100 (angles -180-180), like the bundled generators. The numbers are positions on the control's range, not the shader's own units: for the zoom-like controls (Zoom, Magnify, Exposure) 50 means "unchanged" (1x) and equal steps are equal ratios; for Breathe and Warp 50 is neutral too; scales and shears span -4x..4x, moves -10..10, Gamma 1-4, Decay 0-0.98, Softness 1-10 px, Sharpness 0.5-8, Toe 0-5, Brightness 0-4, xform and variation weights 0-2 and -4..4. Flame presets saved before this change (including Garden offspring and imported flames) read as different values and need re-importing or re-making.
- **Spin, Breathe, Warp, Drift** (Mods): one parameter moves every xform at once: Spin adds to every rotation, Breathe scales every xform, Warp blends the non-linear variations up against linear, Drift offsets colour speed. The default macro knobs are **ZOOM, SPIN, WARP, EVOLVE**. EVOLVE sets `Mutation`, how far the next morph target drifts from the current flame (Breathe is no longer on a knob; bind it from the Edit row). ZOOM drives **Magnify** (Look tab, 0.25-4x, shown 0-100 with 50 = 1x), a zoom on top of the flame's own framing: **Zoom** and the centre belong to the genome and drift with the morph, so a knob on them would be overwritten while the deck morphs.
- **Decay** keeps the density buffer between frames. 0 renders each frame clean; a Decay of about 0.75-0.9 (77-92 on the control) fills in fine filaments from few points and leaves soft trails. Brightness is normalised, so changing Decay changes smoothness, not brightness. **Toe** removes isolated single-hit speckle; **Exposure**, **Brightness**, **Gamma**, **Vibrancy** shape the tone map, **Sharpness** the falloff of each splat (see Softness for its size).
- **Softness** is the size of each point in pixels (1-10 px, shown 0-100, default 22). Bigger points smooth a flame that has too few hits per pixel, such as a flame with a wide spread or a large deck; brightness is kept. Imported flames set it from the original's smoothing filter.
- **Smooth** (0-1, default 0 = off) blurs the sparse parts of a flame and leaves dense parts sharp: where there are too few hits per pixel it falls back to a coarser, averaged version of the picture, so scattered dots merge into soft filaments while bright cores keep their detail. Total light is kept. It costs a little GPU time while above 0. Imported flames start at 50.

**Evolving a look.** The die beside the deck row makes a brand-new random genome and frames the camera on it. Blank, exploded, collapsed and fog-like candidates are rejected automatically and re-rolled. Next to the die, the **R / M / P / B** button picks how the *next* morph target is chosen, for the die and for the deck's Rand morph:

| | Strategy | Next target |
| :-- | :-- | :-- |
| R | Random | an unrelated new genome |
| M | Mutate (default) | a drift away from the current genome; the `Mutation` parameter (Mods tab) sets the strength, so it can be modulated or put on a macro |
| P | Pool | one of your kept offspring (the Garden) |
| B | Breed | a cross of two Garden offspring (whole xforms from one parent or the other), then mutated |

The Garden starts with about 150 curated flames (`library/presets/garden/curated`, installed on first run; *Restore Factory Presets* brings back any you deleted), so Pool and Breed have stock from day one. Delete or add files there like any other. Pool and Breed fall back to Random/Mutate while the Garden is empty. They favour newer offspring (the newest is twice as likely as the oldest) and ones you starred in the Sources browser (three times as likely). Every new target brings its own framing, so the camera drifts along with the flame instead of staying where the first flame left it. The choice is saved with the preset when it is not the default.

**Keep, Skip and the Garden.** At the right end of the editor's tab strip, the star **keeps** what the deck is playing as a new *offspring* (in the middle of a morph it saves the nearer end, a real genome, not the blend; the preview image shows the blend): a normal preset in `library/presets/garden/` (`fractal-flame-0001.lsd`, ...) tagged `garden`, `gen:N` and `parent:<name>` for the offspring it was bred from, with a small preview image beside it. Offspring show up in Browse under *Saved presets > garden*, hovering one shows its preview, and they can go into playlists and queues like any preset. **Skip** throws away the genome the morph is heading to and picks another with the current strategy (the picture jumps to the new target at the current morph position).

**Quality and performance.** **Flame Quality** (Low / Medium / High, *Preferences > General*) sets how many points, drawing passes per frame and what sprite size every flame deck uses on this machine; cost is roughly proportional to points times passes. It is a per-machine setting, not saved in presets, so a flame looks the same, only smoother or rougher, on a slower or faster GPU. Low suits integrated graphics. Under *Preferences > General*, **Flame GPU Budget (ms)** (default 3 ms per flame deck, 0 = off) lets the app lower the point count automatically when a deck runs over budget and win it back when there is room, with unchanged brightness, so a show holds its frame rate on integrated GPUs. the Flame Quality tier's point count stays the ceiling.

**Transparency.** Black is transparent: the tone-map pass writes premultiplied alpha that follows the brightest channel, so a flame deck over the BG deck (or any layer beneath it) lets the background show through wherever the flame is dark. Brighter filaments cover more of what is behind them.

**Importing `.flame` files.** In the Sources browser, the `...` menu has **Import Flame...**. Pick a flame genome (your own file) and every flame in it becomes a Fractal Flame preset in `library/presets/imported-flames/`. Xforms, affines, the final xform, up to three variations per xform and the camera come across. Variations Fractal Flame does not have (super_shape, lazysusan and mobius are the ones skipped for now; `linear3D` and `spherical3D` come in as their flat twins `linear` and `spherical`, and the notes say so), values beyond a parameter's range, the tone settings, and any 3D camera do not (the palette does come across and is saved inside the preset, so it stays portable); the preset's notes say what was dropped. Imported flames come in with Toe 0 (the original has no toe, and a toe wipes out a sparse flame), a Softness from the original's filter, Smooth 0.5, and Decay 0.85, because they were made for millions of samples and this generator draws far fewer; lower it for crisp, trail-free frames. Flames whose attractor spreads far beyond the view (rings2-1.flame is one) still look sparse on a large deck even with Smooth (raise it, or Softness, for a softer look): a flame's shape is exact, but its smoothness needs samples. They are a starting point: tune Exposure, Decay and Toe to taste, and breed or mutate them like any other.

Fractal Flame is experimental: in a build that has it, it is listed with the other sources, but the web player can't play it yet.

---

## Deck Transform & Source Parameters (SRC Tab)

Every deck has an **SRC** tab (in its Edit row) that combines the deck's framing with the active generator's own parameters:

- **Gain**: the deck's opacity / intensity, before its level fader in the mixer. Its address is `Deck A/Gain` (and so on), so a MIDI, OSC or macro mapping to it keeps working whatever the deck plays. A preset, or a freshly picked source, sets its value.
- **Zoom**: scales the image from 0.1× to 5.0× (2D sources only). At 1.0 the source fills the frame height exactly.
- **Rotate Z**: rolls the image (2D sources only).
- **Generator parameters**: all of the generator's own inputs, after the framing controls.

**Native 3D sources** (the raymarchers such as Gyroid Hyperspace, Icosa-H3, 4D Hyper-Slice and the fractals) frame themselves, so the deck's Zoom and Rotate Z are left out in favour of the generator's own camera (`Rotate X`, `Rotate Y`, `Rotate Z`, `Zoom`).

To elevate any flat 2D source into 3D geometry (Tri-Axial, Cube Cage, Hex-Planar, or Tetrahedral Kaleidoscope), put the **3D Elevation** filter in any FX slot under the **FX** tab.

---

## Effect Slots (1–3)

Each deck has a chain of three effect slots that run after the source, left to right: FX1 feeds FX2, which feeds FX3. Master FX is a fourth chain of three slots, applied to the final mix (see [Performance Controls](performance_controls.md)).

Any effect can go in any slot, but order matters: a blur before a kaleidoscope looks different from a kaleidoscope before a blur. Each slot has its own bypass toggle and Dry/Wet blend knob, and bypassed slots add zero overhead.

In the Edit bay's **FX** tab the slots form an accordion: one slot's parameters are open at a time, and opening another collapses the first. Collapsed slots still show their effect and Dry/Wet percentage, and the chain Wet/Dry stays at the top. The **Chain Macro** section (Super Knob and Metaknobs) has its own chevron, so you can fold it away when you're editing slot parameters.

---

## Feedback

Feedback is an effect like any other: put **Feedback** in any slot to feed each frame back into the next render. This is what creates the liquid trails, echo tunnels, and smeared colour effects that give Liquid LSD its name. Where it sits in the chain decides what gets trailed: the effects before it are fed back with the image, the effects after it process the trails.

Its main parameters:

- **Decay** — How quickly the trail fades. Higher values = longer trails.
- **Gain** — Amplifies the feedback signal. Push it high for glowing, blooming trails.
- **Zoom** — Scales the feedback frame slightly each cycle, creating zoom-in or zoom-out tunnel effects.
- **Rotate** — Rotates the feedback frame each cycle. Combine with Zoom for spiral tunnels.
- **Hue Shift** — Rotates the hue of the feedback frame each cycle.
- **Blur** — Softens the feedback trail.
- **Chromatic Aberration** — Separates RGB channels in the feedback trail for prismatic fringing.
- **Kaleidoscope Segments** — Mirrors the feedback frame into segments each cycle.
- **Blend Mode** — How the fed-back frame combines with the new one.

Feedback is one of the most expressive parts of the system. It rewards experimentation.

---

## Wallpaper

**Wallpaper** tiles a window of the picture across the whole screen, using any of the 17 wallpaper groups: the 17 ways a pattern can repeat on a flat surface. Where Kaleidoscope folds the picture around one centre, Wallpaper repeats it endlessly in every direction.

- **Group** — Which of the 17 groups, named in the standard crystallographic notation with a hint. They run from the plain to the busiest: slanted cells (*p1*, *p2*), rectangular cells with mirrors and glides (*pm* to *cmm*; a glide is a flip plus a half-cell slide), square cells with quarter turns (*p4*, *p4m*, *p4g*) and hexagonal cells with third and sixth turns (*p3* to *p6m*, the last a full hexagonal kaleidoscope). Each roll picks a new one.
- **Scale** — How many cells fit on the screen, from about 2 to 32 high. The Metaknob drives it, and the kick punches it in.
- **Rotation** — Turns the whole wallpaper.
- **Offset X / Y** — Slides the wallpaper. The stock setting drifts it sideways over 32 beats.
- **Source X / Y** and **Source Size** — Which part of the picture fills a cell, and how much of it. These change the look the most: move them across the picture to find different patterns in the same source.
- **Cell Shape** — Leans the slanted cells (*p1*, *p2*) or stretches the rectangular ones (*pm* to *cmm*). Square and hexagonal groups ignore it.

The **wallpaper** factory chain runs it on its own, rolling a new group each time it loads.

---

## Gasket

**Gasket** folds the picture through mirrors and a mirroring circle, over and over, until it fills a disk with tiles that shrink without end toward the rim: a Poincaré-disk tiling. Where Kaleidoscope folds the picture around one centre and Wallpaper repeats it on a flat grid, Gasket packs it into circles within circles. The **Hyperbolic Tiling** source draws the same kind of tiling as coloured tiles; Gasket fills it with whatever comes before it in the chain.

- **Tile Sides / Tiles Per Vertex** — The tiling: tiles with 3 to 8 sides, 3 to 8 of them meeting at each corner. Only pairs that curve enough tile the disk; for the others Tiles Per Vertex is raised to the nearest one that does (3 sides needs at least 7, 4 sides at least 5, 5 or 6 sides at least 4). Each roll picks a new pair.
- **Bend** — At 50% the tiling is exact. Higher pushes the mirroring circle out: the tiles pinch and fewer copies fill the frame, until near 100% only a few bulging ones are left. Lower pulls it in and the tiles crowd toward the centre, overlapping. The stock setting breathes in and out of the exact tiling over four bars.
- **Twist** — Turns the plane a little at every fold, so the tiling breaks into spiralling shards.
- **Depth** — How many times a point may be folded, 4 to 32. Lower leaves the outer rings plain.
- **Zoom** — Frames the disk; at 50% it fills the screen height. The Metaknob drives it, and the kick punches it in.
- **Drift** — Slides the view through the tiling: tiles flow out of one side of the rim and in at the other. The stock setting glides there and back over 64 beats.
- **Rotation / Spin Speed** — Turns the disk, or keeps it turning.
- **Center X / Y** — Moves the disk on the screen.
- **Source X / Y** and **Source Size** — Which part of the picture fills a tile, and how much of it. Move them across the picture to find different patterns in the same source.
- **Depth Shade** — Darkens each deeper ring of tiles.

Outside the disk the picture is mirrored in the rim. Tiles too small to see near the rim fade to the picture's average colour instead of shimmering. The **gasket** factory chain runs it on its own, rolling a new tiling each time it loads.

---

## Loading Your Own ISF Shaders

Liquid LSD uses the standard **Interactive Shader Format (ISF v2.0)** for custom generators, effects, and transitions. Any ISF shader from [editor.isf.video](https://editor.isf.video) or similar sources will load directly into the app.

### Where to put your shaders

Drop `.fs` (and optional `.vs`) shader files into the right folder:

- **Generators** → `library/sources/` (or your system's standard ISF directory)
- **Post-processing effects** → `library/filters/`
- **Mixer transitions** → `library/transitions/`

The app reads the ISF JSON header inside each shader file, automatically lists its parameters in the deck's SRC tab, and makes every one of them available to modulators, macros and MIDI/OSC learn. No configuration required.

### Audio in your shaders

Shaders can read the live audio through the `audioFFT` sampler (Shadertoy-style `iChannel0` is the same texture), a 512x2 single-channel texture. Row 0 (`y = 0.25`) is the spectrum: 512 bins from 0 Hz to half the sample rate, 0 to 1 on a decibel scale (full scale is 1, -80 dB is 0), with a quick decay so bars fall smoothly. Row 1 (`y = 0.75`) is the waveform, centred on 0.5. Example: `float level = texture(audioFFT, vec2(pow(uv.x, 2.0), 0.25)).r;` gives a bar height with more resolution at the low end.

ISF shaders written for other hosts can instead declare their own audio inputs, as the ISF spec describes: an input of `"TYPE": "audioFFT"` gets the spectrum and `"TYPE": "audio"` gets the waveform, each as a 512x1 image under whatever name the shader gives it. The audio visualizers from the official ISF collection (FFT Spectrogram, Radial Spectrogram, FFT Color Lines, FFT Filled Waveform, Audio Waveform Shape) run as they are, and the stock Spectrogram and Scope use these inputs too. The web TV provides the same textures, so these shaders also run there. The audio is mono, so a shader's stereo mode shows the same signal on both sides.

Mouse uniforms (`iMouse`, `u_mouse`, `mouse`) always read the centre of the frame with no click: the app's cursor is you working the controls, so it never steers the picture.

### Naming and 3D sources

A shader's file name (without `.fs`) is its id, which presets use to find it. Two shaders with the same file name can't both load: the first one found wins and the other is skipped with a warning in the log, so rename one of them. This includes a shader named like a bundled one (`metaballs.fs`).

A shader that frames itself in 3D can add `"is3D": true` to its ISF header, so the deck's 2D Zoom and Rotate Z are hidden. Inputs named `RotateX` and `RotateY` (or `Rotate X` and `Rotate Y`) count as 3D too. Deck Zoom and Rotate Z act through `isf_FragNormCoord`, so a 2D shader that computes its coordinates from `gl_FragCoord` alone won't zoom or rotate with them.

### Marking a shader as GPU-intensive

Heavy shaders (raymarchers, fractal folds with many iterations) can run slowly on integrated graphics. To warn users, add an optional `LSD_COST` key to the ISF header: `1` light, `2` medium, `3` heavy.

```json
"LSD_COST": 3,
```

Shaders declared `3` show a gauge mark in the browser, and their tooltip says they may run slowly on integrated graphics. The bundled raymarchers and fractals are all declared `3`. Other ISF programs ignore the key. If a shader is slow, lowering iteration or step-count parameters helps more than anything else.

### Speeds: integrate, don't multiply by TIME

If a shader moves with `TIME * Speed`, every change of Speed moves the picture by `TIME` times the change, and `TIME` keeps growing while the app runs: an hour into a set, an LFO or the music on Speed makes the picture jump every frame. Declare the speed as a phase instead and Liquid LSD adds it up frame by frame:

```json
"LSD_PHASES": { "FlightPhase": ["FlightSpeed"] },
```

Then use `FlightPhase` where you had `TIME * FlightSpeed`. Each phase is a `float` uniform; list two inputs (`["Speed", "Shear"]`) when one scales the other. Changing the speed now only changes how fast things move. Other ISF programs ignore the key and leave the phase at 0, so the shader stands still there. All bundled sources and effects work this way.

### Standard ISF search paths

Liquid LSD also scans these locations at startup:

| Platform | Path |
|----------|------|
| macOS | `/Library/Graphics/ISF/` and `~/Library/Graphics/ISF/` |
| Windows | `C:\ProgramData\ISF\` and `%LOCALAPPDATA%\ISF\` |
| Linux | `/usr/share/isf/`, `/usr/local/share/isf/`, and `~/.local/share/isf/` |

### Adding custom folders

Go to **Preferences → Shader Locations** to add any folder at runtime — handy for USB drives or git repos full of shaders. The status column shows whether each folder is active, missing (e.g. a USB stick that's not plugged in), or unreadable. Hit **Rescan Now** to pick up new files without restarting.

### Adding shaders while the app runs

New shader files are picked up by **Rescan Now** (Preferences → Shader Locations). A shader that's already loaded keeps the version it started with until you restart the app; editing it on disk doesn't change what plays. A generator that fails to compile shows a red checkerboard; Browse marks it ⚠ *failed to compile*, and hovering it shows the first compiler error (the full one is in the log).

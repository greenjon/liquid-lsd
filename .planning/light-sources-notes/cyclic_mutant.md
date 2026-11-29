# cyclic_mutant (Mutant Automaton, 2026-11-29)
Self-mutating cyclic CA, after an Instagram video (a rule that changes every bar, stamps, a doubling grid). No LSD_COST, no is3D. Passes: `ctrl` 2x1 persistent, simA..simD 512x512 persistent RGBA8 (chained sub-steps as in cyclic_ca), display.

## Inputs (12)
Mutate, Stamp (triggers: rising edge past 0.5), Wildness (pool size 6..12 rules, jitter of T and C above 0.5), StampSize, StampAmount (0..3 stamps per mutation), Speed (4..90 gens/s, cap 4/frame), GridMode (STEP 0..3: Breathe / 128 / 256 / 512, LABELS), PaletteMode (STEP 0..4: Random / Classic / Ember / Deep Sea / Neon, LABELS), HueOffset, Saturation, Brightness, Quality (<0.34 crisp, default 0.2).
New discrete name `GridMode` added to BundledIsfRangesTest.

## Why the triggers are inputs
Shaders get no beat uniform (only TIME, TIMEDELTA, FRAMEINDEX, PASSINDEX, RENDERSIZE, DATE). The stock default drives Mutate with a 4-beat SINE LFO (depth 0.5, dc 0.5: rises through 0.5 once per cycle) and Stamp with audio_flux_bass SNAP depth 1. SINE, not SQUARE: square goes through the morph/hold shaper.

## Rule pool (R, T, C, hood), all checked alive from noise at 256, 20 s, NVIDIA
perfect spirals 1/3/4/M, rainbow octagons 1/1/16/M, 313 1/3/3/M, CCA 1/1/14/vN, imperfect 1/2/4/M, squarish 2/2/6/vN, cyclic spirals 3/5/8/M, maps 2/3/5/vN, stripes 3/4/5/vN, turbulent 2/5/8/M, fossil debris 2/9/4/M, lava lamp 2/10/3/M. Dropped: R3/T10/C3/vN (froze). A pick equal to the previous mutation's moves on by one.

## Measured
Intel UHD TGL GT1, 1080p, GridMode 512, Wildness 1, Speed 1, mutate every 2 s, stamp every 0.5 s: median 4.5 ms, p95 10.3, max 15.7. NVIDIA: ~0.15 ms.
Web: shader_check ok; render_check RC_ONLY=cyclic_mutant ok (source evolves into spirals; stock preset ok).

## Harness
`mutant-harness.kt.txt` here: copy it to `src/test/kotlin/llm/slop/liquidlsd/rendering/isf/MutantScratchRenderTest.kt` to run (adapted from heavy-sources-notes/render-harness.kt.txt). Env: MUT_OUT, MUT_FRAMES, MUT_PERIOD (s per Mutate edge), MUT_STAMP, MUT_RULE=0,1,.. (forces a pool index), MUT_OVER, MUT_W/H. Composite rgb*alpha before judging: the display stores colour/alpha (black is transparent), so dark shades look bright without it.

## Open
- 512 vs 1024 (user: try 512 first).
- Palette hue is uniform in HSV, so greens come up often; tune after a look.
- On the web TV rotation since TV v74 (2026-11-29).

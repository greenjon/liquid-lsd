# kuramoto (Kuramoto Field, 2026-12-03)
Coupled-oscillator field, from a text suggestion (equation + "K sweeps static → spirals → global pulsing"). No LSD_COST, no is3D. Passes: `ctrl` 2x1 persistent, phA..phD 512x512 persistent RGBA8 (chained sub-steps, cyclic_mutant layout), display.

## Design choices
- Rotating frame: phi = theta - Drive. Drive (beat-locked ramp, 1 bar, in the stock default) and PulsePhase (LSD_PHASES) only rotate the display; frequencies are zero-mean. Entrain = -F sin(2 pi phi), so "lock to the beat" is exact, no tempo inference in the shader.
- 16-bit phase in RG with stochastic rounding (8-bit-safe for the web, no FLOAT pass).
- `+ sin(alpha)` on the Sakaguchi term so a synced field does not spin with Twist.
- Natural frequency = 60% smooth value noise (8 blobs per grid: pacemakers → target waves) + 40% grain.
- Step capped at 0.5 / (K(1 + 2 sin a) + F).

## Look at defaults vs knobs (Intel, 480x270, 20 s)
Coupling 0.1 static, 0.25 waves, 0.6-1.0 rotating spirals. Spread 0 settles into static defect pattern, 0.8 dense target rings. Noise 0.6 static. Range 0.6 broad rings/blobs. Twist 0.8 defect turbulence. Range 0.7 + Twist 0.85 noisy/coherent patches (chimera-like). Entrain 0.5 locks the frame flat; 0.25 leaves a few spirals.

## Measured
Intel UHD TGL GT1 1080p: defaults 3.1 ms median; Pulse view 3.0; Grid 512 + Range 1 + Noise 0.5: 7.6 ms. Web: shader_check ok, render_check RC_ONLY=kuramoto ok.

## Harness
`kuramoto-harness.kt.txt`: copy to `src/test/kotlin/llm/slop/liquidlsd/rendering/isf/KuramotoScratchRenderTest.kt`. Env as the mutant harness (MUT_OUT, MUT_FRAMES, MUT_OVER, MUT_W/H, MUT_TAG); MUT_PERIOD = seconds per Kick edge (0 = none), MUT_DRIVE = seconds per Drive ramp.

## Open
- Not seen in the app with music. Drop-lock strength (Entrain + audio_drop 0.45) is a guess.
- FX version (natural frequency from the input's luminance, output hue-rotates or displaces the input): not built.

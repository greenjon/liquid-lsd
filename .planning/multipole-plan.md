# Multipole Flow source (`multipole`), plan 2026-12-17

Idea: a reel by another artist (tkz, "HEXAPOLE", watched as video frames only, no code seen): field lines of six
alternating log poles, marching dashes, rainbow particle bursts at the poles, symmetry torn by chaos. The user
wants the visuals, not the HUD (title, formula, frame counter, centre glyph, hexagon frame are non-goals).

## Field
Poles p_k on a ring, charge q_k = s_k (1 + i b_k), s_k = +-1 from Pattern (Alternating / Same / Pairs), times -1
when Flip > 0.5. Complex potential W = sum q_k log(z - p_k):
- psi = Im W = sum s_k (theta_k + b_k ln r_k): streamlines. The theta part jumps by 2 pi s_k at the atan cut, so
  lines every 2 pi / L with whole L are seamless; line index mod L is seamless too (hue per line).
- phi_a = sum s_k ln r_k: the potential without the swirl term (single valued, no cut). Increases along the flow,
  so dashes `fract(phi_a D / 2 pi - FlowPhase)` march with the flow, seamless for any Swirl. Equipotential dots use
  it too.
- Both gradients are analytic (no fwidth across the cuts): |grad psi| = |W'|, grad phi_a = sum s_k (z-p)/r^2.
  Line and dash widths are measured in pixels from them; lines fade where they pack tighter than a few pixels.
- Real parts stay +-1 (Order only moves poles and wobbles b), or the seams come back.

## Order (symmetry <-> chaos)
Order 1: exact N-fold ring. Lower: each pole wanders on its own sine orbit (Wander speed, an LSD_PHASES phase),
its swirl b wobbles, and the ink gets curl-noise turbulence. One knob.

## Ink (the chaos layer)
One persistent 1024 x 1024 RGBA8 pass covering the frame's square crop: semi-Lagrangian advection by the same
velocity conj(W') (soft-capped near poles), decay per Trail, dithered against 8-bit stall, speckles of palette
colour sprayed within a small radius of every pole (sources spray out, sinks suck in), more on Kick. Web-safe.

## Inputs
Poles 2-12, Pattern, Layout (Ring / Two Rings (inner ring counter-turns) / Ring + Centre), Radius, Swirl, Order,
Wander, Spin, Flip, Lines 4-32, Dashes, Flow, Dash Length, Rings (equipotential dots), Line Width, Ink, Trail,
Kick, Color (share of coloured lines vs white), Palette, Hue Offset, Saturation, Brightness.
Phases: SpinPhase (Spin), FlowPhase (Flow), WanderPhase (Wander).

## Stock default
Flip on a 2-bar square LFO (flow reverses on the bar), Kick from audio_flux_bass (ink bursts), Order dips on
audio_drop, Spin nudged by bass; randomized Poles/Pattern/Layout/Swirl/Palette. Macros: ORDER, SWIRL, INK, FLOW.

## Done bar
Shader in library/ + default_sources/, registry, tooltips, stock default, tests (GeneratorDefaults, ranges),
shipped hash, web shader/catalog/stock preset/playlist/TV_VERSION (not published), user guide, release notes x2,
licence + clean-room rows, rendering notes, DECISIONS count, checklist item, regenerated help pages.
Verify: unit tests for touched areas, headless scratch renders (Intel), web shader_check.

## Built 2026-12-17
- Poles first computed per pixel in both passes: 14.7 ms at 1080p on the Intel UHD. A 32 x 2 `poles` pass (16-bit
  RGBA8 encoding) brought it to 6.6 ms at the defaults; 19 ms with Two Rings of 12 (24 poles).
- Ink: plain exponential fade left a soft one-hue haze per pole (bilinear resampling blurs speckles). Fixes: small
  linear fade on top, hue running with time (each streak a little spectrum), ink squared in the display.
  Holding Kick up floods the sinks with rainbow galaxies; real kicks (SNAP, 120 ms) only spray bursts.
- Harness: `.planning/light-sources-notes/multipole-harness.kt.txt` (copy to src/test/.../isf/MultipoleScratchRenderTest.kt;
  env as the Kuramoto harness, MUT_FLIP = seconds per Flip half-cycle; integrates the three LSD_PHASES).
- Open: not seen in the app with music; default ink strength and the 2-bar flip are guesses (checklist item).

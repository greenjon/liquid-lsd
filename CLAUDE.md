# Liquid LSD

Real-time VJ app for live performers: Kotlin/JVM, LWJGL 3 (GLFW + OpenGL 3.3), imgui-java, JACK audio.
Desktop targets are Linux and macOS (x64/ARM64) and Windows x64. `web/` is the web TV (https://spaz.org/tv/).
`ARCHITECTURE.md` maps the code; `DECISIONS.md` says why it is that way.

## Hard constraints

Breaking one of these causes audio dropouts or native crashes, often with no failing test.

1. **The audio callback never allocates, blocks or logs**, because a GC pause or lock there is an audible xrun.
   This covers `AudioEngine`, the JACK callback and the DSP they call. Skill: `jack_callback_safety`.
2. **GLFW and OpenGL calls run only on Thread 0**, because the GL context lives there. Other threads queue work that
   Thread 0 drains, or hand data over through lock-free buffers. Skill: `lwjgl_thread_restriction`.
3. **ImGui wrapper objects are fields, not per-frame locals**, and `ImGuiStyle` / `ImFontConfig` need `.destroy()`,
   because native memory is not garbage collected. Skill: `imgui_memory_management`.

Keep the ZGC flags in `build.gradle.kts`: other collectors pause long enough to drop frames and audio.

## Checks

- `scripts/check.sh` runs the unit tests and the web content check. Run it before calling work done.
- `./gradlew compileKotlin` is the quick type-check.
- Skill `verify`: look at a change in the running app.
- Ask before running `web/checks/render_check.mjs`: it runs for 10-30 minutes and overheats the laptop.
- `testAudioHardware` opens real audio devices and can disturb other apps, so it needs permission.

## Releases

Every push to `main` publishes a release (`.github/workflows/release.yml`). Don't push work that isn't ready to ship.

## Docs are part of the change

Nothing fails when docs drift, so update them in the same commit:

- `RELEASE_NOTES.md` and `docs/release_notes.md`: the same entry in both, under `[Unreleased]`.
- `docs/user_guide/` for anything a user sees, `docs/developer/` and `ARCHITECTURE.md` for structure.
- A tooltip on every new control.
- `DECISIONS.md` holds lasting decisions only: an invariant, an accepted trade-off or a rejected alternative. Rewrite the
  topic's entry in place; never append dated entries. `docs/archive/DECISIONS-history.md` is frozen.

## UI text

Use `Icons.*` (Lucide) for icons and no emoji in ImGui strings: the font atlas has no emoji glyphs, so they render as `?`.
Symbols such as `±`, `→`, `—` and `•` are in the atlas.

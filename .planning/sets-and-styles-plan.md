# Sets and Styles (v1.0)

Status: approved 2026-12-20. Steps 0-6 are built on branch `sets-and-styles`. Left: tune the factory Styles by eye with the user.

A **Set** is what plays: the five queues. A **Style** is how it moves: triggers and timing. They are separate files, so any Set
runs under any Style. Neither holds the live picture; the old global preset did, and was dropped as not useful.

## What each file holds

| | Set (`library/sets/*.lsdset`) | Style (`library/styles/*.lsdstyle`) |
|---|---|---|
| Holds | Items of all five queues (links, as in playlists); Repeat and Shuffle per queue | Randomize A/B/BG/PV/All and queue Next/Prev modulators; Auto on/off for A/B, BG, Transition; crossfade time with its modulators |
| Leaves out | Playing position, deck contents, Auto | Levels, crossfader position, FX chains, tempo, MIDI/OSC mappings, sampler strategy (in deck presets) |

## Recall rules

- **Set:** replaces the queues and loads nothing. Every position goes to -1, so the next advance plays item 1. A deck already staged
  for Auto-VJ still goes first. One undo step puts all five queues back. Missing files are toasted with a count and stay in the file.
- **Style:** takes effect at once, without a jump in the picture:
  - Call `syncQueueTriggerPrevValues` after applying, so a trigger already high doesn't fire an advance.
  - Re-initialise each deck's `morphController` (and `morphControllerAll`) from what is on screen. Its old end states would otherwise
    snap back. An LFO can be mid-wave at recall, so the morph must also wait for the next start of its wave, or it starts part-way.
  - Keep each trigger's live `mappedMidiId` and `midi_cc_*` modulators; never save them. `applyDto` overwrites both today.

## Steps

0. Done: the session saves all five queues and the Randomize triggers; `SessionSerializer.restoreQueues`, `QueueEngine.restoreSaved`.
1. `SetDto` and `StyleDto`, a `ShowFiles` save/load object (AtomicFile, IO on `presetIoExecutor`, apply on Thread 0), and unit tests for
   the recall rules above.
2. Library upkeep: `LibraryRefs.relocate` / `forget` / `impact` include Sets, so renaming a preset doesn't break a show.
3. UI: a Set and a Style menu (pick, Save, Save As, Rename, Delete) on the Library tab line. The plan had Style in the Clock row, but that
   row is only on the MIXER page and has no room at 1280x720. Both show the loaded name and an unsaved mark. Tooltips on every control.
4. Commands `show.set_next/prev` and `show.style_next/prev` in `GlobalCommands`, so MIDI, OSC and the keyboard can recall them.
5. Factory Styles: Hard Cuts, 4-Bar Morphs, Slow Drift, Hands On (no automation). Tuned by eye in the app with the user.
6. Docs, both release notes, a DECISIONS.md entry (two files, not one; no live picture), an in-app check, checklist items.

Later, if wanted: a Show file that names one Set and one Style.

## For the user to decide

- The FX queues have no Auto: they step only by hand or controller. A Style therefore can't change effects on its own. Adding Auto to the
  FX queues would fix that, and is a separate piece of work. Recommended: ship Sets and Styles first.

# Factory content updates itself

Status: built 2026-12-23, checked in the real app on a copy of a 0.9.224 library. Not yet seen by the user.

**Problem.** `FileSystemManager.ensureDefaultLibrary` copies the factory presets, FX chains, transitions, playlists and Styles into
`library/` once, then `library/.defaults_installed` stops it for good. Later fixes never arrive. On 2026-12-23 the dev library held 16
retired chains, 61 old `web-*` copies, 12 old presets and 8 old transitions. Many held values from before the inputs moved to 0..1, so
they loaded clamped to maximum.

**Goal.** At startup, a factory file nobody edited becomes the current version. An edited or deleted one is never touched.

## Approach

Do what the bundled shaders already do (`VisualSourceRegistry.ensureDefaultSources`): ship a list of the hash of every version ever
shipped. A library file whose hash is on the list is unedited. This also repairs existing installs, which a record made at install time
could not do, because they have none.

Differences from the shader version:

- **Hash the content, not the bytes.** Parse the JSON, drop `name` and `tags`, sort the keys, round the floats, then hash. Favourites and
  tags rewrite the file, and formatting has changed between versions; neither is an edit of the look. Plain-text playlists are hashed
  without comment lines.
- **Keep the user's `name` and `tags`** when replacing the rest.

## Rules at startup

| Library file | Action |
|---|---|
| Same as the current version | Nothing |
| An older shipped version | Replace, keeping name and tags |
| Edited (hash not on the list) | Keep, and log it |
| Missing, installed before | Leave deleted |
| New in this version | Add |
| Retired, unedited, not used anywhere | Move to `library/.retired/` |
| Retired, but edited or used by a queue, playlist, Set or session | Keep |

"Installed before" needs a record: `.defaults_installed` gains the list of factory names it has seen. An existing marker has no list, so
the first run compares each missing file's first shipping date with the marker's install time: only later ones are added. Restore Factory Presets still brings back whatever is missing.

## Steps

1. `scripts/shipped_content_hashes.py`, modelled on `shipped_source_hashes.py`, with `--check`. It walks git history for `defaults/` and
   `web/presets`, `web/fxchains`, applying the build's `web-` renaming, and records old locations such as `presets/web/`. A test fails
   when a current file is missing from the list. The hash rule exists in Python and Kotlin, so a shared fixture checks they agree.
2. `presets/FactoryContent.kt`: a pure function from (library, bundle, hash list, seen names) to a list of actions, plus the code that
   applies them with `AtomicFile`. `ensureDefaultLibrary` calls it.
3. Order: run where `ensureDefaultLibrary` runs now, before anything loads. `PresetMigrator` rewrites presets when they load, which
   would make an old factory file look edited.
4. Retired files, using `LibraryRefs.impact` to see whether they are in use. It must also cover the saved session, which isn't loaded yet.
5. One toast when something changed ("Updated 12 factory presets"), and the details in the log.
6. Tests on a temporary folder: every row of the table, a second run that changes nothing, and an interrupted run. Move
   `testEnsureDefaultLibraryInstallsDefaultsAndRespectsMarker` there too: it runs Restore on the real `library/` today, so each test run
   puts back factory files the developer deleted.
7. Docs: both release notes, `getting_started.md` (Upgrading), `preset_management.md` section 7, `DECISIONS.md`.

## Limits

- A session stores its own copy of what is on the decks, so an old look stays there until it is loaded again.
- Old presets already rewritten by `PresetMigrator` count as edited and are kept.
- Every change to factory content means running the script again. The test catches a miss.

## Decisions (user, 2026-12-23: yes to both recommendations)

1. **Retired files:** move the unused ones to `library/.retired/` (recommended), or leave them where they are?
2. **New factory files:** add them to existing libraries (recommended), or only through Restore Factory Presets?

## Not in this plan

Gradle runs and downloaded copies each have their own library, inside their own folder. Sharing one library (say, in the home folder) is a
separate change, with its own migration and an effect on portable USB-stick use.

# Presets & Library

Presets are the core unit of work in Liquid LSD. A preset captures the complete state of a deck — every parameter, every modulation connection, every note you've added — into a single `.lsd` file. The library and playlist tools are built around organizing and performing with those files.

---

## Presets

### What a preset contains

- All visual parameter values (geometry, colour, view, feedback)
- Every modulation setup (LFOs, audio connections, sequencer patterns, MIDI assignments)
- Parameter notes (if you've added any)

### Saving a preset

- **`Ctrl+S`** — Saves the active deck's preset to disk immediately. If the deck doesn't have a saved file yet, it opens a **Save As** dialog instead.
- **`Shift+Ctrl+S`** — Always opens the Save As dialog, even for already-saved presets. The suggested name gets `_copy` appended so you don't accidentally overwrite the original.
- **Which folder** — The Save As dialog has a **Folder** dropdown. It starts in the folder of the preset the deck was loaded from, so a variation lands next to its original. For a deck with no saved file, it starts in the folder selected in the Library tree, or else at the top level. Saving FX, chains and transitions works the same way.
- **Names** — A name becomes the file's name, so it can't contain `/ \ : * ? " < > |`, start with a dot, end with a dot, or be one of the names Windows reserves (`CON`, `NUL`, `COM1` and the like). The dialog says what's wrong under the field and won't save until it's fixed. Accents and other letters are fine. The same rule covers Rename, New Playlist, Export as playlist and folder names.

When you modify a loaded preset, a `*` appears next to the deck name to show there are unsaved changes. A generator you picked without loading a preset is tracked the same way: tweak it and the deck shows `*`. Editing a knob's label or its targets counts as a change; turning a knob does not.

### Loading onto a deck with unsaved changes

Loading a preset, picking a generator, ejecting, or using Copy / Move / Swap onto a deck that has unsaved changes asks first: **Save**, **Discard** or **Cancel**. Tick **Don't ask again** on the prompt to always discard from then on (Ctrl+Z still undoes preset and generator loads). You can change this in **Preferences → General → Manual Load Dirty Behavior**:

- **Prompt** (default) — Ask each time.
- **Discard** — Overwrite without asking.
- **Auto-Save** — Save the deck's preset first, then load.

Press **Ctrl+Z** after loading a preset or changing a generator to put back the previous deck, its knobs and its preset name. FX changes undo the same way wherever you make them (Perform rows, Edit, the Library): picking, clearing, pasting, dropping, swapping, resetting and reverting slots and chains. Shortlist stepping and FX queue steps don't. Picking or clearing the mixer transition from a bound list (after clicking it on its row) can be undone too. Eject, Copy / Move / Swap and Library loads of transitions can't be undone yet. Drag one monitor onto another and pick from the menu: Move, Copy or Swap, each for Source, FX or Source + FX. Copy, Move and Swap carry the knobs along with the source, so the knobs on the target deck control the copied parameters. A preset saved without knobs gets the generator's default knobs.

### The `.lsd` format

Presets are plain JSON files stored in `library/presets/` (and subfolders). You can open them in any text editor, back them up, share them, or paste them as JSON using **Copy Preset JSON** / **Paste Preset JSON** from the right-click context menu.

### Copying settings between decks

Right-clicking in the **VALUE** column (or in Deck Controls) gives you copy and paste options to clone parameters from one deck to another. You can also copy individual modulator cells and paste them onto other parameters — see the [Modulation](modulation.md) page for details. You can also use the keyboard shortcuts CTRL-c and CTRL-v to copy and paste (or Command-c and -v on Macs)

### Unsaved changes & the Auto-VJ queue

The prompt above is for loads you start yourself. If Auto-VJ switches presets while a deck has unsaved changes, you can control what happens in **Preferences → General**:

- **Skip** — Don't load the next preset until changes are saved or discarded.
- **Auto-Save** — Automatically save the current state before switching.
- **Auto-Discard** — Discard changes and switch immediately.

---

## The Library Panel

The Library panel spans the left and middle columns. That column has four views:

- **Perform** — The Performance rows sit above the Library, which fills the rest of the window. This is the everyday view for playing a set.
- **Edit** — Click a row's **gear** and the Library goes away completely. That row's pair of rows and its parameters fill the column, so you have room to fine-tune presets and FX. Press **Esc**, **Back** or the lit gear to get back to Perform.
- **Pair view** — When you pick something for a deck whose rows are not on the current page (for example clicking the BG monitor while the A/B page is up), the Library goes away too: that deck's SRC and FX rows (or, for Transitions and Master FX, the Master pair's two rows) stay on screen with the same browser below. Press **Esc** or **Back** to return to Perform.
- **Library** — The Library fills the whole column and the Performance rows are hidden. Use this when you're building or editing playlists and queues.

Press **`Space`** (when the cursor isn't in a text field) or the button at the right of the Library's title bar to switch between Perform and Library. From Edit or the pair view, `Space`, `Ctrl+F` or `/` closes them (cancelling any armed Add Target or Learn) and brings the Library back; **Esc** from there returns to the Edit or pair view you left, with the same slot.

The Performance rows have a fixed height, so the Library gets whatever window height they leave: a taller window means a taller Library.

### Picking for a slot: the Library applies in place

Click a source name, an FX chain name, an FX slot or the transition name on a Perform row, and the Library below starts applying to that slot. Nothing moves. The slot is outlined on its row, the list's border takes the row's colour, and the Library's tab line shows the slot's name (for example "● Deck A · FX 1") in a pill of the row's colour. The outline and the pill breathe slowly together, so you can find both on a busy screen and see that they belong together. The name comes with its buttons (**Save**, **Clear Slot** / **Clear Chain**) and a **✕**. A deck monitor, the main output monitor or the Master **M** badge does the same for a deck's source or the Master FX chain.

- **Click** a row to apply it; the list stays, so you can try several in a row. `Ctrl+Z` undoes each pick.
- **Double-click** applies the row and goes back to the plain Library.
- **Esc**, the **✕**, or clicking the slot on its row (or the monitor you started from) again stop without applying. Changing page stops too.
- Only rows the slot can take are listed, and the row that is applied is tinted.
- Pick another tab and the name greys out ("paused"): that tab is the plain Library. Going back to the slot's tab, or clicking the slot again, picks up where you were.
- `Space` (or maximizing the Library) pauses the binding while the Library fills the column; `Space` again or **Esc** brings it back. `Ctrl+F` or `/` keeps it and just jumps to the search box.
- On a deck with unsaved changes the first pick asks Save / Discard / Cancel; your answer is reused while that deck stays bound.

The pair view works the same way, with its header line instead of the tab line: **Back**, a **Browse | Params** switch (Params opens the full editor for the half you last touched; Edit's own header has the same switch to come back), the target and its buttons, and what the queue plays next. Edit and the pair view keep this line in the same place, so switching between them moves nothing. The Master pair (Transitions + Master FX) starts on the Master FX chain, or on the transition if you touched that last.

### Library View Mode (`[ Sources ]` / `[ FX ]` / `[ Transitions ]` / `[ Macros ]`)

Toggle between sources, FX, transitions and banks (macro banks and Perform pages) using the segmented mode button in the top-left of the Library menu bar. Sources, FX and Trans share one three-part browser:

- **Folder tree** (left) — **All**, **Recent** (the last 20 items you loaded or applied, newest first, kept across restarts), **Favorites**, the kind's sections (Sources: stock sources, saved presets and live external video; FX: stock filters, saved single FX and saved chains; Trans: stock transitions and saved transitions), and a **Playlists** group with one entry per playlist. Arrows fold a group open or shut. Each entry shows how many items it holds (none when empty). Click one to list it. A playlist is just another tree entry: select it to see and edit its rows. The list-plus button above the tree makes a new, empty playlist.
- **Tags** — Tags work like crates: an item can have any number, and the **Tags** group in the tree (folded at first) lists every tag of the tab with a count. Pick a tag to list everything that has it. Right-click any saved row (or a multi-selection) for **Add Tag...** (type new tags or click existing ones) and **Remove Tag**, or drag rows onto a tag in the tree. Right-click a tag for **Rename Tag...** and **Delete Tag...** (which removes it from every item; the items stay). Tags are stored in each file, so they travel with it; stock items have categories instead and don't appear under Tags.
- **Folders** — The saved sections (Saved presets, Saved single FX, Saved chains, Saved transitions) can hold folders, nested as deep as you like; stock sections can't. The folder-plus button above the tree makes a new folder in the selected saved section or folder. Right-click a saved section or folder for **New Folder...**, **Rename Folder...**, **Delete Folder...** and **Reveal in File Manager**. To move items, drag rows (or a multi-selection) onto a folder, or use **Move to** in the row menu; drag a folder onto another folder (or its section) to move it. Moving an item somewhere that already has one by that name asks whether to **Keep both** (the moved one gets `_2`) or **Skip** it. Moving and renaming keep every playlist, queue, Favorite and Recent entry pointing at the item, and a deck or chain loaded from it still saves back to it.
- **List** (middle) — The rows of the selected tree entry, with a search box on top (`Ctrl+F` or `/` focuses it, or just start typing a letter while the list has the keyboard) and a button for the kind's "new" action: **New preset** for Sources, a save icon for FX and Transitions (save what is playing). On Sources, the **⋮** beside it has Restore Factory Presets and, in a build with the Fractal Flame (not in release builds for now), Import Flame.
- **Queues tab** — All five queues side by side: A/B, A/B FX, BG, BG FX and Transition, in that order (which the crossfader advances through automatically). Items get in from the other tabs (`Q`, `Shift+Q`, the row menu or drag-and-drop); this tab is where you watch, reorder and play them. An empty queue says how to fill it, and every column has the same button strip. While you drag something a queue can't take (a source over an FX queue, a stock source, another queue's row), that column dims and won't accept it; a drop that mixes kinds keeps only the right ones and says how many it skipped. When items arrive in a queue, by drag or by `Q` / `Shift+Q`, its border flashes briefly. Dragging near the top or bottom edge of a long queue scrolls it.
- **Queues under the browser** — In the Library view (the Library maximized), the Sources, FX and Transitions tabs show the five queues under the browser, so you can audition a source, effect or chain and drag it straight to the place in a queue it should go, instead of adding it at the bottom and reordering on the Queues tab. Drag the line between the two halves to give either more height (double-click it for half and half); the rows-icon button left of Restore hides or shows the queues. The controller's pane step moves its cursor from the browser on into the queues, skipping any that are empty; the arrow keys stay in the browser. The Perform view's Library is too short to split, so it stays as it is.

**Loaded markers.** Rows in the Sources, FX and Transitions lists carry one coloured chip per deck holding the item, to the left of the name: `A` / `B` / `BG` / `PV` for a source, preset or external stream, and `M` for Master FX or the current transition. When they don't fit, one `×n` chip shows the count instead. The row's tooltip lists every holder (stock effects list deck and slot, such as `A2`). Saved single effects and saved transitions are not marked.

**Row names.** Long names end in "..." (hover for the full name), and saved file names are shown readably (`hyperspace_crash_zoom` reads "Hyperspace crash zoom"; the file keeps its name). A muted gauge marks a heavy shader that may run slowly on integrated graphics.

**Keyboard.** **Enter** runs the highlighted row's default action on every tab (what a double-click does, or apply while a slot is bound). **Delete** (set in **Preferences → Shortcuts**; Backspace works too) deletes the selected saved items after a confirmation, which names the playlists and queues they're in. Deleted items and folders go to the system trash where there is one (macOS, Windows, and Linux desktops with `gio`), so you can get them back from there; otherwise deleting can't be undone. The Rename, Delete, New Playlist and Export dialogs put the cursor in their text field; Enter confirms and Esc cancels.

The mode buttons pick what the three parts show:

- **`[ Sources ]`**: stock sources and saved full deck presets (`.lsd`, in `library/presets/`); setlists (`.lsdplay`) live in `library/playlists/`.
- **`[ FX ]`**: stock ISF filters, saved single-slot FX presets (`.lsdfx`, in `library/fx/`) and saved 3-slot FX chains (`.lsdfxchain`, in `library/fx_chains/`); curated FX playlists (`.lsdfxplay`) live in `library/fx_playlists/`.
- **`[ Transitions ]`**: stock ISF transition shaders and saved transition presets (`.lsdtrans`, in `library/transitions/`); setlists (`.lsdtransplay`) live in `library/transition_playlists/`.

The same browser applies to a slot when you click one on a row (see above); then a click applies to that deck's source, slot, chain or the mixer transition.

### The Unified Sources Browser

The `[ Sources ]` list shows two kinds of row side by side, each marked with its own icon:

- **Stock Sources** — The bundled generators (see [Visual Sources](visual_sources.md) for the list), plus external video streams and any custom sources dropped into your configured shader directories. They load straight to a deck's source stage with their shader's default parameters; they can't be added to a playlist or queue.
- **Saved Presets (`.lsd`)** — A full deck preset: the source plus every parameter value, modulation connection, and note. Its row shows the source it plays before its tags; a preset whose source isn't installed (or failed to compile) shows ⚠ and won't load. A new library comes with over a hundred factory presets that move with the music (the tags say how: `kick`, `bass`, `beat`, `bar`, `ambient`, `groove`, `hard`...), plus, in a build with the Fractal Flame (not in release builds for now), the curated Garden flames; **Restore Factory Presets** brings back any you deleted, or adds new ones to an older library (factory FX chains, transition presets, playlists and Styles too; it never overwrites a file you have), and a message says what it put back.
- **External Video** — Live Spout, Syphon or PipeWire streams running right now, one row each in the **External video** folder (empty when none is active). Load one like a stock source (double-click, the menu, or drag it onto a deck); it appears and disappears as the stream starts and stops. Streams are not files, so they have no favorites, playlists or queues and cannot be saved as presets.

Pick a section in the folder tree to show only stock sources, saved presets or live streams. Use the **New preset** button above the list to eject a deck to blank so you can build a new preset on it (see [Saving a preset](#saving-a-preset) above).

- **Search** — Type to filter by name, tag, or (for stock sources) category. `Ctrl+F` or `/` jumps focus to the search box of the open tab (Sources, FX or Transitions) from anywhere in the app.
- **Multi-Selection (Shift-Click & Ctrl/Cmd-Click)** — works the same in the Sources, FX and Transitions lists:
  - **Click** — Selects a single row, clearing existing selections.
  - **Ctrl+Click** (or **Cmd+Click** on macOS) — Toggles selection of an individual item without affecting others.
  - **Shift+Click** — Selects every visible row from the last clicked row to this one. **Ctrl+Shift+Click** adds that range to the existing selection.
  - **Ctrl+A** (**Cmd+A**) — Selects every row the list is showing (after search and the folder pick), while the list has the keyboard.
  - **Batch Queueing** — When multiple rows are selected, pressing `Q` (or the row menu's *Add N … to A/B Queue*) enqueues them all in list order into the A/B Queue. Pressing `Shift+Q` (or *Add to BG Queue*) enqueues them into the BG Queue. The hotkeys and row menu act on the tab you picked the items on: in the FX tab they feed the FX queues, and in the Transitions tab `Q` feeds the transition queue (there is no background queue for transitions).
  - **Batch Context Menu** — Right-clicking a row inside the selection shows the count and the actions that make sense for several items: **Add N to A/B Queue**, **Add N to BG Queue**, **Add N to Playlist** and **Delete N...**. Right-clicking a row outside the selection selects just that row. Stock rows that can't be queued (stock sources, stock FX filters) or deleted (any stock row) are skipped and not counted.
  - **Multi-Item Drag & Drop** — Dragging any row from a multi-selection carries all selected saved items into a playlist or queue at once. Stock sources, live video and stock filters have no file to carry, so they stay behind, and the drag label says how many (`Moving 2 presets (1 stock source stays put)`). A deck, FX slot or the crossfader takes one item, so drag a single row there.
  - **Batch Deletion** — Pressing `Delete` or choosing **Delete N...** opens a confirmation listing exactly what will be deleted. Inside a playlist, `Delete` removes the selected rows from the playlist instead.
  - **While the list is bound to a target** (opened from a deck, slot or transition to pick for it), a click applies the row, so selection stays single there.
- **Double-click** — Loads the item into whichever deck is currently inactive on the crossfader. For a stock source this replaces only the deck's source, leaving its FX chain untouched; for a saved preset it loads the full deck state.
- **Alt+click** — Previews the source or preset on Deck PV.
- **Right-click or ⋮ (saved presets)** — Load to a specific deck, add to a queue, **Add to Playlist**, **Rename...** (also edits tags), **Clone...**, **Delete...**, or **Reveal in File Manager**.
- **Add to Playlist** — The same on the Sources, FX and Transitions tabs, for one row or a selection. The submenu lists every playlist of that tab, with each playlist folder as its own submenu; pick one and the rows go at the end of it. **New Playlist...** at the top level, or **New Playlist Here...** inside a folder, asks for a name, creates the playlist there and adds the rows. When a playlist is selected in the tree, **Add to '<playlist>'** above the submenu adds to it in one click. A toast says what was added.
- **Renaming and deleting keep everything in step** — Renaming a saved preset, FX or transition updates every playlist, queue, Favorites and Recent entry that points at it, and a deck or FX chain loaded from it keeps saving back to the renamed file. Deleting one removes it from all of those too.
- **Right-click or ⋮ (stock sources)** — **Load to Deck A/B/BG** or **Preview on Deck PV** only. Stock sources have no persisted parameter state, and their bundled defaults and Metaknob auto-mappings haven't all been individually audited yet, so they're intentionally left out of playlists and the live/background queues — an unattended queue firing an unverified default has no performer there to catch it. Loading straight to a deck is fine, since you're present to dial it in.
- **Drag-and-drop** — Drag any row (or multi-selection) onto a deck's monitor in the Mixer panel or onto its row in the Performance Matrix to load it (source-only for stock rows, full preset for saved rows). Saved presets can also be dragged into the playlist in the tree or a queue; stock sources can't, for the same reason the context menu omits those options.
- **`[!]` before the name** — Appears when a saved preset has modulators that are inactive or hidden right now (for example MIDI or audio is turned off). The preset still loads fine; hover the row to see what's missing.

### The Unified FX Browser

The `[ FX ]` list shows three kinds of row side by side, each marked with its own icon:

- **Stock ISF Filters** — Built-in filters with no saved parameters. A deck or Master has several FX chain slots, so a bare stock filter is ambiguous without knowing which slot it targets — double-click and drag-and-drop resolve this by loading into the first vacant slot, and the right-click menu lets you pick a specific slot explicitly (**Load to Deck/Master > Slot 1–3**). That same ambiguity is why stock filters can't be added to a playlist or live queue: there's no interactive slot-picker available when a queued item gets applied automatically later.
- **Favorites** — Right-click a stock filter, saved single or saved chain and choose **Add to Favorites** (or **Remove from Favorites**) to star it. Starred rows show a ★ in the list, and the **Favorites** folder in the tree lists only them. Starred stock filters are also the slot shortlist that a slot's ◀ / ▶ steps through; saved FX are not, since stepping changes the effect, not a saved setup.
- **Saved Single FX Presets (`.lsdfx`)** — One FX slot's full parameter state, captured from a deck.
- **Saved FX Chains (`.lsdfxchain`)** — A complete 3-slot FX pipeline, captured from a deck's or Master's FX chain. Loading a chain replaces all 3 slots on the target chain.

Pick a section in the folder tree to show only stock filters, singles or chains. Use the save button above the list to save the current FX state of any deck or Master FX slot (or all 3 slots as a chain) into a new preset.

- **Multi-select**: Ctrl/Cmd+click, Shift+click and Ctrl+A select several rows, as in the Sources list; the row menu, `Q`/`Shift+Q`, drag and `Delete` then act on all the saved singles and chains among them (stock filters load one at a time).
- **Drag-and-Drop**: Drag a saved single or chain onto Slot 1–3 in a deck's Edit `FX` subtab, onto an FX playlist in the tree, or onto a A/B FX Queue.
- **Double-click**: Loads into the dominant deck's first vacant slot (singles) or overwrites all 3 slots (chains). If all 3 slots are full, a single effect asks which slot to overwrite. FX always goes to the deck the crossfader is on (it is audible now); presets and generators go to the other deck (the next look). At exactly the middle of the crossfader, FX goes to Deck A and presets to Deck B.
- **Right-click or ⋮ menu**: `Load to > Deck [A|B|BG|PV] / Master FX > Slot [1|2|3]` (stock filters and singles) or `Load to Deck [A|B|BG|PV] / Master FX` (chains), plus **Add to A/B FX Queue**, **Add to BG FX Queue**, **Add to Playlist** (saved effects), **Rename...**, **Clone**, **Delete...** and **Reveal in File Manager**. Deleting a saved effect also removes it from the queues and playlists.

#### Factory FX Chains

Liquid LSD ships 37 FX chains in `library/fx_chains/`. Most of them move with the music: a slot parameter is driven by the kick, the bass, the hi-hats, the beat or the bar, and a few open up only on a big bass hit (*bass-gated*). The tags say what each chain reacts to, so searching `kick` or `bar` in the FX list finds them. Unused slots are left empty for you to fill.

| Chain | Slots | Tags |
|---|---|---|
| **bitcrush** | `pixelate` → `rgb_split` | pixel, glitch, kick, bass-gated |
| **blackhole** | `vortex_swirl` → `luma_displace` → `polar_tunnel` | swirl, tunnel, bass, high, kick, beat |
| **bloom** | `bloom` → `anamorphic_streak` | bloom, streak, kick |
| **build-drop** | `bloom` → `rgb_split` | build, bar, bass-gated |
| **chrome** | `wave_displace` → `mirror_sphere` → `color_levels` | mirror, wave, beat, bass, high, kick |
| **crt** | `retro_crt` | crt, beat, kick, amp |
| **cyberpunk** | `pixelate` → `retro_crt` → `rgb_split` | pixel, crt, kick, beat, bass, high |
| **drop-strobe** | `invert` → `color_levels` | strobe, bass-gated, kick |
| **drop-weapon** | `radial_blur` → `rgb_split` → `pinch_bulge` | blur, glitch, bass-gated, kick, beat |
| **elevation** | `3d_elevation` → `color_levels` | 3d, bar, bass, kick, mid |
| **flir** | `thermal_scanner` → `retro_crt` | thermal, crt, bass, high, bar |
| **gasket** | `gasket` | gasket, symmetry, kick, bar |
| **glitch** | `rgb_split` → `vhs_glitch` | glitch, high, bass-gated |
| **halftone-beat** | `halftone` | halftone, beat, bar, mid |
| **hyperspace** | `kaleidoscope` → `feedback` → `gradient_map` | kaleidoscope, feedback, kick, bar |
| **ink** | `fluid_smear` → `gradient_map` | liquid, palette, bass, mid, bar |
| **kaleido** | `kaleidoscope` → `feedback` | kaleidoscope, feedback |
| **laser** | `anamorphic_streak` → `bloom` → `color_levels` | streak, bloom, kick, bass, bass-gated |
| **lumakey** | `luma_key` → `color_levels` | key, kick |
| **mercury** | `luma_displace` → `fluid_smear` | liquid, bass, mid, high |
| **mirror** | `mirror_sphere` | mirror, kick, bass, beat |
| **motion** | `directional_blur` | blur, kick, bar |
| **neon** | `neon_edge` → `directional_blur` → `feedback` | edges, feedback, kick, bass, high, bar |
| **popart** | `neon_edge` → `halftone` → `gradient_map` | halftone, edges, kick, bass, beat, bar |
| **prism** | `faceted_glass` → `kaleidoscope` → `rgb_split` | glass, kaleidoscope, bass, high, kick, bar |
| **punch** | `radial_blur` → `pinch_bulge` → `feedback` | blur, pinch, kick, beat |
| **ripple-drop** | `wave_displace` → `rgb_split` | wave, bass-gated, bar, high |
| **thermal-drop** | `thermal_scanner` | thermal, bass-gated |
| **trails-chroma** | `feedback` | feedback, chroma, high, beat |
| **trails-drift** | `feedback` | feedback, bar, mid |
| **trails** | `feedback` | feedback, kick, bar |
| **tunnel** | `polar_tunnel` | tunnel, beat, bass |
| **vhs** | `vhs_glitch` → `retro_crt` → `color_levels` | vhs, crt, kick, mid, high |
| **vortex** | `vortex_swirl` → `feedback` | swirl, kick, beat |
| **warmth** | `color_levels` → `retro_crt` → `bloom` | grade, crt, bass, mid, kick |
| **wallpaper** | `wallpaper` | wallpaper, symmetry, kick, bar |
| **wormhole** | `polar_tunnel` → `pinch_bulge` → `bloom` | tunnel, bloom, bass, bar, kick, beat |

On a fresh install, Master FX starts with *warmth*, Deck A with *mercury*, Deck B with *chrome*, Deck BG with *hyperspace*, and Deck PV with *prism*. The decks start playing too: *groove-mandala* on A (on air), *tunnel-synthwave* on B, *ambient-tides* on BG and *julia-groove* on PV. Eject a deck to start from a blank one.

**Updates.** When a new version of the app changes its factory presets, FX chains, transitions, playlists or Styles, your library follows at the next launch, and a message says how many changed:

- One you haven't edited becomes the new version. A name or tags you gave it stay.
- One you edited is kept as it is. One you deleted stays deleted; **Restore Factory Presets** (Sources tab **⋮**) brings it back, and never overwrites a file you have.
- New ones are added.
- One the app no longer ships moves to `library/.retired/`, unless you edited, renamed or tagged it, or a playlist, Set, favorite or your last session uses it. To keep it, move it back; it won't be moved again.


### FX Playlists (`.lsdfxplay`)

FX playlists are entries under **Playlists** in the FX tree. Select one to edit it like a preset playlist: drag singles/chains in from the list to insert them, drag rows to reorder, and double-click an entry to apply it. Entries whose file is gone are listed below the playlist's rows instead, with **Find**, **Locate...** and **Remove** (see [Playlists](#playlists-setlists)).

### A/B FX Queues (A/B and BG)

On the **Queues** tab the two FX columns are independent **live FX queues** — sequences of FX singles/chains you can improvise with mid-set. Like the other queues, they come back when you restart the app:

- **`<` / `>`** — Step to the previous/next queued FX item and apply it. Each item is a whole look: a chain replaces the deck's chain, and a single effect replaces it too (it goes into Slot 1 and the other slots are emptied). That differs from a Library double-click, which adds a single effect to the chain.
- **🔁 Repeat** — Cycle back to the start when the bottom of the queue is reached.
- **🔀 Shuffle** — Play items in random order.
- **⋮ menu** (right of the column caption) — **Export as playlist...** saves the current live queue as a new `.lsdfxplay` playlist; **Clear queue** empties it.
- **Drag-and-drop** — Reorder items within a queue, or drag a preset/chain from the list to append or insert it.
- **`▶/⏸` Auto** — Steps the queue by itself, every 30 seconds. To set your own pace, add modulation to **A/B FX Queue Next** or **BG FX Queue Next** (**MST › CTRL** in Edit), such as a square LFO every 8 bars; the timer then rests. Like `<` / `>`, Auto replaces the deck's whole chain, including changes you haven't saved. A queue with only one item, already playing, is left alone.
- **Double-click** an item to jump straight to it. Pressing the MIDI controller's accept on a queue item does the same: it moves the queue position, fades to the loaded deck and advances the transition queue.

The **A/B queue** applies to whichever of Deck A/B is currently dominant on the crossfader; the **BG queue** always applies to Deck BG.

---

## Sets and Styles

Two kinds of file hold a show you have prepared. They are separate, so any Set can run under any Style:

- A **Set** is *what plays*: the contents of all five queues, with each queue's Repeat and Shuffle.
- A **Style** is *how it moves*: the modulation on the Randomize triggers (A, B, BG, PV, All) and on all five queues' previous/next triggers, Auto on or off for each queue, and the crossfade time.

Neither one saves what is on the decks, the levels, the FX chains or the tempo. MIDI and OSC mappings aren't saved in them either, so a controller keeps working whatever you load.

The **Set** and **Style** menus are on the Library's tab line, to the right of the tabs. Each button shows the loaded name, with a `*` when the queues or triggers have changed since it was saved. In a menu:

- **Pick a name** to load it. Ctrl+Z puts back what was there.
- **Save** writes the current state to the loaded file; **Save As...** makes a new one. **Rename...** and **Delete...** act on the loaded one. Deleting a file doesn't change the queues or triggers.
- **Previous / Next** steps through the list in alphabetical order and wraps round. Open its submenu for **Go**, **MIDI Learn** and **OSC Learn**, to change Set or Style from a controller. You can also give the steps a key in **Preferences → Shortcuts** (none is set at first).

**Loading a Set doesn't change the picture.** The five queues are replaced and none has started, so the next advance plays the first item. If Auto-VJ is on and you had already loaded a preset onto the waiting deck, that preset still plays first. Files that are gone are left out, and a message says how many.

**Loading a Style takes effect at once, without a jump.** A running morph holds the current picture until its wave next reaches an end, then glides on from there. With a slow Style that can take several bars.

| Factory Style | What it does |
|---|---|
| **Hard Cuts** | Next preset every bar with a near-instant crossfade, new effects every 3 bars; Deck BG cuts to a new random look every bar, and its preset and effects change every 4 bars |
| **4-Bar Morphs** | Decks A, B and BG glide to a new random look every 4 bars; new effects every 8 bars and next preset every 16 bars (BG: 16 and 32) |
| **Slow Drift** | Morphs of 16 bars or more and 20-second crossfades; new effects every 32 bars, next preset every 64 bars |
| **Hands On** | Nothing automatic: Auto off and no modulation on the triggers |

They are ordinary files, so change and save them as you like. **Restore Factory Presets** brings back any you delete. Effects change only if there is something in the FX queues.

Sets are stored in `library/sets/` (`.lsdset`) and Styles in `library/styles/` (`.lsdstyle`). A Set links to presets, as a playlist does, and follows them when you rename or move them in the app.

---

## Playlists (Setlists)

Playlists are where you build your setlist; they appear under **Playlists** in the Sources folder tree. Playlists are `.lsdplay` files — simple ordered lists of presets.

- **Switch between playlists** — Click another playlist in the tree.
- **Reorder** — Drag and drop presets within the list. Changes save automatically.
- **Playlist actions (right-click the playlist in the tree)**, for the A/B Queue and again for the BG Queue:
  - **Play now** — Replaces the queue with this playlist and starts playback.
  - **Insert after current** — Slides the playlist into the queue right after the currently playing preset.
  - **Add to the bottom** — Appends it to the end of the queue.

  The same menu has **Rename...**, **Clone**, **Delete...** and **Reveal in File Manager**.

**Missing items.** If a playlist refers to a file that was moved or renamed outside the app, or deleted, that item is listed under the playlist's rows with a ⚠. **Find** lists files of the same name elsewhere in the library; pick one to use it. **Locate...** lets you pick the file yourself, and **Remove** takes the item out of the playlist. **Find all** fixes every missing item that has exactly one same-named file. A found file is fixed everywhere the old path was used, in every playlist and queue, not only this one. (Moves and renames made inside the app never leave items missing.)

**Playlist folders.** Right-click **Playlists** in the tree for **New Folder...**; right-click a playlist folder to rename or delete it. Drag a playlist onto a folder (or onto **Playlists** for the top level) to move it, and drag folders onto each other to nest them. Playlist folders work the same on the Sources, FX and Transitions tabs.

---

## The A/B Queue (Auto-VJ)

The A/B Queue drives the main crossfader automatically, sequencing through presets with transitions between Deck A and Deck B.

- **Transport controls** — `<` (previous), `▶/⏸` (play/pause), `>` (next).
- **Loop / Shuffle** — `🔁` for continuous looping, `🔀` for random order.
- **Add to queue** — Select a preset in the browser and press `Q`, or right-click and choose **Add to A/B Queue**.
- **Export / Clear** — The **⋮** menu at the right of the queue's caption has **Export as playlist...** (saves an improvised live queue as a permanent playlist file) and **Clear queue**. Ctrl+Z undoes a Clear, a drop onto the queue, adding to it (Q, Shift+Q, the toolbar and the right-click Add to … Queue items, the Twister), and a playlist's Play Now / Insert / Append, like any other queue edit. Every queue column has the same header: a caption naming the queue with the menu, then one row of icon buttons (hover for a tooltip).

When the queue is playing, the crossfader moves automatically between decks as presets transition. Grabbing the crossfader manually immediately pauses Auto-VJ so you have direct control.

---

## BG Queue (Deck BG)

With Auto on, the BG Queue moves on every 30 seconds, or at the pace of the modulation on **BG Queue Next** (**MST › CTRL** in Edit) if there is any.

The BG Queue works the same way as the main queue but drives Deck BG independently. Add presets with `Shift+Q`. Background transitions use dip-to-black fades — double-click or right-click a queued item to choose between an instant cut or a fade.

---

## Curated Transitions Suite & Transition Presets

Liquid LSD features a curated suite of 8 club-grade ISF transition shaders designed for high-impact live mixing between Deck A and Deck B:

1. **Linear Crossfade (`linear_crossfade.fs`)** — Pristine, transparent dissolve with Perceptual Cosine S-curve, Linear, or Equal Power curve modes.
2. **Luminous Flash (`luminous_flash.fs`)** — Midpoint exposure flare and Gaussian bloom overdrive with tunable color temperature (-1.0 icy strobe to +1.0 warm amber) and spread, designed for high-energy beat drops.
3. **Film Burn (`film_burn.fs`)** — 35mm celluloid burn with multi-octave procedural fractal noise erosion and glowing chromatic combustion contours (Fiery Ember, Electric Violet, Acid Green).
4. **Noise Dissolve (`noise_dissolve.fs`)** — Multi-octave domain-warped fractal noise erosion with soft feathered contours and chromatic fringing.
5. **Liquid Displacement (`liquid_displacement.fs`)** — Interactive cross-deck vector morphing where Deck A and Deck B dynamically displace each other's UV coordinates based on luminance gradient fields.
6. **Kinetic Zoom (`kinetic_zoom.fs`)** — High-speed camera crash zoom with multi-tap radial velocity streak blur, edge chromatic dispersion, and exponential acceleration curves.
7. **Vortex Swirl (`vortex_swirl.fs`)** — Gravitational singularity twisting Deck A into a spiraling vortex at the frame center, peaking at midpoint, and unwinding into Deck B with chromatic flare.
8. **Cyber Datamosh (`cyber_datamosh.fs`)** — Digital video compression breakdown emulating I-frame/P-frame corruption, macroblock displacement, horizontal sync tear, and chromatic shear.

### The Unified Transition Browser

The `[ Transitions ]` list shows two kinds of row side by side, each marked with its own icon:

- **Stock ISF Transition Shaders** — The curated suite above, plus any custom `.fs` transitions found in your configured shader directories. Unlike FX, there's only ever one active transition — no chain of slots to disambiguate — so a bare stock transition id is a complete, unambiguous instruction. Combined with sane bundled defaults, that makes them safe to apply, queue, or add to a playlist just like saved presets.
- **Saved Transition Presets (`.lsdtrans`)** — A dialed-in transition configuration (parameters, dry/wet, modulators) captured from the mixer.

Pick a section in the folder tree to show only stock shaders or only saved presets. Use the save button above the list to save the mixer's current transition as a new preset.

- **Multi-select**: Ctrl/Cmd+click, Shift+click and Ctrl+A select several rows, as in the Sources list; the row menu, `Q`, drag and `Delete` then act on all of them (stock shaders queue and go into playlists too; only saved presets can be deleted).
- **Double-click**: Applies the transition to the mixer immediately.
- **Keyboard**: **Enter** applies the selected transition (as on every tab); the *Add to Queue* shortcut (**Q** by default, rebindable in Preferences → Shortcuts) adds it to the transition queue.
- **Failures**: a transition or FX file that can't be loaded or applied now shows a toast instead of failing silently.
- **Right-click or ⋮ menu**: **Apply to Mixer**, **Add to Transition Queue**, **Add to Playlist**, plus **Rename...**, **Clone**, **Delete...** and **Reveal in File Manager** for saved presets (stock shaders have no file). Deleting a saved transition also removes it from the queue and playlists.

### The Macros Tab (Macro Banks and Perform Pages)

The **`[ Macros ]`** tab has two lists, switched with the **Banks** / **Pages** radio buttons. It has no playlists or queues, so it uses the whole Library width.

- **Banks** lists the saved macro banks (`.knobpreset.json` files in `library/knobpresets`). **Save bank from...** saves the knobs of Deck A, B, BG, PV or Master under a name you choose. Right-click a bank to **Apply to** one of those rows (deck banks retarget to the deck they land on; targets that row can't take are dropped, and a toast says if parameters were missing) or **Delete** it. FX banks and the Transitions row follow what is loaded (the FX chain, the transition), so they can't be saved or applied here. This is the same as the bank kebab menu in the Edit row, without the file browser.
- **Pages** lists the Perform pages with where each comes from (built-in, user, or user override). Click a page to show it in Perform. Right-click for **Hide from / Show in tab strip**, **Copy to user file** (built-ins) or **Delete user file**. Editing a page's rows stays in **Preferences → MIDI Controls**.

### Transition Presets (`.lsdtrans`) & Playlists (`.lsdtransplay`)

- **Transition Presets (`.lsdtrans`)**: Stored in `library/transitions/`. Save dialed-in transition configurations (including parameter values, dry/wet, and modulators) from the Transitions row's **Save** or its **⋮ > Save As**, from the save button above the Trans list, or by right-clicking in the Mixer panel.
- **Transition Playlists (`.lsdtransplay`)**: Stored in `library/transition_playlists/`. Group transitions into ordered setlists for the Transition Queue. A factory playlist, `festival_elite.lsdtransplay`, is bundled out of the box.
- **AutoVJ Integration**: The Transition Queue automatically advances to the next staged transition preset or stock transition shader each time the crossfader cycles between decks.

---

## Drag & Drop

| From                       | To                             | Result                   |
| -------------------------- | ------------------------------ | ------------------------ |
| Sources list (saved preset) | Playlist (between items)       | Inserts at that position |
| Sources list (saved preset) | Empty space at playlist bottom | Appends to the end       |
| Playlist item              | Up / down in the same playlist | Reorders                 |
| Sources list (saved preset) or Playlist | A/B or BG Queue (between items, or below the last) | Inserts at that position, or appends |
| Sources list row (stock, saved or external video) | Deck monitor (Mixer) or deck row (Performance Matrix) | Loads source (stock, external) or full preset (saved) to that deck |
| FX Preset (`.lsdfx`)       | FX Slot 1–3 in Edit's FX tab   | Loads into target slot   |
| Stock FX filter            | FX Slot in Edit or on a Perform row | Loads into that slot |
| FX Preset (`.lsdfx`)       | Deck badge in the Performance Matrix | Loads into the first vacant slot (a toast says so if all 3 are full; drop on a slot instead) |
| FX Chain (`.lsdfxchain`)   | FX Slot / Chain in Edit, or the deck badge | Overwrites 3-slot chain  |
| FX list row                 | FX playlist in the tree        | Inserts/appends to playlist |
| FX list row                 | A/B FX Queue (A/B or BG)      | Inserts at that position, or appends |
| A/B FX Queue item          | Up / down in the same queue    | Reorders                 |
| Transition list row         | Transition playlist in the tree | Inserts/appends to playlist |
| Transition list row         | Transition Queue          | Inserts at that position, or appends |

A deck's monitor takes presets and sources only, not FX. Each queue takes only its own kind: while you drag, a queue that can't take the item dims. With the Library maximized, the queues sit under the browser, so every row in this table can go from the list to a queue position in one drag.

---

## MIDI Mapping

> MIDI is disabled by default. Enable it in **Preferences → MIDI Controls** ("Enable MIDI Subsystem") or via the **⋮** kebab menu next to Edit's column headers ("MIDI Column").

Liquid LSD keeps hardware controller maps separate from visual presets, so you can swap physical controllers without touching your preset files.

**There are two levels of MIDI mapping:**

1. **Hardware Profile** (stored in `library/midi/default.json`) — Maps physical knobs and faders to global controls like the master crossfader, deck gain, and level faders. These mappings follow you regardless of which preset is loaded.

2. **Grid Cell Modulators** (stored inside each `.lsd` file) — Maps MIDI CC numbers to specific parameters as dynamic modulation sources in the CV grid. These travel with the preset.

### MIDI Learn

1. Right-click any on-screen knob, slider or button and choose **MIDI Learn**.
2. Move a knob, fader, or button on your controller.
3. Liquid LSD captures the CC and confirms the mapping automatically. See [Other MIDI controllers](hardware.md#other-midi-controllers) for the full steps.
4. To remove a mapping, right-click the mapped control and choose **Clear MIDI Mapping**.

# Performance Controls

This page covers two things that are especially useful during a live show: the trackpad performance surface, and parameter notes for keeping reminders attached to the parameters of a preset.

---

## Trackpad Performance Surface

If you're performing on a laptop, you can turn your trackpad into a hardware-style performance controller — a bit like the classic Stanton SCS.3m DJ mixer. Press **`CapsLock`** to turn it on. The trackpad console works on Linux only for now (see [Setup](#setup-on-linux) below).

While it is on:
- The trackpad stops moving the mouse cursor
- It becomes an absolute-position performance surface with three faders and a crossfader

Press CapsLock again to return to normal mouse control.

### Surface layout

```
┌────────────────────────────────────────────────────┐
│  [Deck A Level]  [Deck BG Level]  [Deck B Level]   │  ← Top 55% of trackpad
│                                                    │
├────────────────────────────────────────────────────┤
│                   (dead zone)                      │  ← Middle buffer zone
├────────────────────────────────────────────────────┤
│              Crossfader  (A ←——→ B)                │  ← Bottom 28%
└────────────────────────────────────────────────────┘
```

**Bottom zone (crossfader):** Drag left for Deck A, right for Deck B. The full width maps to the crossfader range. Touch the centre and it snaps to 50/50.

**Top zone (level faders):** Three vertical strips — left third controls Deck A level, middle controls Deck BG, right controls Deck B. Touch anywhere in a strip to jump the level to that position instantly.

**Dead zone (middle):** A buffer between the two zones that prevents accidental switches when you're moving fast.

### Multi-finger stutters

The real power comes from using two fingers at once. Each zone tracks fingers independently, using a last-in-first-out stack:

**Crossfader cut stutters:**
1. Hold one finger down on the Deck A side.
2. Tap repeatedly with a second finger on the Deck B side.
3. Each tap snaps the crossfader to B; lifting the tap snaps it back to A.

This gives you machine-gun visual cuts synchronized to your tapping rhythm.

**Video strobes:**
1. Hold a finger at the bottom of a deck's level strip (level = 0%, blackout).
2. Tap with a second finger at the top of the same strip (level = 100%, full brightness).
3. Releasing the tap drops the deck back to blackout.

This creates rhythmic video flashes and stroboscopic accents.

When all fingers lift from a strip, the level stays frozen where you left it.

### Setup on Linux

On Linux, the trackpad surface reads raw multi-touch input directly. This requires read/write permission on the input device.

If the permission isn't set up, you'll see a **Touchpad Status: Read/Write Permission Required** message in **Preferences → General**, next to the **Enable CapsLock Trackpad Console** checkbox, with an **Install Permissions (Polkit)** button. Clicking it installs the necessary udev rule using `pkexec` — no reboot required. If you ran the desktop installer script (`./install-desktop.sh`) when you first unzipped the app, this was done automatically.

On Windows and macOS the trackpad console is not supported yet: Preferences shows it as not supported on that platform.

**Focus safety:** If Liquid LSD loses window focus (e.g. via Alt+Tab), the trackpad grab releases immediately, so you're never locked out of your mouse.

---

## Notes & Tooltips

### Hover tooltips

Hovering over almost any parameter in the app shows a tooltip with:
1. The parameter name, valid range, and factory default value.
2. A plain-English description of what the parameter does.
3. Any personal note you've attached to the parameter (in amber text).

Macro knob tooltips show the value in the target parameter's real units, with the knob position as a percentage: `ZOOM: 5.00 (100%)`. The same real value is shown on the knob face (always while a row is in Edit, otherwise on hover).

Tooltips appear after a short delay (~250ms) so they don't flash annoyingly as you move the mouse.

### Parameter notes

You can attach a note to any parameter of a preset, for example "keep this under 0.3 or it strobes". The note is stored inside the preset's `.lsd` file, so it travels with the preset when you share it, and it shows in the parameter's hover tooltip.

To add or edit one, hover over a parameter row in Edit's parameter grid and click **⋮** (or right-click the parameter name), then choose **Add Parameter Note...** (**Edit Parameter Note...** when the parameter already has one). The note editor is a multi-line text box of up to 2048 characters; click **Save** or **Cancel**. The note is written to the file the next time you save the preset.

---

## FX Chain & Slot Management

Every deck and the master bus each own one FX chain of 3 serial ISF filter slots: a deck's chain is
its **`FX`** sub-tab, and **Master FX** (the Mixer's **`FX`** sub-tab in Edit) is applied to the
final output after the crossfader. All five chains work the same way. Each chain has a **Chain Super
Knob** and each slot its own **Metaknob** — see [Macro Controls & the Perform View](macros_and_rack.md)
for how they work and where to edit them.

- **Deck row layout**: the deck badge (`A`, `B`, `BG`, `PV`) carries a caption, slate `SRC` or cyan `FX`, naming the half the row shows. Line 1 is the long name box (click to Browse) and the Edit gear; line 2 holds `⋮`, Save, queue `◀ ▶` and the slot pills on an FX row, or `⋮`, Save, `◀ ▶` and a right-aligned Eject on a source row (same button sizes on both).
- **Chain menu (`⋮`)**: the same menu on the FX row and on the chain's Edit tab.
  - **Focus Slot… / Exit Focus Mode**.
  - **Save As…**: Saves the chain's 3 slots, Dry/Wet, Super Knob and links into an `.lsdfxchain` file, in the
    folder the chain came from (`library/fx_chains/` for a new chain).
  - **Revert to Saved**: Puts the chain back the way its file has it.
  - **Clear All Slots**: Empties all 3 slots and starts a new **Untitled** chain.
  - **Copy Chain / Paste Chain**: Copies or pastes one chain between any decks and Master FX.
  - Revert, Clear and Paste can be undone with **Ctrl+Z**.
- **Per-Slot Kebab (`⋮`)**:
  - **Save Slot Preset As...**: Saves the slot's filter ID, dry/wet, Metaknob position/target,
    and parameters into an `.lsdfx` file in `library/fx/`.
  - **Copy Slot / Paste Slot**: Copies or pastes individual slot configurations across slots or chains.
  - **Clear Slot**: Clears the slot filter and resets parameters.
- **Drag-and-Drop Targets**: Drag `.lsdfxchain` onto a chain header, or `.lsdfx` onto a slot, to
  instantly load/swap effects. A `.lsdfxchain` dropped onto a slot replaces the whole chain. Ctrl+Z undoes a drop.
- **Library Browser**: The `[ FX ]` Library view's right-click menus can load stock filters, saved
  singles, and saved chains into any deck or **Master FX**.
- **FX is separate from presets**: Loading or saving a deck preset (`.lsd`) never touches that
  deck's FX chain. FX chains are saved with your session and restored on the next launch.
- **Performance Matrix FX Controls**:
  - **Shared Chain Header (`Name •` on line 1, `[⋮] [Save] [◀] [▶] [1] [2] [3]` on line 2, `[FX ON]` on the right)**:
    - **`◀` / `▶` (Decks A, B, BG)**: On Decks A, B, and BG, steps through the respective live FX queue (A/B or BG) directly on that deck, advancing the queue while targeting the clicked deck. Rendered disabled when the FX queue is empty. Omitted on Deck PV and Master FX, allowing the chain name button to expand while keeping row width perfectly aligned.
    - **Chain Name Button**: Displays current chain name with `•` when it differs from its file: a slot, parameter, Dry/Wet, link or Metaknob target changed. Turning the Super Knob or a Metaknob (and what the Metaknobs drive) is performing, not editing, so it doesn't count. When the chain's own Dry/Wet (set on its Edit tab) is below 100% the name shows it, e.g. `Wet 40%`, and at 0% the name is dimmed: the effects are not visible. Clicking binds the Library dock below to this chain (the **Chain** list: no row is expanded, and the name gets a coloured outline; **✕** or `Esc` lets go), with live text search over saved `.lsdfxchain` files. Accepts `.lsdfxchain` drag-and-drop.
    - **`[Save]`**: Overwrites the loaded chain file with current state, or triggers Save As if untitled.
    - **`[⋮]` Menu**: the chain menu above (Focus, Save As, Revert to Saved, Clear All Slots, Copy/Paste Chain).
    - **`[FX ON]`**: Turns the whole chain on or off at once. Lit while the chain is on, dark while it is bypassed, like each slot's power button. Saved with your session, not in chain files.
  - **FX Slot Cells (`Effect Name`)**:
    - Drawn under each of knobs 2–4 on Deck rows in `[FX]` mode and the Master row in `[FX]` mode. The cell is just the effect name, so names get the full cell width.
    - **`◀` / `▶` (on hover), Ctrl + Mouse Wheel, or Right-Click → Previous/Next in Shortlist**: Steps to previous/next effect in the **FX Shortlist**. From a favorited ★ effect (or an empty slot) it walks your favorites; from any other effect it walks that effect's category alphabetically, and stepping off either end of the category lands in your favorites. The effect name's tooltip shows which list you are in and where, e.g. `★ 3/8` or `Blur 4/12`. The arrows only appear at the cell's edges while the mouse is over it. A plain mouse wheel scrolls as usual and never swaps a live effect.
  - **Slot Side Buttons (left of each slot knob)**: two stacked buttons.
    - **Link (top)**: links/unlinks that slot's Metaknob to the Super Knob. A linked slot's knob still moves its Metaknob; the Super Knob picks the slot up again when it reaches it.
  - **Link All (left of the Super Knob, knob 1)**: links or unlinks all three slots at once. Click links all unless they are all linked already, in which case it unlinks all; the icon shows a chain when every filled slot is linked, a dimmer chain when only some are, and a broken chain when none are. The Edit tab has the same toggle by the `SUPER KNOB & METAKNOBS` title. Where a new chain starts (linked or unlinked) is the **Default FX chain linking** preference; how linked slots follow is **Super Knob response** (Relative or Pickup, see [Macro Controls](macros_and_rack.md)). In Pickup mode a slot still waiting for the Super Knob shows an amber link button, and on the Twister its LED blinks amber.
    - **Bypass (bottom, power icon)**: turns just that effect on or off. Row-coloured when on, red when bypassed, dim when the slot is empty. In Focus Mode, only the focused slot's bypass is shown, next to knob 1.
    - **Effect Name**: Truncated caption showing loaded filter. Click points the Library below at that slot (Stock filters, ★ Favorites, and Saved `.lsdfx` presets); click it again to stop. This happens a moment after you release the click, so a double-click (Focus Mode) or a drag doesn't trigger it.
    - **Drag & Drop**: Drag an effect name onto another slot's name to swap/reorder (hold `Ctrl` while dropping to duplicate). Only the effects move: each slot keeps its own Super Knob link setting. Accepts stock ISF filters and `.lsdfx` single presets from Library; a `.lsdfxchain` replaces the whole chain.
    - **Right-Click Context Menu**: Focus Mode, Previous/Next in Shortlist, Replace..., Save as FX Preset..., Copy/Paste Slot, Reset Parameters, Clear Slot, Add/Remove from FX Shortlist (★), and Edit in Edit.
    - **Undo**: Ctrl+Z undoes a drag swap or copy, a drop, Paste Slot, Reset Parameters and Clear Slot. Stepping through the shortlist is not undone step by step.
  - **Swap Gain Dip**:
    - Replacing an effect or loading a chain applies a smooth audio/visual gain dip (fade out -> swap -> fade in) instead of a hard cut.
    - Duration is customizable in Preferences (`FX Swap Fade (ms)`, 0–1000 ms, default 150 ms; 0 = immediate hard cut).
  - **Knob Labeling**:
    - Knob 1 controls the chain's `SUPER` knob. Middle-clicking it does nothing (centring it would move every linked slot at once).
    - Knobs 2–4 display `META`, while the effect name itself is clearly displayed in the slot cell below. A slot whose Metaknob has no targets keeps its effect name; its tooltip says the knob does nothing until you add a target on the slot's Edit tab.
  - **Focus Mode (Traktor / Mixxx style)**:
    - **Entering Focus Mode**:
      - Click any slot pill (`[1]`, `[2]`, or `[3]`) in the FX row header.
      - Or double-click any slot cell's effect name.
      - Or right-click a slot cell and select **Focus Mode (Edit Parameters)**.
    - **Header Controls in Focus Mode**:
      - `[⋮]`: Chain kebab menu remains accessible for Save As, Clear, etc.
      - `[Focused Effect Name ▾]`: Displays the name of the focused effect; clicking points the Library's FX list at that slot to audition or swap shaders.
      - `[◀ P1/N ▶]`: Parameter page stepper; appears automatically whenever the focused shader exposes more than 3 parameters.
      - `[1] [2] [3]`: Slot focus pills with clean styling. The active slot pill is highlighted in blue accent. Click another slot pill to switch focus instantly, or click the active focused slot pill a second time (or press `Escape`) to exit Focus Mode back to the 3-slot chain view.
    - **4 Knobs in Focus Mode**:
      - **Knob 1 (`META`)**: The focused slot's Metaknob (`$chainLabel/FX/FX<slot>/Meta`). Its Dry/Wet is the `Wet` slider in the chain header. The focused slot's `FxSlotCell` is drawn underneath so shortlist stepping (hover `◀ ▶` or Ctrl + mouse wheel) and picker access remain directly below the knob, with the slot's bypass button to its left.
      - **Knobs 2–4 (`Top Parameters`)**: Dynamically retargeted to the focused shader's parameters on the active page, in the slot's knob order (set in the Edit bay's **Knobs** list; the effect's own order by default) (e.g. `SPEED`, `INTENSITY`, `COLOR`).
      - **Parameter Cells (`FxParamCell`)**: Drawn under Knobs 2–4 with the parameter's name and a modulation indicator dot. The current value is shown inside the knob face, and a `[⟲]` reset button (restores the authored default) sits to the left of the knob. Middle-clicking the knob does the same. Replacing the effect with one that has fewer parameter pages moves the page back to the last one.
  - **Stable Layout**: Knobs stay the same size and in the same place whichever mode a row is in (source, FX group, or Focus Mode), and switching one row never resizes the others. Knob names and effect/parameter names share the same line under each knob. Names too long for it end in `…`; hover the knob for the full name.
    - **Seamless Hardware MIDI Retargeting**:
      - Physical MIDI controllers mapped to the row's standard macro paths (`Macro/<bankId>/knob_1..4`) immediately control the focused slot's Metaknob and parameters without requiring any MIDI remapping or controller mode switching.
      - Exiting Focus Mode restores Knob 1 to `SUPER` and Knobs 2–4 to `META`.
  - **Chain View**:
    - Shows one row per FX slot with the deck's source row under them, so all three effects are playable at once, with the Browse list underneath. Open it from **Chain View** in any FX chain's `[⋮]` menu, or with the **Chain** button on the pair view's Browse header. Master has one too, with the Transitions row at the bottom.
    - Rows 1-3 are **FX1**, **FX2** and **FX3**. Each always shows its own slot, whatever the deck's FX row was doing: knob 1 is the slot's Metaknob (tap to bypass), knobs 2-4 its parameters on that slot's page. Beside the knobs: the effect's name (click to point the Browse list at that slot), the chain's `[⋮]` menu, the slot's `Wet` slider and, when the effect has more than three parameters, `[◀ P1/N ▶]`. Touching a slot row's knob also points the Browse list at that slot. The deck's die and FX ON button are on the FX1 row.
    - **Load** (next to **Chain** on the Browse header) swaps the source row (row 4) for a load row, right above the list: the effect highlighted in the list, and three targets, `→ FX1`, `→ FX2`, `→ FX3`, that load it into that slot (Ctrl+Z undoes it). The slot rows don't move, so you can load an effect, play it, and compare it with the other two. Press **Load** again to get the source row back.
    - `Esc` (or **Back**) leaves Chain view in one press, back to your Perform page. A page tab or opening Edit leaves it too.
  - **Performance Matrix Tabs**:
    - Deck FX chains are on each deck's FX row; Master FX is on the Master FX row, on the **MIXER** tab.
    - The **Transitions** row includes a `[DICES]` die button to randomize transition parameters with undo support.

---

## MIDI Hardware & Control Mappings

Liquid LSD includes an intelligent, multi-type MIDI subsystem for connecting hardware controllers (DJ controllers, fader banks, rotary knobs, pads, foot switches, and keyboards).

### Quick Setup

1. Connect your USB or DIN MIDI interface.
2. Open **Preferences → MIDI Controls** (or press `Ctrl+P`).
3. Ensure **Enable MIDI Subsystem** is checked. The background watchdog automatically detects newly connected controllers without restarting the application.
4. Check the **Live MIDI Monitor (Sniffer)** at the top of the panel: moving any knob or pressing any pad on your controller will immediately stream incoming packets (Channel, Message Type, Index, and Values).

### MIDI Learn & Modulator Variables

You can map any parameter, internal modulator variable, matrix CV modulator, or global performance action:

1. **In-Situ Right-Click Learn (Fastest)**:
   - Right-click any slider or variable label in the UI — including an LFO's **Speed / Subdivision**, a modulator's range (**Min**, **Max**, **Base** and **Amount**, from the captions above it), **Asymmetry (Slope)**, **Morph**, **Hold**, or a parameter's **Initial Range (Base Value)**.
   - Select **MIDI Learn (...)** from the context menu. This is a controller mapping: it sets the value itself and is saved in your controller profile, not in the preset. The slider will pulse in cyan/blue while awaiting hardware input.
   - Move a knob, fader, or press a pad on your MIDI controller. Liquid LSD immediately maps the control, preserves your configured min/max limits, and saves the mapping to the active profile.
   - If a macro knob currently drives that value (its slider shows the cyan lock and a `[K#]` badge), **MIDI Learn** is greyed out as "locked by K#": the knob rewrites the value every frame, so a mapping would do nothing. Release the target first (uncheck it in the macro editor), or map a different value.
   - Right-click again and select **Cancel MIDI Learn** if needed.

2. **Modulation Matrix Cells**:
   - Click any cell in the MIDI column of the Parameters matrix, then click **Learn MIDI Modulator** (or **Re-Learn MIDI Modulator**) in Modulation. This adds a MIDI modulator that is saved in the preset and adds on top of the parameter's value; **Clear MIDI Modulator** removes it.

3. **Global Performance Actions**:
   - In **Preferences → MIDI Controls**, click **Learn** next to *A/B Queue Next*, *A/B Queue Prev*, *BG Queue Next*, *BG Queue Prev*, *Transition Queue Next / Prev*, or *Tap Tempo Trigger*.

4. **Modulator Variable Paths**:
   - Modulator variables use unified path syntax: `<parameterPath>:mod/<modulatorId>/<propertyName>`. Learn writes the modulator's stable id, so the mapping keeps following that modulator when others are added, removed or reordered. Older numeric paths such as `Deck A/geometry/zoom:mod/0/subdivision`, `:mod/0/depth` or `:mod/1/morph` still work and resolve by list position. Modulator mappings resolve dynamically each frame and display user-friendly labels (e.g. `Deck A/geometry/zoom [Speed]`; LFO 2 properties read `[LFO 2 Speed]` and so on) in the MIDI Preferences mapping table.

### Intelligent Signal Classification

When you turn a knob or tap a pad during Learn mode, Liquid LSD inspects the incoming stream and classifies it automatically:
- **Note On / Off:** Identified as a discrete button (pads/keys), defaulting to Momentary mode.
- **Continuous CC:** Identified as an absolute continuous pot or slider ($0 \dots 127$).
- **Relative Rotary Encoders:** Endless rotaries sending delta step packets ($63/65$ or $1/127$) are auto-classified into relative decoding mode.
- **Pitch Bend:** 14-bit bipolar inputs are mapped with center-spring return.

You can override any auto-detected mode at any time using the dropdowns in **Preferences → MIDI Controls**.

### Fine-Tuning Continuous Controls

In the **Parameter Mappings** table of the MIDI tab:
- **Min / Max Bounds:** Clamp physical travel to a specific sub-range of the parameter.
- **Invert:** Flips the physical direction ($0 \leftrightarrow 127$).
- **Slew (Smoothing):** Configurable smoothing filter ($0 \dots 250\,\text{ms}$) that eliminates 7-bit "zipper noise" or stepped visual jumps on sensitive shader uniforms.
- **Soft Takeover (Pickup):** Toggle between *Immediate* jump and *Soft Takeover*. With Soft Takeover active, parameter values will not jump upon loading a new preset until your physical knob/fader crosses the stored software value. The UI indicates `Awaiting Pickup` along with physical knob telemetry until synced.

### Discrete Controls (Buttons & Pads)

Hardware buttons and pads support four distinct trigger behaviors:
- **Momentary:** Active only while held; snaps back to minimum/default on release (ideal for video strobes, momentary feedback bursts, and glitch triggers).
- **Toggle (Latched):** Flips state on each press.
- **Step Increment:** Each press increments the parameter value by a configurable step size.
- **Step Decrement:** Each press decrements the parameter value by a configurable step size.

### Relative Rotary Encoders

Liquid LSD supports the three industry-standard relative encoding formats used by hardware like the DJ TechTools MIDI Fighter Twister, Behringer X-Touch, and Arturia controllers:
- **Binary Offset (64-centric):** $65 = +1, 63 = -1$.
- **Signed Bit (1-centric):** $1 = +1, 65 = -1$.
- **Two's Complement (1-centric):** $1 = +1, 127 = -1$.
Each rotary mapping includes an editable **Step** multiplier to dial in coarse or fine rotational sensitivity.

### Profiles

All assignments are stored in JSON profiles under `library/midi/<profile_name>.json`. You can create, save, switch, and delete mapping profiles in the MIDI tab, allowing you to quickly switch between different hardware setups (e.g. home studio controller vs live gig setup).

### Controller Profiles: Midi Fighter Twister

<a id="twister-setup"></a><a id="twister-layout"></a><a id="twister-gestures"></a><a id="twister-walkthrough"></a><a id="twister-side-buttons"></a><a id="twister-lights"></a><a id="twister-troubleshooting"></a><a id="twister-xt"></a><a id="twister-own-profiles"></a>
A Midi Fighter Twister is recognised when you plug it in, and its 16 knobs drive the 16 knobs on screen. Everything about it, with a diagram for each view and a printable cheat sheet, is on its own page: **[Midi Fighter Twister](twister.md)**. That page also covers [writing your own controller profile](twister.md#twister-own-profiles).

<a id="rand-hold"></a>
### Taking a knob from Rand

While a deck's **Rand** trigger is modulated (as in the 4-Bar Morphs and Slow Drift Styles), Rand keeps moving every knob whose parameter has a random range. Turn one of those knobs and Rand lets go of it: the value stays where you put it, and only its modulators (audio, beat, LFO) still move the parameter around it.

- **What you see:** a pin and a white ring on the knob, a white LED on the Twister, and a pin with the number of held parameters beside the die on the deck's source row.
- **Hand one back:** tap the knob, or middle-click it on screen. It blinks and stays put until the Rand wave next turns, then glides on from there. Tap again while it blinks to keep it. A value without a knob has a **Held: hand back to Rand** button under its slider in Edit.
- **Hand them all back:** click the number beside the die. The die itself, changing Style and stopping Rand also end every hold. Loading a preset or source ends the holds on the source's knobs, but effects you hold stay held, because the load does not touch them.
- The mouse, learned MIDI mappings and OSC hold a parameter the same way.
- **Crossfader:** where it has a random range (Rand All rolls it), moving it by hand (slider, **A** / **B** buttons, TRANS knob 1, touch console) holds it too, and the range stays. TRANS knob 1 shows no pin and the deck counts don't include it: hand it back with **Held: hand back to Rand** on the **Crossfade** row in Edit.

---

## OSC / TouchOSC Control Surfaces

Liquid LSD includes a native, zero-dependency OSC 1.0 server for wireless control from TouchOSC and other OSC-capable apps on phones and tablets — no external bridge software required.

### Quick Setup

1. Open **Preferences → OSC Controls** (or press `Ctrl+P`).
2. Check **Enable OSC Server**. By default it listens on UDP port `8000` and sends feedback out on port `9000` — both are editable, with a **Restart Server** button to apply port changes.
3. Point your TouchOSC layout at your computer's IP address, using the same inbound/outbound ports. Move any control on the layout — Liquid LSD automatically learns the client's IP from the first packet it receives, so there's nothing to configure on the desktop side beyond the ports.
4. The **Live Packet Sniffer** in the OSC Controls tab streams recent inbound and outbound traffic (address, arguments, and remote host) so you can confirm packets are arriving.

### OSC Learn & Modulator Variables

You can map OSC controls either in-situ from the UI or manually from Preferences:

1. **In-Situ Right-Click Learn (Fastest)**:
   - Right-click any slider or variable label in the UI — including an LFO's **Speed / Subdivision**, a modulator's range (**Min**, **Max**, **Base** and **Amount**, from the captions above it), **Asymmetry**, a parameter's **Initial Range (Base Value)**, the crossfader, fade speed, or a deck/transition queue's `<`/`>` buttons.
   - Select **OSC Learn (...)** from the context menu. The control will pulse in amber while awaiting input.
   - Move a fader, knob, or XY pad on your TouchOSC surface. Liquid LSD ignores the first packet from a new address (guarding against a controller's connect-time sync burst) and maps once a later packet actually moves the value, preserving your configured min/max limits and saving the mapping to the active profile.
   - As with MIDI, **OSC Learn** is greyed out as "locked by K#" while an enabled macro knob target drives that value.
   - Right-click again and select **Cancel OSC Learn** (or cancel from Preferences) if needed. Once mapped, the same context menu offers **Clear OSC Mapping** to remove it without leaving the performance view.

2. **Manual Learn from Preferences**:
   - Open **Preferences → OSC Controls**.
   - Type or paste the target parameter or modulator path into the **OSC Learn** field:
     - Base parameters: `Mixer/crossfade`, `Deck A/geometry/zoom`, `Master/FX1/speed`.
     - Modulator variables: `Deck A/geometry/zoom:mod/<modulatorId>/subdivision` (a numeric `:mod/0/...` is a legacy list position and still works).
   - Click **Start Learn**, then move the control on your OSC surface.

3. **TouchOSC XY Pads & Multi-Argument Vectors**:
   - Multi-argument messages (e.g. `/2/xy`) are automatically unpacked into per-axis sub-addresses (`/2/xy/0` for X, `/2/xy/1` for Y). Learning from an XY pad maps the active axis.

4. **Argument types**: floats (`f`), ints (`i`), doubles (`d`) and 64-bit ints (`h`) all drive values; strings, booleans, timetags, colours and MIDI arguments are read but don't move anything. A message stops at a type the app doesn't know.

### Fine-Tuning & Shaping

The **Address Mappings** table in the OSC Controls tab offers comprehensive per-control shaping:
- **Min / Max Clamping**: Scales the incoming controller range $[0.0, 1.0]$ to custom parameter boundaries (e.g., $0.1\,\text{s} \dots 8.0\,\text{s}$ for an LFO period).
- **Invert**: Inverts incoming values ($1.0 - x$).
- **Slew Rate Smoothing**: Exponential filter ($0 \dots 250\,\text{ms}$) to smooth out coarse touch faders or packet jitter without visual stepping.
- **Soft Takeover (Pickup)**: Prevents value jumping by waiting until the physical controller crosses the current software value before taking over control.

Macro Knobs also respond directly to `/macro/<bankId>/knob/1`–`/macro/<bankId>/knob/8` (no manual mapping needed), and broadcast their values back out over OSC whenever they change — keeping tablet layouts in bidirectional sync. See [Macro Controls & the Perform View](macros_and_rack.md).

### Profiles

Like MIDI, OSC address mappings are stored in JSON profiles under `library/osc/<profile_name>.json`. Create, save, switch, and delete profiles from the OSC Controls tab to switch between different tablet layouts or venues.


## Perform Pages

You manage pages in **Preferences > MIDI Controls > Perform Pages** (it is there even with MIDI turned off).

The tab strip above the matrix (A/B, BG/PV, MIXER) lists *pages*: each is four rows. Clicking a tab closes Edit and the Pair view, stops browsing a slot, and shows that page's rows, including when you click the tab you are already on. You can add your own by putting a JSON file in `library/perform_pages/` (press Reload Pages in Preferences > MIDI Controls, or restart the app, to pick it up):

```json
{
  "id": "mine",
  "name": "MINE",
  "tooltip": "Deck A source, Deck A FX, Transitions and Clock & Global",
  "rows": [
    { "row": "deck.A.src" }, { "row": "deck.A.fx" }, { "row": "trans" }, { "row": "global" }
  ]
}
```

A page needs exactly 4 rows. Row names: `deck.A.src` and `deck.A.fx` (likewise `B`, `BG`, `PV`) for a deck's source row and FX row, `master.mix` and `master.fx` for Master's levels and Master FX, `trans`, `global`. Each FX slot also has a row of its own: `deck.A.fx1`, `deck.A.fx2`, `deck.A.fx3` (likewise for the other decks) and `master.fx1` to `master.fx3`. A slot row always shows its slot, whatever the chain's FX row is doing: knob 1 is the slot's Metaknob (tap to bypass), knobs 2-4 its parameters on the slot's own page (Shift + tap a parameter knob for the next page). A page of `deck.A.src`, `deck.A.fx`, `deck.B.src`, `deck.B.fx` shows both halves of both decks at once. A file whose `id` is `ab`, `bgpv`, `mixer` or `master` replaces that built-in page. Pages saved by an earlier version that name `deck.<tag>.srcfx` or `master` are skipped (the log says why): replace those rows with the split ones above. You can also manage pages in **Preferences > MIDI Controls > Perform Pages**: copy a built-in page to edit it, create a new page, rename it and pick each of its four rows from a list, or delete it again. Edits are saved at once. Each page shows its **controller name** (`perform.<id>`), the name a controller profile uses; it does not change when you rename the page. To get a different name, type one into **Name for a copy** and press **Copy As New Page**, then hide the original if you like. Untick **Show in tab strip** to hide a page's tab (a Twister bank that selects it still shows it, with a temporary tab while it is active); with more than five tabs they narrow to fit. Files with mistakes are skipped; the log says why. A controller profile can select your page with `perform.mine`.

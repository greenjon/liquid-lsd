# Modulation

Modulation is how you make your visuals react to music, touch, MIDI, oscillators, or a sequencer. Instead of just setting parameters to fixed values, you connect them to live signals — audio energy, LFOs, step patterns, or MIDI knobs — and let those signals drive what's happening on screen.

---

## The CV Grid

The CV grid is the middle column of **Edit** (click a row's gear in the Perform view). It's a matrix:

- **Rows** = visual parameters (Lobes, Zoom, Hue, Feedback Decay, etc.)
- **Columns** = modulation sources (manual value, MIDI, LFO, Sequencer, Audio)

Click any cell at the intersection of a parameter and a source type to configure that connection. Active cells show an animated readout knob so you can see the live signal at a glance.

The side rail on the left (`[MST] [OUT] [A] [B] [BG] [PV]`) switches between the master levels and clock controls, the output stage and the decks; the section tabs above the grid switch between a deck's source (`SRC`) and its `FX` chain, the output stage's `FX` / `TRANS`, or the MST tab's `LEVELS` / `CTRL`. The selected cell's details appear in the Modulation column on the right.

### Columns

Each column is colour-coded:

- **VAL** (mint cyan) — The manual base value, plus range limits and a reset button.
- **MIDI** (violet) — Hardware MIDI controller assignments.
- **LFO** (sky blue) — Low-frequency oscillators.
- **SEQ** (lime green) — Step sequencer.
- **AUD** (amber) — Audio modulation.

You can hide columns you're not using via the **⋮** kebab menu, positioned just left of the **VAL** column header and aligned with the row action buttons below it. That menu also shows warnings if a loaded preset uses modulators that are currently hidden or offline, with a one-click **Turn On Needed Columns** button to sort it out.

---

## Audio Modulation

Clicking an **AUD** cell opens the audio modulator config. Each parameter has two independent audio slots (Audio 1 and Audio 2), shown one above the other, each with its own power button. Turning one on or off leaves the other alone; clearing Audio 1 empties it without moving Audio 2 up.

**Auto Gain:** audio signals are always normalized against each band's own level over the last 20 seconds or so, so a modulator behaves the same whether the feed is quiet or hot; you don't set it up. It keeps the music's shape: during a breakdown it holds on to the level from before, so the breakdown looks calm for as long as it lasts and the drop hits, and when a quieter or louder song settles in it adopts that as the new normal. To make the picture follow the music more or less, use **Audio Response** (below). **Input Trim** (Preferences > Audio Hardware) is only for setting up the input: raise it if the panel says the input is too quiet for beat detection. See [The Audio Hardware panel](#the-audio-hardware-panel).

**Built-in responses:** most stock sources, every stock effect and every stock transition but Linear Crossfade ship with audio and beat modulators already wired on their key parameters: one running, and one or two alternates sitting bypassed in the same row, so you switch an alternate on (and the running one off) by clicking its AUD or LFO cell. They are ordinary modulators, so edit or delete them freely. To make everything that follows the music move more or less, use **Preferences > Audio Hardware > Audio Response** (0% = nothing follows the music, 100% = as tuned, up to 200%); it scales the audio signals themselves, so it applies to built-in and hand-made audio modulators alike, and leaves LFOs and the beat alone. A default you saved yourself replaces the built-in response, and a preset that stores its own parameters replaces it too. On an effect, a response on the parameter its main knob (Metaknob) drives multiplies rather than adds (MUL), so an effect turned down to zero stays off and turning it up makes the hits bigger too. The stock FX chains carry the built-in effect responses; a chain you saved yourself keeps the parameters it stored. A transition's response only plays during a fade (with the crossfader fully on A or B the visible deck is shown as is), and the stock transition presets carry the same responses. Luminous Flash's Spread and Film Burn's Burn Spread have none on purpose: pushed above about 45% they make the picture pop the moment a fade starts.

**Breakdowns and drops:** every stock source also runs a Section **Energy** modulator (its breakdown look) and a Section **Drop** modulator (one hit on the drop), on top of its other responses; see Section below. Effects are more sparing, because they sit on a source that already reacts: Bloom, Anamorphic Streak, Radial Blur, Kaleidoscope, Pinch/Bulge and Vortex Swirl hit on the drop, and Bloom (softer, wider glow) and Fluid Smear (melts further) change in a breakdown. Every other effect except Invert and Luma Key has a drop hit sitting bypassed, ready to switch on. Transitions have none: they only show during a fade, which rarely meets a drop.

**Built-in random ranges:** every stock shader source also ships with a random range (the **Initial Range** slider with its dice on) on the parameters that change its look: types, colour modes and palettes, twists, folds, sizes, glow, hue and saturation. The deck die rolls new values inside them, and the deck's **Rand** control fades from one roll to the next. Put an LFO (a triangle, say) on Rand for an endless glide: each time it reaches the top or the bottom a fresh roll becomes the next destination, so A fades to B, B to C and so on. Its Min/Max must span the whole 0 to 100%, or it turns back before an end and fades between the same two rolls. Controls that decide whether the picture is watchable at all (Brightness, Quality, reseed triggers) have none. Each range stops short of the parameter's limit by the reach of its running audio or LFO response, so a roll never leaves the response pressed against a limit. Stepped parameters (types, modes, palettes, side counts) give every step an equal chance and switch halfway through a Rand fade rather than stepping through the values in between. A parameter a macro knob drives takes part too: the roll moves the knob. **Ctrl+Z** after a roll puts the values and knob positions back. Like the audio responses, a default you saved yourself or a preset that stores its own parameters replaces the ranges. A knob you turn while Rand is running stays put until you hand it back; see [Taking a knob from Rand](performance_controls.md#rand-hold).

Stock **effects** and **transitions** ship random ranges the same way. The deck die and Rand roll the effects in that deck's chain along with its source (the whole-rig die and Rand All also roll the Master FX chain). An effect's main knob, its Metaknob, is never rolled: it says how much of the effect you get, so the roll changes the effect's look (angle, segments, centre, palette, mode) and leaves the amount to you. Invert and Luma Key have nothing else to roll. The transition die on the Transitions row rolls only the transition's ranged inputs, inside their ranges, and its TRANS knobs move with it; Rand All rolls the transition too. Every transition range is kept low enough that nothing shows with the crossfader at rest. The stock FX chains carry the ranges too; a chain you saved yourself keeps what it stored.

### Frequency bands

| Band | What it tracks                                     |
| ---- | -------------------------------------------------- |
| AMP  | Full-spectrum energy                               |
| BASS | Low end — kick drums, sub-bass (below ~150 Hz)     |
| MID  | Midrange — vocals, snare body, lead synths (~1 kHz) |
| HI-MID | Upper mids — snare crack, vocal edge, guitars (~2-5 kHz) |
| HIGH | Top end — hi-hats, cymbals, texture (above ~5 kHz) |

### Detection modes

- **Continuous** — Tracks the ongoing energy level of the band. Good for sustained movement, breathing dynamics, amplitude-following effects.
- **Transient** — Fires on drum hits and attacks that stand out from what the band has just been doing, so it is sharp and percussive. A sustained bass note doesn't trigger it, and a kick on top of one does. Great for flashes, jumps or snaps on drum hits.
- **Section** — Follows the shape of the song instead of its beats. Pick a signal:
  - **Energy** compares how loud the music is now with the last 20 seconds or so. It rests in the middle of the range during normal playing, sinks toward Min in a breakdown and stays there until the drop, and rises toward Max when the song gets louder. Use it to calm things down in a breakdown (smaller, slower, darker) and open them up when the music builds.
  - **Bass, Mid, Hi-Mid and High Energy** do the same for one band, so a look can follow the hats coming in or the bass leaving, whatever the rest of the mix is doing. A band with nothing in it stays in the middle.
  - **Drop** jumps to Max when a breakdown ends with the bass coming back, then falls back to Min over 4 bars. Use it for one big hit on the drop: a flash, a zoom punch, an effect swept in. The drop is detected about half a second after the bass comes back (two loud kicks in a row), and the hit is dated back to that beat, so it starts slightly decayed but in time with the music.

  Section signals need about 20 seconds of music before they react. They are not scaled by Audio Response and have no response profile (they're already smooth), so only the range applies. A breakdown has to last at least 4 seconds before its end counts as a drop.

  Every stock source ships with one Energy and one Drop modulator already running (for example "breakdown drains colour" on Saturation and "drop surge" on Flight Speed), and so do a few effects (see Built-in responses above). They sit next to the parameter's other modulators; bypass one to turn it off.

### Response profiles

These control how quickly the signal rises and falls:

| Profile                 | Attack / decay | Character                                                        |
| ----------------------- | -------------- | ---------------------------------------------------------------- |
| Instant (Raw / 1-Frame) | 0 / 0 ms       | No smoothing — raw and jittery.                                  |
| Strobe / Snap           | 0 / 35 ms      | Immediate attack, fast release. Good for fast percussive tracks. |
| Punchy (Accent)         | 5 / 150 ms     | Slight attack, medium release. Captures rhythm cleanly.          |
| Smooth Swell            | 40 / 400 ms    | Slower attack, long release. Peaks become gentle pulses.         |
| Slow Bloom              | 100 / 900 ms   | Gradual rise, lingering tail.                                    |
| Ambient Drift           | 250 / 1800 ms  | Long, fluid swells. Ideal for ambient or drone music.            |
| Custom…                 | your own       | Set your own attack and decay times.                             |

Selecting **Custom** inherits the timings from whatever profile was active before, so you can fine-tune from a sensible starting point.

### The oscilloscope

The oscilloscope shows two traces: the raw audio energy (faint ghost trace) and the smoothed follower output (solid line). This makes it easy to see how the profile is shaping the signal before it reaches your parameter.

### Range (Min / Max)

The dual-handled range slider at the bottom sets the floor and ceiling of the modulation output. For example, if you want bass energy to push Lobes between 3 and 8, set Min to 3 and Max to 8.

Min and Max are measured from the parameter's set value, and moving one never moves the other. Audio sources only push upward from silence, so Min is the resting offset and Max is the loudest peak. Section **Energy** is the exception: it swings both ways, so it rests halfway between Min and Max, with Min the depth of a breakdown and Max a much louder passage.

The range row works the same on every modulator (audio, LFO, step sequencer, MIDI); see [The Modulation Range](#the-modulation-range) below for sliding it, Base and Amount, and how its dice rolls.

### Invert

**Invert** (just above the range) flips the signal: silence drives the parameter to Max and loud hits pull it toward Min. Inverted Section **Energy** rises in a breakdown and sinks when the song gets louder; inverted **Drop** dips on the drop and recovers over 4 bars. The response profile still sets how fast it reacts, so with Punchy the parameter drops on each kick and eases back up.

On **MUL**, an inverted modulator ducks the parameter on every hit, like sidechain pumping: for example, Brightness that dims a little on each kick. Two parameters on the same band, one inverted, move in opposite directions. With no audio at all (input muted, stream stopped), an inverted modulator sits at Max, so the parameter can look stuck until the music comes back.

### The Audio Hardware panel

**Preferences → Audio Hardware** (`Ctrl+P` opens Preferences) is where the audio comes in and where you can watch what the modulators hear.

- **Device and routing** — **Enable Audio Engine**, the **Audio Backend** (Auto tries JACK first and falls back to Java Sound), the **Input Hardware Device** (greyed out while JACK / PipeWire manages capture; the refresh button rescans in the background, showing "Scanning for devices..." meanwhile) and **Channel Routing** (Mix L + R, Left Only or Right Only).
- **Input Trim** (0 to 10×, default 1×) and, where the system allows it, **System Volume** (the system's own recording level; the label shows `[MUTED]` when it is muted). Both are for setting up the input so beat detection hears enough. They don't change how much the picture moves, because auto gain levels the signals afterwards.
- **Sync State** — `ACTIVE` when a signal is coming in and the tempo is being tracked, `SILENT` when there is no input or it is too quiet. If the peak meter moves but the state stays `SILENT`, the panel says the input is too quiet for beat detection: raise Input Trim or System Volume. If the engine isn't running at all, a **Retry Connection** button appears.
- **Audio Response** (0% to 200%, default 100%) — the one control for how strongly everything that follows the music moves. It scales the band levels and Transient signals that every audio modulator reads, built-in or your own. At 0% those signals stop moving, but the section signals (Energy, Drop) are not scaled, so breakdowns and drops still change the stock looks. LFOs, beat detection and the beat clock are not affected either.
- **Auto gain readout** — the line under Audio Response (`Auto gain  amp 1.0x  bass 1.3x ...`) shows how much auto gain is lifting each band right now. `1.0x` means the band is already at the reference level.
- **Sections readout** — the next line shows the song-section detector behind the Section **Energy** and **Drop** signals: `listening...` for the first 20 seconds or so, then `normal` or `BREAKDOWN`, the low-end level now as a percentage of its usual level, how long it has been under 45% (a breakdown starts after 3 s), and how many drops it has called. The detector listens to the low end (70% bass, 30% full mix) before auto gain.
- **Meters and scopes** — the right column has the stereo input peak meter (before routing; a channel that routing drops is marked `[Bypassed]`) and a scope for each signal a modulator can use: the raw buffer, the beat sine, the five bands (Continuous) and their hits (Transient), and the Section signals. Watch **Section Energy** and **Section Drop** through a track to see when a breakdown and drop are detected.
- **Master Tempo & Link** shows the current BPM, the clock source and Ableton Link status, with a button to the Tempo & Sync page.

---

## LFO Modulation

Clicking an **LFO** cell opens the LFO config. Each cell has a primary oscillator and an optional secondary modulator.

### Primary LFO (LFO 1)

**Waveforms:**

- **Sine** — Smooth, rounded oscillation.
- **Triangle** — Linear rise and fall, adjustable asymmetry.
- **Square** — Snaps between two values. Adjust pulse width with the Hold control.
- **Random (Sample & Hold)** — Holds a random value for each cycle, then jumps to a new one.

**Clock mode:**

- **Time** — Set the period in seconds. Use Fast / Medium / Slow sliders. Changing the period (by hand, from a controller, a macro or a preset morph) only changes how fast the LFO runs; it never jumps.
- **Beat** — Synced to the beat clock. Subdivisions from 1/8 beat to 8 bars.

**Waveshaping:**

- **Slope** — Makes the waveform asymmetric. At 0.5 it's symmetric; at 1.0 you get a slow rise and a fast drop.
- **Morph** — Softens sharp corners. At 0.0 you get a pure triangle; at 1.0 you get a smooth sine-like curve.
- **Hold** — Compresses the transition into a shorter moment and adds a plateau at the peak.

**Range (Min / Max):** Sets the output range directly: say "I want this to move between 2.0 and 6.0" and set those values. Min and Max are the lowest and highest the LFO reaches, whatever the parameter's own range, and moving one leaves the other where it is. (The LFO swings evenly either side of the midpoint, so on a 0-to-1 parameter a Min below the set value pulls the parameter down as well as up; the result is clamped at the parameter's limits.) See [The Modulation Range](#the-modulation-range) for sliding the range and for Base and Amount.

### Secondary Modulator (LFO 2)

LFO 2 modulates LFO 1 to add movement and complexity. It is off until you turn it on with its power button or pick a mode:

- **Off** — LFO 2 does nothing; LFO 1 runs on its own.
- **AM (Amplitude Modulation)** — LFO 2 scales LFO 1's depth up and down, making the oscillation breathe.
- **PM (Phase Modulation)** — LFO 2 shifts LFO 1's phase, making it wobble in time.
- **Add** — LFO 2's output is added directly to LFO 1's output.

Each parameter has one LFO. LFO 2 is the second oscillator inside it, not a second modulator.

---

## Step Sequencer

The sequencer outputs a stepped voltage pattern that advances with each beat or at a set interval — good for geometric shifts, colour steps, and rhythmic stutter effects.

> **Note:** The sequencer is on by default. If you don't use it, turn it off in **Preferences → General** (under Features, "Enable Step Sequencer"), or from the **⋮** kebab menu left of Edit's **VAL** column header, to hide its column and tab.

### The step editor

Each step is a bar. Bars sit in rows of up to 16, so a 32-step pattern is two rows. The step playing now is outlined, and every fourth step is numbered. A white line traces the output as it will actually move: flat steps when Step Hold is 100%, slides when it is lower. A dot rides the line at the current position.

- **Paint** — click and drag across the bars to draw a pattern. Values snap to the **Snap** grid (5% by default; pick Off, 10%, 12.5% or 25% in the toolbar), and holding `Shift` paints freely. A fast drag fills the steps in between.
- **Nudge** — hover a bar and scroll, by one Snap step per notch (`Shift` for 1%, `Ctrl` for 20%).
- **Keyboard** — clicking a bar selects it (thin outline). While the pointer is over the bars, `Left` / `Right` move the selection, `Up` / `Down` nudge it (`Shift` for 1%), `Delete` or `Backspace` resets it, and `Enter` opens the number box.
- **Type a value** — double-click a bar, type a number (0 to 100, or -100 to 100 for a bipolar parameter) and press Enter.
- **Reset** — right-click or middle-click a bar to set it to 0.

**Length** is a 1 to 32 slider, so odd lengths such as 5 or 7 work. Steps past the end are kept and shown ghosted after the last playing step, so lengthening again brings them back. **Phase** starts the pattern part-way through, and **Sync to Step 1** restarts it now.

### Pattern tools

The row above the bars edits the active steps:

- **Randomize** — random values. **Auto** (when randomization is enabled) — also re-roll the pattern whenever a preset or deck is randomized; the deck morph then slides between patterns. **Invert** — flip every step.
- **Shift <** / **Shift >** — rotate the pattern one step earlier or later.
- **Copy** / **Paste** — copy a pattern (with its length) from one sequencer to another.
- **Fill...** — Ramp Up, Ramp Down, Triangle, Alternate, Pulse or All On.
- **Euclid...** — spread N hits evenly across the pattern, the classic euclidean rhythm, with a Rotate control and a preview before you apply.
- **Clear** — reset all 32 steps to 0.
- **Snap** — the grid painting and nudging snap to.

### Timing

- **Beat** — Syncs to the beat clock. Pick a subdivision from 1/16 to 4 beats per step.
- **Time** — Wall clock seconds per step (0.01s to 5.0s).
- **Frame** — Advances every N render frames (1 to 120).

Changing the clock unit keeps the same step duration where it can. Changing a Time or Frame interval while it plays keeps the current step and only changes the speed.

### Glide

- **Step Hold** slider — At 100% the value jumps instantly and holds flat for the full step. At 0% it glides smoothly from one step to the next over the whole duration. In between you get a hold then glide. It has a dice to randomize within a range, like the other sliders.
- **Glide Curve** — Linear is a straight ramp; Smooth is an S-curve with gentle acceleration and deceleration. Greyed out while Step Hold is 100%, since nothing glides.

### Range

The **Modulation Range** row sets where the bottom and the top of the step grid land on the parameter: a step at the bottom of the grid gives Min, a step at the top gives Max. It works like every other modulator's range; see [The Modulation Range](#the-modulation-range).

---

## The Modulation Range

Every modulator (audio, LFO, step sequencer, MIDI) ends in the same **Modulation Range** row: two handles for **Min** and **Max**, measured from the parameter's set value. On a MIDI modulator the knob at 0 gives Min and at 127 gives Max.

**Slide the whole range:** drag the bar between the handles, or hold **Shift** and drag anywhere on the track. The span stays the same and the range stops where an end meets the end of the track.

**Base and Amount:** the same range can be described as a **Base** and an **Amount**. For modulators that swing both ways (LFOs, the sequencer on a parameter that goes negative), Base is the middle of the range and Amount how far it reaches either side. For modulators that only push up from rest (audio, MIDI, the sequencer on a 0-to-1 parameter), Base is where it rests (the bottom) and Amount how far it reaches up. Right-click the **Base** or **Amount** caption above the track for MIDI Learn and OSC Learn, or click it while a macro knob is learning. (A MIDI modulator's own range can't be mapped: that would be a controller driving a controller.) A control on Base moves the range without changing its size; a control on Amount opens or closes it. Min and Max can be learned the same way, from their own captions. Because a mapping is tied to Base, Amount, Min or Max, never to what the row shows, it keeps working however you edit the range on screen.

From the screen the range stays on the track. A controller can push it further: Base near the top with a large Amount sends Max past the end, and the parameter's own limit then clamps the result.

**Rolling the range:** turn on the row's dice and the row splits into two roll rows. The button under the row's name picks what is rolled:

- **Ends** rolls Min and Max separately, each somewhere in its own row. Good when any range will do and you want the most variety.
- **Base·Amt** rolls Base and Amount separately. Pin Base (the lock in its row) to keep the range centred where it is while its size varies; pin Amount to keep the size and move it around.

In either mode the lock at the left of a row pins that row: rolls leave it alone, and the row then edits its current value. Right-click the dice to roll now. A preset made before this change keeps rolling the way it did: audio and LFO ranges in Ends, sequencer and MIDI ranges in Base·Amt.

---

## Modulation Operators

When you set up a modulator, you also choose how it combines with the base value:

- **ADD** — The modulation signal is added on top of the base value. Most common.
- **MUL** — The signal multiplies the base value. Quiet when the base is low, loud when it's high. Like ring modulation.
- **SCALE** — Attenuates the base value based on the signal. At zero signal you get full base value; at full signal the base is scaled down. Useful for "duck" effects.

All outputs are clamped to the parameter's valid range automatically.

---

## Shortcuts & Power-User Tips

### How values are shown

Parameters, LFO and sequencer fields, and macro knobs whose range is 0 to 1 (or -1 to 1) display as **0 to 100** (or **-100 to 100**), with a decimal only when the value needs one (`37`, `37.4`). Type either form. Angles stay in degrees, and parameters with their own units (counts, Hz, seconds, BPM) keep them. This is display only: presets, MIDI and OSC still use the underlying 0 to 1 values.

### Stepped parameters

Some parameters are really a list of choices (a mode, a palette, a segment count). Their knobs show a **tick mark for each choice** (none when there are more than 16), and the value always lands exactly on a choice: a knob, LFO, audio source, macro, MIDI or OSC sweep passes through the choices instead of between them. In an FX row's focus mode the knob shows the choice's name when it has one (for example a 3D mode), otherwise its number. Hover a stepped value for the number of choices. In the **VAL** panel a stepped parameter with up to 16 choices gets a drop-down list of them (for example the 3D mode), and its live and starting values read as the choice name.

### Adjusting values without clicking

Hover over any slider or number and scroll the mouse wheel:

- Scroll — fine step
- `Shift` + scroll — medium step
- `Ctrl+Shift` + scroll — coarse step

Middle-click any slider to reset to factory default.

### Edit shortcuts

These act on the selected cell in Edit (see [Macros & the Rack](macros_and_rack.md) for which
Edit receives them when several are open).

| Action                      | Shortcut                                |
| --------------------------- | --------------------------------------- |
| Save active preset          | `Ctrl+S`                                |
| Save preset as...           | `Shift+Ctrl+S`                          |
| Undo                        | `Ctrl+Z`                                |
| Copy cell                   | `Ctrl+C` (with a CV cell selected)      |
| Paste cell                  | `Ctrl+V` (onto another cell)            |
| Copy full parameter row     | `Ctrl+C` (with the VALUE cell selected) |
| Clear / reset selected cell | `Delete` or `Backspace`                 |
| Toggle cell mute            | Middle-click the modulation cell        |
| Toggle row mute (all modulators) | Right-click or middle-click the VAL cell |

**Muted cells** still show the live oscilloscope but don't affect the parameter — useful for previewing what a connection would do without committing to it.

**Toggle all modulators:** Right-clicking or middle-clicking the **VAL** cell toggles mute for all active modulators assigned to that parameter. If the parameter has no modulators, middle-clicking the VAL cell resets the base value to default.

**Copying cells:** Copy an LFO, audio, or MIDI cell and paste it onto any compatible cell — the modulator follows automatically. Copy a full parameter row (from the VALUE cell) and paste it onto another parameter to clone all settings, rescaled to the new parameter's range.

**Right-click** any parameter row label or kebab button for a context menu with randomize, copy, paste, reset, mute/unmute all modulators, and note-editing options.

See **Preferences → Keyboard Shortcuts** for a full grouped list of all shortcuts in the app.

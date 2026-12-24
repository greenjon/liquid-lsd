# Midi Fighter Twister

The Twister's 16 knobs are the 16 knobs on screen. Plug it in and the app recognises it, with nothing to learn or map. This page shows what every knob and button does in each view.

**On this page:** [getting around](#twister-map) · [Perform](#twister-layout) · [focusing an effect](#twister-focus) · [browsing](#twister-browse) · [Library](#twister-library) · [Chain view](#twister-chain) · [setup](#twister-setup) · [walkthrough](#twister-walkthrough) · [lights](#twister-lights) · [troubleshooting](#twister-troubleshooting)

**To print:** the [cheat sheet (PDF)](images/twister/twister-cheat-sheet.pdf) has all the views on one A4 sheet, two sides. Click any diagram here to see it full size.

First time with this Twister? Do the [one-time setup](#twister-setup) first.

<a id="twister-gestures"></a>
## The basics

[![The Twister's 16 knobs, numbered from the top left, and the names of its six side buttons](images/twister/device.svg)](images/twister/device.svg)

Every knob is also a switch. **Shift** is the left-bottom side button; hold it while you tap a knob or press another side button.

| Gesture | What it usually does |
|---|---|
| **Turn** | changes the value. Fast turns speed up to 4×; slow turns stay exact |
| **Hold + turn** | fine adjustment, 10× slower |
| **Tap** | the main action: reset, bypass, load |
| **Shift + tap** | the second action: focus, Chain view, queue |

"The row you touched" means the row of the last knob you turned or tapped. **Browse**, **Edit**, **Pair view** and **Link All** all act on it.

<a id="twister-map"></a>
## Getting around

[![Right-middle opens the Library, right-bottom browses, Shift and tap on a source knob opens Chain view, Shift and left-top opens Edit; left-top goes back](images/twister/map.svg)](images/twister/map.svg)

<a id="twister-side-buttons"></a>
Two side buttons do the same thing in every view: **left-middle** turns **Link All** on or off for the FX chain of the row you touched (with Shift, it taps the tempo), and **left-bottom** is Shift.

<a id="twister-layout"></a>
## Perform

[![Pages A/B and BG/PV: source rows on knobs 1-4 and 9-12, FX rows on knobs 5-8 and 13-16](images/twister/perform.svg)](images/twister/perform.svg)

[![Page MIXER: transitions on knobs 1-4, Master FX on 5-8, levels on 9-12, clock on 13](images/twister/mixer.svg)](images/twister/mixer.svg)

**Right-top** steps through the three pages. Clicking a page's tab on screen moves the knobs too.

| Page | Knobs 1-4 | Knobs 5-8 | Knobs 9-12 | Knobs 13-16 |
|---|---|---|---|---|
| **A/B** | Deck A source | Deck A FX | Deck B source | Deck B FX |
| **BG/PV** | Deck BG source | Deck BG FX | Deck PV source | Deck PV FX |
| **MIXER** | Transitions | Master FX | Deck and master levels | Clock (knob 13) |

- **Tapping the Super Knob does nothing,** so a stray tap never moves every linked slot.
- **A white LED** means you took that knob from Rand. Tap it to hand it back; see [Taking a knob from Rand](performance_controls.md#rand-hold).
- **In Edit,** knobs 1-8 play the two rows shown above the editor. The rest of Edit is for the mouse. **Left-top** closes it, and **right-bottom** opens the Pair view for the row you touched.
- **Pair view** (**Shift + right-bottom**) shows only the touched deck's source and FX rows, with the browser below them. It works as in [Browsing](#twister-browse). The Master pair is Transitions and Master FX.
- **Your own mappings win.** If you have learned a mapping on one of the Twister's knobs, it runs instead of what is shown here.
- To put other rows on a page, see [Perform Pages](performance_controls.md#perform-pages).

<a id="twister-focus"></a>
### Focusing an effect

[![Shift and tap on a slot knob spreads that effect's Metaknob and three parameters over the row](images/twister/fx-focus.svg)](images/twister/fx-focus.svg)

**Shift + tap** knob 5 to leave focus; **left-top** does it too.

<a id="twister-browse"></a>
## Browsing for one slot

[![Knobs 1-8 play the first two rows on screen, 9-13 send to a deck or Master, 16 is the cursor](images/twister/browse.svg)](images/twister/browse.svg)

1. **Touch** a knob in the row you want to fill. On an FX row, touch a slot's knob for that slot, or the Super Knob for a whole chain.
2. Press **right-bottom**, turn **knob 16** to an item and tap to load it.
3. Keep playing with knobs 1-8, load something else, or press **left-top** to stop.

Good to know:

- **Nothing happens on right-bottom?** You haven't touched a knob since the app started. Turn one first.
- **Send and go there.** Tapping knob 9-13 loads the highlighted item on that deck and moves you to it. **Shift + tap** only moves you. A knob glows when the highlighted item can go there.
- **Touching a knob in the other live row** changes what you are browsing for. The tab stays where it is unless the target changes.
- **If the row isn't on the current page,** the Pair view opens instead, with that deck's two rows on knobs 1-8.

<a id="twister-library"></a>
## Library

[![Knobs 1-8 play the deck last sent to, 9-13 send, 14 and 15 are the queues, 16 is the cursor](images/twister/library.svg)](images/twister/library.svg)

**Loading and sending**

- **Tap knob 16** to load: a source goes to the deck that isn't showing, a BG queue item to Deck BG, a transition to the mixer. On the FX tab it goes to the live deck.
- **Tap knob 9-13** to choose the deck yourself. You stay in the Library with your place kept, so you can send again straight away. Ctrl+Z undoes a send.
- **A chain** replaces all three slots. **A single effect** goes into the first empty slot, or the last one if all are full.
- **Unsaved changes?** The app asks before it replaces them; see [below](#twister-unsaved).
- **Auto-preview** (**Shift + tap knob 12**): Deck PV loads whatever the cursor rests on for 0.4 s, on the Sources and FX tabs, and knob 12 blinks. It stops when you leave the Library and pauses while PV has unsaved changes. Effects preview on whatever PV is playing, so send it a source first.

**Queues (knobs 14 and 15)**

- They work while the queues are showing under the browser, and go dark when you hide them.
- Each tab has its own: A/B and BG on Sources, A/B FX and BG FX on FX. On Transitions, knob 14 is the transition queue and knob 15 is not used.
- **To queue at a chosen place,** turn knob 14 or 15 to a row, then **Shift + tap knob 16**: the item goes in after that row. With the playing row highlighted, it plays next. If you haven't touched a queue knob, it goes to the end of the main queue.
- **Removing** an item can be undone with Ctrl+Z.

**Panes:** the cursor starts in the list. **Right-bottom** moves it on to the queues, then to the folder tree. In the tree, tap to open the highlighted folder or playlist.

<a id="twister-chain"></a>
## Chain view

Chain view puts one deck's three effects under your hands at once. **Shift + tap** any of the deck's source knobs to open it, or a Transitions knob for Master FX.

[![Chain view while playing: one FX slot per row on knobs 1-12 and the deck's source on 13-16](images/twister/chain-play.svg)](images/twister/chain-play.svg)

Press **right-bottom** to load effects. Only the bottom row changes, so you can compare a new effect with the other two while you browse.

[![Chain view while loading: knobs 13-15 load the highlighted effect into slots 1-3, knob 16 is the cursor](images/twister/chain-load.svg)](images/twister/chain-load.svg)

- Knobs 13-15 glow while the highlighted item can go in a slot. Ctrl+Z undoes a load.
- **Right-top** steps through A, B, BG, PV and Master, and keeps you in Chain view.
- On the Master chain, the bottom row is Transitions.

<a id="twister-unsaved"></a>
## When the app asks about unsaved changes

The question takes over the controller until you answer it.

| Answer | Side button | Knob 16 |
|---|---|---|
| **Cancel** | left-top | |
| **Save** | right-middle | tap |
| **Discard** | right-bottom | Shift + tap |

<a id="twister-setup"></a>
## One-time setup

Do this once, in DJ TechTools' **Midi Fighter Utility**. The app ships a ready-made settings file for it, `midi-fighter-twister.mfs`:

1. In **Preferences → MIDI Controls → Controller Profiles**, press **Save Utility Settings...** on the Midi Fighter Twister profile and pick a folder (the app remembers it for next time). **Open Folder** then shows the saved file.
2. In the Utility, load that file, then send the settings to the Twister.
3. That is all. The file sets **every encoder on all four banks** to `Relative (ENC 3FH/41H)` (binary offset: clockwise sends 65, counter-clockwise 63; relative mode has no end stops, so a knob never gets stuck at 0 or 127), **every knob switch and all six side buttons** to `CC Hold`, and **every LED black** in both its on and off state, so a knob the app is not using stays dark instead of showing the factory blue.

Then start Liquid LSD with the Twister plugged in and check **Preferences → MIDI Controls** → *Controller Profiles*: the Twister profile should be listed with your device. The log reports `Controller feedback on for ...` when the output port is opened; if it says `No MIDI output port found`, the app can read the Twister but cannot light it. While the app runs it overrides the ring and LED colours set in the Utility.

**Don't set the side buttons to Previous/Next Bank in the Utility.** The app switches the banks itself and tells the Twister, so the screen and the hardware agree. The side buttons send six CC numbers per bank and would misfire on any other setting.

If you set the Twister up by hand instead, use those same settings in the Utility.

To use the factory absolute mode instead, copy the profile to `library/controllers/` and set `"mode": "ABSOLUTE"` on the `knob` input (the app then tracks each change, and a knob can hit the end of its 0-127 range).

<a id="twister-walkthrough"></a>
## Walkthrough: load an effect onto Deck A

1. **Go to bank 1** (A/B). Deck A's FX row is knobs 5-8 (the second row of the grid): knob 5 is the chain's Super Knob, knobs 6-8 are slots 1-3.
2. **Touch the slot you want.** Give knob 6 (slot 1) a small turn. Browse opens for the *last knob you touched*, so this step chooses the target. Don't tap it: a tap bypasses the slot.
3. **Press the right-bottom side button.** The Library below now applies to that slot (its name shows on the Library's tab line) and lists stock filters, favourites and saved effects. Nothing else on screen moves.
4. **Browse.** Turn **knob 16** (the last knob of the grid, bottom right) to move the highlight. Nothing is applied while you move. **Right-bottom** moves between the folder tree and the list; **right-middle** steps the tab.
5. **Tap knob 16** to apply the highlighted effect to the slot. The item currently loaded is tinted in the list.
6. **Stop browsing** with **left-top**. The effect is now in slot 1; turn knob 6 for its Metaknob and knob 5 for the Super Knob (knobs 1-8 stay live the whole time).
7. **Tune it.** Hold **Shift** and tap knob 6 to focus the slot: its parameters spread over knobs 6-8 and knob 5 becomes the Metaknob. **Shift + tap knob 5** leaves focus.

Variations:

- **Replace** an effect: repeat steps 2-5 on the same slot. **Clear** a slot: while browsing, **Shift + right-bottom**.
- **Load a saved chain** into all three slots: touch **knob 5** (the Super Knob) before step 3. The list then shows your saved chains, and **Shift + right-bottom** clears the whole chain.
- **Change Deck A's source** instead: touch any knob in the source row (knobs 1-4) and press right-bottom for the source list. While browsing, touching a knob of the other row (knobs 1-8) moves the target to it.
- **Switching decks:** while browsing, **Shift + tap** knob 9-12 (A, B, BG, PV) or 13 (Master) moves the target to that deck. Or stop with **left-top**, touch a knob on the other deck (switching Twister banks if needed), and press **right-bottom** again.
- **Master FX or a transition:** use bank 3 and touch a knob in Transitions (knobs 1-4) or Master FX (knobs 5-8).
- If nothing happens when you press right-bottom, you haven't touched a knob since the app started: turn one first.
- To pick from the **Library** instead, see [Library](#twister-library).

<a id="twister-lights"></a>
## Rings and LEDs

The Twister mirrors the screen. Each encoder's ring shows its knob's value, and its LED takes the colour of the row it controls. A knob with nothing to control goes dark: an empty or bypassed FX slot, or a blank position on a focused effect's parameter page (its ring still shows the value).

- **White** means you hold that knob against Rand; blinking white means it is about to rejoin (see [Taking a knob from Rand](performance_controls.md#rand-hold)).
- LEDs can't show greys, so on the MIXER page the Master row is red (the screen keeps its greys) and Transitions stay cyan.
- **The clock knob** (knob 13, the first knob of the Clock row on the MIXER page) is the beat light: its LED sits dim plum and flashes light plum on every beat and orange on beat 1 of the bar, and its ring shows the tempo across the beat tracker's BPM search range (Preferences → Tempo & Sync). **Push it to tap tempo** (the same as the TAP button); turning it does nothing. On the stock firmware the ring brightness pulses instead of the colour. While a Library or picker is browsing, the knob does its browse job instead.
- On pages with a pinned FX row (A/B, BG/PV, MIXER) the FX row's LED is a shifted hue of its source row's, so the four LEDs of a bank differ.
- **Waiting for pickup** (Super Knob response set to Pickup): a linked FX slot the Super Knob hasn't reached yet blinks its LED amber and dark twice a second, on both firmwares, until the Super Knob gets there. Its ring keeps showing the Metaknob; on the stock firmware the ring is also dimmed (native mode can't dim rings). In Relative mode slots never wait, so nothing blinks.
- **While browsing and in the Library,** knob 16's ring shows the cursor's place in its list. Knobs 14 and 15 do the same for their queues, and fill for a moment when items arrive.
- **A knob that can receive the highlighted item** shows a full ring at half brightness in the deck's colour. Set the encoders' indicator to **Bar** in the Utility for this; a **Dot** ring lights a single LED.

<a id="twister-troubleshooting"></a>
## Troubleshooting

- **Nothing responds:** check *Enable MIDI Subsystem* in Preferences → MIDI Controls, and that the log shows the `matches MIDI device` line. Watch the Live MIDI Monitor to confirm the Twister's messages arrive.
- **Knobs jump to the ends or stick:** the encoders are not in `Relative (ENC 3FH/41H)` mode on every bank (see setup).
- **Wrong page, or rings and LEDs from the wrong bank, or a side button doing the wrong thing:** all six side buttons must be `CC Hold` (save and load the settings file, see setup); on the factory Previous/Next Bank setting the side buttons send different CC numbers.
- **Unused knobs glow blue:** the LEDs' off colour in the Utility is not black. Save and load the settings file (see setup), or set every knob's on and off colours to black on all four banks.
- **No lights at all:** the log says `No MIDI output port found`. Reconnect the device, or close other software holding the Twister's port.
- **Rings lag or drop:** the app writes lights to the showing bank a few messages at a time (the Twister drops bursts), rewrites the whole bank just after you switch to it, and re-sends it shortly after you stop turning, because the Twister redraws its own stored colours after bank changes. If rings still lag, raise `output.minIntervalMs` (default 2) in a copy of the profile.
- **See exactly what is sent:** set `"trace": true` in the profile's `output` section (or start the app with `LSD_MIDI_TRACE=1`). Every message sent to the device, every bank change and every encoder message is then logged.
- **A Twister knob drives something else, or the browse cursor won't move:** a learned mapping on that knob's channel/CC wins over the controller profile in the Perform view (while browsing, the profile wins). Clear the learned binding in the Learned Mappings list.
- **The Twister profile isn't in the Learned Mappings bar:** that bar holds your learned mappings. The controller profile is chosen automatically from the device name and is listed under *Controller Profiles* in MIDI Controls.

<a id="twister-xt"></a>
## Optional: XT firmware and native mode

If you have flashed your Twister with the custom **XT firmware** (the `nativeMode` build from the Midi Fighter Twister Open Source project; flashing is done with DJ TechTools' tools and is entirely your choice), Liquid LSD can drive it in **native mode**:

- Each ring follows its parameter: a bar, a bar with a centre detent for -100..100 parameters, and a dot for endless and stepped parameters. The style changes live as you change pages, effects and sources.
- The switch LEDs show the exact row colour.
- There are no hardware banks. **Right-top** steps through the Perform pages (**Shift + right-top** goes back); the other side buttons work as before. No Utility settings file is needed.
- The send knobs (9-13) in the Library and while browsing a slot leave the ring off and show the target in the switch LED colour, because native mode has no half-brightness.

To use it: open **Preferences → MIDI Controls → Controller Profiles**, and in **Use profile** under the Twister choose *Midi Fighter Twister (XT firmware, native mode)*. Choose the stock profile again to go back. Both profiles fit the same device name, so the app never switches by itself, and a Twister on the stock firmware must keep using the stock profile.

When the app quits, unplugs the Twister or you change the profile, the app turns the switch LEDs black and returns the device to normal. If the app crashes the Twister stays in native mode until you unplug and replug it.

<a id="twister-own-profiles"></a>
## Your own profiles

Profiles are JSON files: built-ins ship inside the app, and yours go in `library/controllers/*.json`. A file with the same `id` as a built-in replaces it, so copy a built-in's JSON and edit it. A file with a mistake is skipped; the reason is logged and shown in the **Controller Profiles** section of Preferences > MIDI Controls. That section lists each profile and the device using it, and has **Copy to User File** (for built-ins), **Delete User File** (reverts to the built-in) and **Reload Profiles** (after you edit a file by hand).

Each user profile also has a **Mappings** list:

- Click a command to choose another (the list is filterable and dimmed where the command can't be driven by that input).
- Use the trash button to remove a mapping, or add one with the row at the bottom (modifier, input, command). Invalid edits are not saved; the problems are listed.
- To map by touch, choose a command and a modifier in the add row, press **Learn** and move the control on the device. A control the profile doesn't know becomes a new input. Modifier and bank buttons can't be learned.
- Only global mappings can be edited there; per-bank mappings are still edited in the JSON.

See `docs/developer/unified_control_mapping.md` for the format.

Some commands have no button in the built-in profile. Map them in your own if you want them:

- **FX queues:** `fx.queue_next/prev` and `fx.bg_queue_next/prev`.
- **[Sets and Styles](presets_and_library.md#sets-and-styles):** `show.set_next/prev` and `show.style_next/prev`, or use **MIDI Learn** in the Set and Style menus.

Which page each bank shows is the profile's `banks.pages`.

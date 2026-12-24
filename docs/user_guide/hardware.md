# Hardware Control

Liquid LSD can be played from a hardware controller, a tablet or a phone. There are three ways in; pick the one that matches what you own, and mix them freely.

| You have | Use | Setup |
|---|---|---|
| A **DJ TechTools Midi Fighter Twister** | The built-in Twister profile | Plug it in. Optional one-time settings file for the Midi Fighter Utility |
| **Any other MIDI controller** (knobs, faders, pads, keyboard) | MIDI Learn | Enable MIDI, right-click a control, move a knob |
| **TouchOSC** or another OSC app on a phone or tablet | OSC Learn | Enable the OSC server, point the app at your computer |

MIDI and OSC are both **off by default**. Turn them on in **Preferences** (`Ctrl+P`) under **MIDI Controls** and **OSC Controls**. Each tab has a live monitor that shows every incoming message, which is the quickest way to check that a device is talking to the app.

## The Midi Fighter Twister

The Twister is the controller the app is built around. Its 16 knobs are the 16 knobs on screen, and its side buttons open the Library and load sources and effects, so you can play a whole set without the mouse.

[![What each Twister knob and button does on the main page](images/twister/perform.svg)](twister.md)

**[Midi Fighter Twister](twister.md)** has a diagram like this for every view, the [one-time setup](twister.md#twister-setup), a [first walkthrough](twister.md#twister-walkthrough) and a [cheat sheet to print](images/twister/twister-cheat-sheet.pdf).

## Other MIDI controllers

1. Connect the controller and enable **Preferences → MIDI Controls → Enable MIDI Subsystem**. New devices are picked up without restarting.
2. **Right-click** the on-screen knob, slider or button you want to control. Choose **MIDI Learn**. It pulses while it waits.
3. Move a knob or fader, or press a pad, on the controller. The two are now linked.
4. Right-click again to cancel, or choose **Clear MIDI Mapping** to remove a link.

The app recognises what the control is (a continuous knob, a button, an endless encoder, pitch bend). Min and max, invert, smoothing and **soft takeover** (so a knob does not make a value jump after a preset change) are set per mapping in the MIDI tab. Mappings live in a **profile** you can save and switch, so a home setup and a gig setup can differ.

Buttons learn the same way: right-click A, B, AUTO or TAP, then press a pad. In Edit, any slider can be learned. Details: [MIDI Hardware & Control Mappings](performance_controls.md#midi-hardware-control-mappings).

## OSC and TouchOSC

1. Enable **Preferences → OSC Controls → Enable OSC Server**. It listens on UDP port `8000` and sends feedback on `9000`; both can be changed.
2. In your app, set the target to this computer's IP address and the same ports.
3. Right-click a control in Liquid LSD, choose **OSC Learn**, then move a control in the app.

Macro knobs also answer `/macro/<bank>/knob/1` to `/8` with no mapping, and report their values back so a tablet layout stays in sync. OSC mappings are saved in profiles, one per app or layout. Details: [OSC / TouchOSC Control Surfaces](performance_controls.md#osc-touchosc-control-surfaces).

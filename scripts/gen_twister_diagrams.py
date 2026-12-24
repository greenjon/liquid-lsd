#!/usr/bin/env python3
"""Draws the Midi Fighter Twister diagrams of the user guide, one SVG per view.

Usage: scripts/gen_twister_diagrams.py         writes docs/user_guide/images/twister/<view>.svg
       scripts/gen_twister_diagrams.py --pdf   also the printable cheat sheet (needs inkscape and pdfunite)

Edit a view's label table in VIEWS below when a control changes, then run this again. The labels describe
NavigationSurface.kt (side buttons, browsing), QueueKnobs.kt (knobs 14-15) and PerformSurface.kt (knob gestures).
"""
import colorsys
import math
import subprocess
import sys
import tempfile
from html import escape
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "docs/user_guide/images/twister"

# PerformanceUiContext.kt / TangoPalette.kt
A, B, BG, PV = "#F57900", "#3465A4", "#73D216", "#75507B"
MASTER, TRANS, CLOCK = "#CC0000", "#06AFDF", "#AD7FA8"
QUEUE_MAIN, QUEUE_BG = "#66FFCC", "#E659A6"
CURSOR, UNUSED = "cursor", "unused"  # drawn in the theme's own colours

DARK = dict(strong="#FFFFFF", text="#F2F2F2", muted="#B4BAC0", shift="#FFE066", card="#15181B", body="#23282D", panel="#2D3339",
            edge="#4A525A", face="#0E1012", cursor="#FFFFFF", unused="#4A525A", shift_name="yellow")
# For the printed cheat sheet: little ink, and Shift in a brown that survives a grey printer.
LIGHT = dict(strong="#000000", text="#1A1A1A", muted="#50565C", shift="#9A4B00", card="#FFFFFF", body="#FFFFFF", panel="#F1F3F5",
             edge="#8A9198", face="#FFFFFF", cursor="#000000", unused="#C4C9CE", shift_name="brown")
T = DARK

W, BODY_X, BODY_W, TOP = 960, 190, 580, 84
PAD = 12  # keeps the panels clear of the side buttons
CELL = (BODY_W - 2 * PAD) / 4
KNOB_R = 23
FONT = "Roboto, 'Segoe UI', 'Helvetica Neue', Arial, sans-serif"


def fx_hue(color, degrees=30):
    """The LED hue of an FX row beside its source row (PerformPages.ledColor)."""
    r, g, b = (int(color[i:i + 2], 16) / 255 for i in (1, 3, 5))
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    return "#" + "".join(f"{round(c * 255):02X}" for c in colorsys.hsv_to_rgb((h + degrees / 360) % 1, s, v))


# A view is title, subtitle, side buttons and rows. Rows come in three kinds:
#   (height, [4 x (colour, title, [(gesture, what it does)])])   four knobs with a job each
#   (height, colour, title, [(gesture, what it does)])           four knobs that share one job
#   (height, "text")                                             a caption between rows
# Side buttons run top to bottom as (what it does, what it does with Shift or None[, note]).
LINK, SHIFT_BUTTON = ("Link All on / off", "tap tempo"), ("SHIFT (hold)", None)
PAGE = ("Next page", "previous page")
LIBRARY = ("Open Library", "Library, FX tab")
FINE, REORDER = "fine adjustment", "turn while pressed"


def fx_row(color):
    slot = [("tap", "bypass"), ("shift+tap", "focus")]
    return (150, [(color, "Super Knob", [("turn", "all linked slots"), ("shift+tap", "Link All")])] +
            [(color, f"FX slot {n}", [("turn", "Metaknob")] + slot) for n in (1, 2, 3)])


def slot_row(color, n):
    parameter = [("turn", ""), ("tap", "default"), ("shift+tap", "more")]
    return (134, [(color, f"Slot {n} Metaknob", [("turn", ""), ("tap", "bypass")])] +
            [(color, f"Parameter {i}", parameter) for i in (1, 2, 3)])


def deck_page(first, second, a, b):
    source = [("tap", "centre"), ("shift+tap", "Chain view")]
    return [(104, a, f"Deck {first} SOURCE", source), fx_row(fx_hue(a)), (104, b, f"Deck {second} SOURCE", source), fx_row(fx_hue(b))]


PERFORM_SIDES = {
    "left": [("Back (Esc)", "Edit on / off"), LINK, SHIFT_BUTTON],
    "right": [PAGE, LIBRARY, ("Browse", "Pair view", "for the row you touched")],
}
CHAIN_SLOTS = [slot_row(fx_hue(A, degrees), n) for n, degrees in ((1, 20), (2, 30), (3, 40))]

VIEWS = {
    "device": {
        "title": "Names used in this guide",
        "subtitle": "Knobs count from the top left. Side buttons are named by where they are.",
        "legend": None,
        "left": [("left-top", None), ("left-middle", None), ("SHIFT", None, "left-bottom")],
        "right": [("right-top", None), ("right-middle", None), ("right-bottom", None)],
        "rows": [(104, UNUSED, f"Row {r}", [("", f"knobs {4 * r - 3}-{4 * r}")]) for r in (1, 2, 3, 4)],
    },
    "perform": {
        "title": "Perform: pages A/B and BG/PV",
        "subtitle": "The 16 knobs are the 16 knobs on screen. BG/PV is the same with Deck BG on top and Deck PV below.",
        "legend": FINE, **PERFORM_SIDES,
        "rows": deck_page("A", "B", A, B),
    },
    "mixer": {
        "title": "Perform: page MIXER",
        "subtitle": "Transitions, Master FX, the deck levels and the clock.",
        "legend": FINE, **PERFORM_SIDES,
        "rows": [
            (134, [(TRANS, title, [("turn", ""), ("tap", "centre"), ("shift+tap", "Chain")])
                   for title in ("Crossfader", "Slider 1", "Slider 2", "Slider 3")]),
            fx_row(fx_hue(MASTER, -30)),
            (118, [(MASTER, title, [("turn", ""), ("tap", "50%")]) for title in ("Level A", "Level B", "Level BG", "Master level")]),
            (118, [(CLOCK, "Clock", [("tap", "on the beat")])] + [(UNUSED, "", [])] * 3),
        ],
        "note": "Sliders 1-3 belong to the current transition. Chain = Chain view for Master FX. Tapping the clock sets the tempo.",
    },
    "fx-focus": {
        "title": "Focusing an FX slot",
        "subtitle": "Focus gives one effect the whole row. Shown on Deck A's FX row; it works the same on every FX row.",
        "legend": FINE, "first": 5,
        "rows": [
            (30, "The FX row"),
            fx_row(fx_hue(A)),
            (30, "The same four knobs after shift+tap on knob 6 (slot 1)"),
            (134, [(fx_hue(A), "Slot 1 Metaknob", [("turn", ""), ("tap", "bypass"), ("shift+tap", "leave")])] + slot_row(fx_hue(A), 1)[1][1:]),
        ],
        "note": "more = the effect's next three parameters.",
    },
    "browse": {
        "title": "Browsing for one slot",
        "subtitle": "Touch a knob in the row you want to fill, then press right-bottom. Nothing loads until you tap.",
        "legend": FINE,
        "left": [("Stop browsing", None), LINK, SHIFT_BUTTON],
        "right": [("Next page", "previous page", "and stop browsing*"), ("Next tab", "previous tab"),
                  ("Next pane", "clear slot or chain", "tree, list")],
        "rows": [
            (104, A, "Play the first row on screen", [("", "also picks what you browse for")]),
            (104, fx_hue(A), "Play the second row on screen", [("", "also picks what you browse for")]),
            (134, [(c, t, [("tap", "send"), ("shift+tap", "go there")]) for c, t in ((A, "Deck A"), (B, "Deck B"), (BG, "Deck BG"), (PV, "Deck PV"))]),
            (150, [
                (MASTER, "Master FX", [("tap", "send FX"), ("shift+tap", "go there")]),
                (UNUSED, "", []), (UNUSED, "", []),
                (CURSOR, "CURSOR", [("turn", "highlight"), ("tap", "load"), ("shift+tap", "queue it")]),
            ]),
        ],
        "note": "* In the Pair view, right-top goes to the next pair instead and you keep browsing.",
    },
    "library": {
        "title": "Library",
        "subtitle": "Open it with right-middle. Highlight an item with knob 16, then load it, send it or queue it.",
        "legend": REORDER,
        "left": [("Leave Library", "add to BG queue"), LINK, SHIFT_BUTTON],
        "right": [PAGE, ("Next tab", "previous tab"), ("Next pane", "previous pane", "tree, list, queues")],
        "rows": [
            (104, PV, "Play the SOURCE of the deck you last sent to", [("", "Deck PV until you send something")]),
            (104, fx_hue(PV), "Play the FX of the same deck", [("", "Super Knob, then slots 1-3")]),
            (134, [
                (A, "Deck A", [("tap", "send")]),
                (B, "Deck B", [("tap", "send")]),
                (BG, "Deck BG", [("tap", "send")]),
                (PV, "Deck PV", [("tap", "send"), ("shift+tap", "preview*")]),
            ]),
            (164, [
                (MASTER, "Master FX", [("tap", "send"), ("", "(FX tab only)")]),
                (QUEUE_MAIN, "Main queue", [("turn", "highlight"), ("hold+turn", "reorder"), ("tap", "use now"), ("shift+tap", "remove")]),
                (QUEUE_BG, "BG queue", [("turn", "highlight"), ("hold+turn", "reorder"), ("tap", "use now"), ("shift+tap", "remove")]),
                (CURSOR, "CURSOR", [("turn", "highlight"), ("tap", "load"), ("shift+tap", "queue it")]),
            ]),
        ],
        "note": "* Auto-preview: Deck PV loads whatever the cursor rests on. Shift+tap again to stop.",
    },
    "chain-play": {
        "title": "Chain view: playing",
        "subtitle": "One deck's three effects and its source. Shift+tap one of the deck's source knobs to get here.",
        "legend": FINE,
        "left": [("Leave Chain view", None), LINK, SHIFT_BUTTON],
        "right": [("Next deck", "previous deck"), LIBRARY, ("Start loading", None)],
        "rows": CHAIN_SLOTS + [(104, A, "Deck A SOURCE", [("tap", "centre"), ("shift+tap", "leave Chain view")])],
        "note": "more = the effect's next three parameters.",
    },
    "chain-load": {
        "title": "Chain view: loading",
        "subtitle": "Right-bottom swaps the bottom row for loading. The three effects above stay playable.",
        "legend": FINE,
        "left": [("Leave Chain view", None), LINK, SHIFT_BUTTON],
        "right": [("Next deck", "previous deck"), ("Next pane", "next tab", "tree, list"), ("Stop loading", "clear current slot")],
        "rows": CHAIN_SLOTS + [(150, [(fx_hue(A, d), f"Load slot {n}", [("tap", "load here")]) for n, d in ((1, 20), (2, 30), (3, 40))] +
                                [(CURSOR, "CURSOR", [("turn", "highlight"), ("tap", "load*"), ("shift+tap", "queue it")])])],
        "note": "* Into the current slot: the last one you loaded or touched. more = the effect's next three parameters.",
    },
}


def text(x, y, s, size=14, fill=None, anchor="middle", weight=400):
    return (f'<text x="{x:.1f}" y="{y:.1f}" font-size="{size}" fill="{fill or T["text"]}" text-anchor="{anchor}" '
            f'font-weight="{weight}">{escape(s)}</text>')


def gesture_spans(gestures, gap):
    """Tspans for one line of gestures: the gesture muted (Shift ones in the Shift colour), then what it does."""
    out = []
    for gesture, action in gestures:
        shift = gesture.startswith("shift")
        dx = f' dx="{gap}"' if gap else ""
        if gesture:
            out.append(f'<tspan{dx} fill="{T["shift" if shift else "muted"]}">{escape(gesture)}</tspan><tspan dx="4">{escape(action)}</tspan>')
        else:
            out.append(f'<tspan{dx} fill="{T["muted"]}">{escape(action)}</tspan>')
    return "".join(out)


def knob(cx, cy, number, color, turns):
    color = T.get(color, color)
    out = [f'<circle cx="{cx:.1f}" cy="{cy}" r="{KNOB_R}" fill="{T["face"]}" stroke="{color}" stroke-width="5"/>',
           text(cx, cy + 6, str(number), 17, T["strong"], weight=700)]
    if turns:  # a two-headed arc over the knob: this one is for turning
        r = KNOB_R + 9
        dx, dy = r * math.sin(math.radians(48)), r * math.cos(math.radians(48))
        out.append(f'<path d="M{cx - dx:.1f} {cy - dy:.1f}A{r} {r} 0 0 1 {cx + dx:.1f} {cy - dy:.1f}" fill="none" '
                   f'stroke="{T["muted"]}" stroke-width="2" marker-start="url(#m)" marker-end="url(#m)"/>')
    return out


def side(items, left, ys):
    out = []
    for (label, alt, *note), y in zip(items, ys):
        is_shift = label.startswith("SHIFT")
        color = T["shift"] if is_shift else T["text"]
        bx = BODY_X - 7 if left else BODY_X + BODY_W - 7
        out.append(f'<rect x="{bx}" y="{y - 24:.1f}" width="14" height="48" rx="5" fill="{T["shift"] if is_shift else T["muted"]}"/>')
        tip, tail = (BODY_X - 12, BODY_X - 38) if left else (BODY_X + BODY_W + 12, BODY_X + BODY_W + 38)
        out.append(f'<path d="M{tail} {y:.1f}H{tip}" stroke="{color}" stroke-width="2" marker-end="url(#{"s" if is_shift else "t"})"/>')
        tx, anchor = (tail - 6, "end") if left else (tail + 6, "start")
        single = alt is None and not note
        out.append(text(tx, y + (5 if single else -3), label, 15, color, anchor, 700))
        line = y + 16
        if alt:
            out.append(text(tx, line, "shift: " + alt, 13, T["shift"], anchor))
            line += 18
        if note:
            out.append(text(tx, line, note[0], 13, T["muted"], anchor))
    return out


def start_svg(title, total):
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {total}" font-family="{FONT}" role="img">',
           f'<title>Midi Fighter Twister: {escape(title)}</title>', "<defs>"]
    for name, color in (("m", T["muted"]), ("t", T["text"]), ("s", T["shift"])):
        out.append(f'<marker id="{name}" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" '
                   f'orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="{color}"/></marker>')
    return out + ["</defs>", f'<rect width="{W}" height="{total}" rx="14" fill="{T["card"]}"/>']


def draw(view):
    height = sum(r[0] for r in view["rows"])
    total = TOP + height + 24 + (46 if view["legend"] else 6) + (22 if "note" in view else 0)
    out = start_svg(view["title"], total)
    out += [text(W / 2, 34, view["title"], 24, T["strong"], weight=700), text(W / 2, 59, view["subtitle"], 14, T["muted"]),
            f'<rect x="{BODY_X}" y="{TOP}" width="{BODY_W}" height="{height + 12}" rx="16" fill="{T["body"]}" stroke="{T["edge"]}" stroke-width="2"/>']
    y, n = TOP + 6, view.get("first", 1)
    for row in view["rows"]:
        h = row[0]
        if isinstance(row[1], list):
            for c, (color, title, gestures) in enumerate(row[1]):
                x0 = BODY_X + PAD + CELL * c
                cx = x0 + CELL / 2
                out.append(f'<rect x="{x0 + 4:.1f}" y="{y + 4}" width="{CELL - 8:.1f}" height="{h - 8}" rx="10" fill="{T["panel"]}"/>')
                out += knob(cx, y + 42, n + c, color, any("turn" in g for g, _ in gestures))
                out.append(text(cx, y + 85, title or "not used", 15 if title else 13, T["strong" if title else "muted"], weight=700 if title else 400))
                # The arc already says "turn"; only spell it out when there is something to add.
                for i, gesture in enumerate(g for g in gestures if g != ("turn", "")):
                    out.append(f'<text x="{cx:.1f}" y="{y + 103 + i * 16}" font-size="13" text-anchor="middle" fill="{T["text"]}">'
                               f'{gesture_spans([gesture], 0)}</text>')
        elif len(row) == 2:
            out.append(text(W / 2, y + h - 9, row[1], 14, T["text"], weight=700))
            y += h
            n = view.get("first", 1)
            continue
        else:
            _, color, title, gestures = row
            out.append(f'<rect x="{BODY_X + PAD + 4}" y="{y + 4}" width="{BODY_W - 2 * PAD - 8}" height="{h - 8}" rx="10" fill="{T["panel"]}"/>')
            for c in range(4):
                out += knob(BODY_X + PAD + CELL * (c + .5), y + 42, n + c, color, color != UNUSED)
            out.append(f'<text x="{W / 2}" y="{y + 87}" font-size="13" text-anchor="middle" fill="{T["text"]}">'
                       f'<tspan font-size="14" font-weight="700">{escape(title)}</tspan>{gesture_spans(gestures, 12)}</text>')
        y, n = y + h, n + 4
    if "left" in view:
        ys = [TOP + (height + 12) * f for f in (.2, .5, .8)]
        out += side(view["left"], True, ys) + side(view["right"], False, ys)
    if "note" in view:
        out.append(text(W / 2, total - 42, view["note"], 13))
    if view["legend"]:
        out.append(text(W / 2, total - 20, f"tap = press and release   \u2022   hold+turn = {view['legend']}   \u2022   "
                        f"{T['shift_name']} = while holding Shift (left-bottom)", 13, T["muted"]))
    return "\n".join(out + ["</svg>"]) + "\n"


def draw_map():
    """Which control takes you from Perform to each view, and back."""
    total = 560
    out = start_svg("getting around", total)
    out += [text(W / 2, 34, "Getting around", 24, T["strong"], weight=700),
            text(W / 2, 59, "Left-top always takes you back.", 14, T["muted"])]

    def box(x, y, w, title, lines, color):
        out.append(f'<rect x="{x}" y="{y}" width="{w}" height="84" rx="12" fill="{T["panel"]}" stroke="{color}" stroke-width="3"/>')
        out.append(text(x + w / 2, y + 32, title, 18, T["strong"], weight=700))
        out.extend(text(x + w / 2, y + 53 + 17 * i, line, 13, T["muted"]) for i, line in enumerate(lines))

    box(40, 268, 210, "PERFORM", ["play the page on screen"], A)
    rows = [("Library", ["load, send or queue anything"], QUEUE_MAIN, "right-middle", False),
            ("Browsing", ["fill the row you touched"], CURSOR, "right-bottom", False),
            ("Chain view", ["one deck, all three effects"], TRANS, "shift + tap a source knob", True),
            ("Edit", ["all parameters, by mouse"], CLOCK, "shift + left-top", True)]
    for i, (title, lines, color, how, shift) in enumerate(rows):
        y = 92 + i * 112
        box(500, y, 230, title, lines, T.get(color, color))
        mid = y + 42
        out.append(f'<path d="M250 310H285V{mid}H494" fill="none" stroke="{T["shift" if shift else "text"]}" stroke-width="2" '
                   f'stroke-linejoin="round" marker-end="url(#{"s" if shift else "t"})"/>')
        out.append(text(390, mid - 9, how, 14, T["shift" if shift else "text"], weight=700))
    y = 92 + 2 * 112
    out.append(f'<rect x="790" y="{y}" width="140" height="84" rx="12" fill="{T["panel"]}" stroke="{TRANS}" stroke-width="3"/>')
    out += [text(860, y + 32, "Loading", 18, T["strong"], weight=700), text(860, y + 53, "swap effects", 13, T["muted"]),
            f'<path d="M734 {y + 42}H786" stroke="{T["text"]}" stroke-width="2" marker-start="url(#t)" marker-end="url(#t)"/>',
            text(860, y - 10, "right-bottom", 14, T["text"], weight=700),
            text(W / 2, total - 20, f"{T['shift_name']} = while holding Shift (left-bottom)", 13, T["muted"])]
    return "\n".join(out + ["</svg>"]) + "\n"


def render(name):
    return draw_map() if name == "map" else draw(VIEWS[name])


# The printed sheet's two sides, four diagrams each.
SHEET = (("perform", "mixer", "browse", "library"), ("chain-play", "chain-load", "fx-focus", "map"))


def write_pdf(path):
    """A4 landscape, two pages, in the light theme."""
    global T
    T = LIGHT
    with tempfile.TemporaryDirectory() as tmp:
        pages = []
        for i, names in enumerate(SHEET):
            cells = []
            for j, name in enumerate(names):
                # Marker ids are the same in every diagram and so are their definitions, so nesting them is safe.
                svg = render(name).replace("<svg ", f'<svg x="{6 + (j % 2) * 144}" y="{5 + (j // 2) * 101}" width="141" height="98" ', 1)
                cells.append(svg)
            page = Path(tmp) / f"{i}.svg"
            page.write_text('<svg xmlns="http://www.w3.org/2000/svg" width="297mm" height="210mm" viewBox="0 0 297 210">' + "".join(cells) + "</svg>",
                            encoding="utf-8")
            pages.append(page.with_suffix(".pdf"))
            subprocess.run(["inkscape", str(page), "-o", str(pages[-1])], check=True)
        subprocess.run(["pdfunite", *map(str, pages), str(path)], check=True)
    T = DARK


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for view_name in (*VIEWS, "map"):
        (OUT / f"{view_name}.svg").write_text(render(view_name), encoding="utf-8")
    if "--pdf" in sys.argv[1:]:
        write_pdf(OUT / "twister-cheat-sheet.pdf")
    print(f"Wrote {OUT}")

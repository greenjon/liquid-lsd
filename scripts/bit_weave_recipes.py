#!/usr/bin/env python3
"""
bit_weave_recipes.py - builds the curated recipe table of the Bit Weave source.

A recipe is (op, A, B, K, M): v = op(x*A, y*B) on uint32 cell coordinates, level t = ((v*K) mod M) / M.
This enumerates every combination, renders each at three zooms around the shader's origin (4096), scores it
and keeps the 64 best that do not look alike. Then it sorts them so neighbours are related (same op, nearby
modulus): the stock default walks to a nearby index, so a walk stays in one family.

    python3 scripts/bit_weave_recipes.py            # rewrites the table in both bit_weave.fs copies
    python3 scripts/bit_weave_recipes.py --sheet x.png   # also a contact sheet

The arithmetic here is the shader's: change one and you must change the other.
"""
import argparse
import re
import zlib
from pathlib import Path

import numpy as np

ROOT = Path(__file__).resolve().parent.parent
SHADERS = [ROOT / "library/sources/bit_weave/bit_weave.fs",
           ROOT / "src/main/resources/default_sources/bit_weave/bit_weave.fs"]
ORIGIN = 4096
COUNT = 64
SHARES = [27, 15, 8, 0, 14]  # recipes per op, in OPS order; sums to COUNT (mul tables all read as noise)
OPS = ["xor", "or", "and", "mul", "sumdiff"]
MULTS = [1, 2, 3, 5]
KS = [1, 2, 3, 5, 7]
MODS = [3, 5, 6, 7, 9, 10, 11, 12, 13, 15, 17, 19, 23, 29, 31, 37]
U32 = np.uint64(0xFFFFFFFF)


def levels(op, a_mul, b_mul, k, m, size, off=0):
    c = np.arange(size, dtype=np.int64) - size // 2 + ORIGIN + off
    x, y = np.meshgrid(c, c)
    a = (x.astype(np.uint64) * np.uint64(a_mul)) & U32
    b = (y.astype(np.uint64) * np.uint64(b_mul)) & U32
    if op == 0:
        v = a ^ b
    elif op == 1:
        v = a | b
    elif op == 2:
        v = a & b
    elif op == 3:
        v = (a * b) & U32
    else:
        v = ((a + b) & U32) ^ ((a - b) & U32)
    return (((v * np.uint64(k)) & U32) % np.uint64(m)).astype(np.float64) / m


def score(img):
    """Higher is better: many levels in use, structure at several scales, neither noise nor flat."""
    hist = np.bincount((img * 8).astype(int).ravel(), minlength=8) / img.size
    ent = -(hist[hist > 0] * np.log2(hist[hist > 0])).sum() / 3.0
    lit = (img < 0.5).astype(np.uint8)
    frac = lit.mean()
    if frac < 0.12 or frac > 0.75:
        return 0.0, lit
    ratio = len(zlib.compress(np.packbits(lit).tobytes(), 9)) / (lit.size / 8)
    if ratio < 0.04 or ratio > 0.5:  # flat / stripes, or noise
        return 0.0, lit
    # Neighbouring squares must mostly agree in both directions: noise agrees about half the time.
    agree = min((lit[:, 1:] == lit[:, :-1]).mean(), (lit[1:, :] == lit[:-1, :]).mean())
    if agree < 0.62:
        return 0.0, lit
    # Structure at several scales: block means keep variance at 2..16 cells (noise loses it fast).
    multi = []
    for s in (2, 4, 8, 16):
        n = lit.shape[0] // s
        blocks = lit[:n * s, :n * s].reshape(n, s, n, s).mean(axis=(1, 3))
        multi.append(blocks.var())
    keep = min(multi[-1] / (multi[0] + 1e-9), 1.0)
    # Rows and columns must both vary (no plain stripes).
    aniso = min(lit.mean(axis=0).var(), lit.mean(axis=1).var()) / (max(lit.mean(axis=0).var(), lit.mean(axis=1).var()) + 1e-9)
    return ent * (0.3 + keep) * (0.4 + 0.6 * min(aniso * 4, 1.0)) * (1.0 - abs(ratio - 0.25)) * agree, lit


def build():
    cands = []
    for op in range(len(OPS)):
        for am in MULTS:
            for bm in MULTS:
                if op != 3 and op != 4 and am > bm:  # x/y mirror of another
                    continue
                for k in KS:
                    for m in MODS:
                        if k % m == 0 or (np.gcd(k, m) > 1 and k != 1):
                            continue
                        total, sig = 0.0, None
                        for size in (128, 256):
                            s, lit = score(levels(op, am, bm, k, m, size))
                            total += s
                            if size == 128:
                                sig = lit
                        if total > 0:
                            cands.append((total, (op, am, bm, k, m), sig))
    cands.sort(key=lambda c: -c[0])
    # Each op family is deduplicated on its own (OR and XOR look alike, and OR scores higher), with a fixed
    # share: XOR is the classic and gets the most.
    chosen = []
    for op, share in enumerate(SHARES):
        mine = []
        if share == 0:
            continue
        for total, rec, sig in cands:
            if rec[0] != op:
                continue
            if any((sig == s).mean() > 0.85 or (sig != s).mean() > 0.85 for s in mine):
                continue
            mine.append(sig)
            chosen.append((total, rec, sig))
            if len(mine) >= share:
                break
    recs = sorted((r for _, r, _ in chosen), key=lambda r: (r[0], r[4], r[3], r[1], r[2]))
    return recs


def encode(r):
    op, a, b, k, m = r
    return op | (a << 3) | (b << 6) | (k << 9) | (m << 13)


def write(recs):
    body = ",\n".join("    " + ", ".join(f"{encode(r)}" for r in recs[i:i + 8]) for i in range(0, len(recs), 8))
    names = "; ".join(f"{i}:{OPS[r[0]]} {r[1]},{r[2]} k{r[3]} m{r[4]}" for i, r in enumerate(recs))
    block = (f"// BEGIN RECIPES (scripts/bit_weave_recipes.py): op | A << 3 | B << 6 | K << 9 | M << 13\n"
             f"// {names}\n"
             f"const int NREC = {len(recs)};\nconst int RECIPES[{len(recs)}] = int[{len(recs)}](\n{body}\n);\n"
             f"// END RECIPES")
    for path in SHADERS:
        text = path.read_text()
        new = re.sub(r"// BEGIN RECIPES.*?// END RECIPES", lambda _: block, text, flags=re.S)
        path.write_text(new)
        print(f"wrote {len(recs)} recipes to {path.relative_to(ROOT)}")


def sheet(recs, out):
    from PIL import Image
    tiles = []
    for r in recs:
        t = levels(*r, 96)
        rgb = np.stack([0.5 + 0.5 * np.cos(6.2832 * (t + d)) for d in (0.0, 0.33, 0.67)], -1)
        rgb[t >= 0.5] *= 0.15
        tiles.append((rgb * 255).astype(np.uint8))
    rows = [np.concatenate(tiles[i:i + 8], axis=1) for i in range(0, len(tiles), 8)]
    Image.fromarray(np.concatenate(rows, axis=0)).resize((8 * 192, len(rows) * 192), Image.NEAREST).save(out)
    print(f"sheet: {out}")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--sheet")
    args = ap.parse_args()
    recs = build()
    write(recs)
    if args.sheet:
        sheet(recs, args.sheet)

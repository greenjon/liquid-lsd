#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Bit Weave: pixel-art squares whose colour comes from a tiny integer rule on each square's x and y (x XOR y, OR, AND, times, and friends, modulo a small number), which builds blocks inside blocks. 64 curated rules; changing Recipe dissolves to the new rule square by square in a bit-ordered sweep. Coarse, Middle and Fine light the big, middle and small blocks, so bass, mids and highs each show at their own scale. Scroll slides the grid through the pattern.",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Geometric"
    ],
    "LSD_PHASES": {"ScrollXPhase": ["ScrollX"], "ScrollYPhase": ["ScrollY"], "HuePhase": ["HueSpeed"]},
    "INPUTS": [
        { "NAME": "Recipe", "LABEL": "Recipe", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 63.0, "STEP": 1 },
        { "NAME": "MorphTime", "LABEL": "Morph Time", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Cells", "LABEL": "Cells", "TYPE": "float", "DEFAULT": 0.45, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "ScrollX", "LABEL": "Scroll X", "TYPE": "float", "DEFAULT": 0.15, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "ScrollY", "LABEL": "Scroll Y", "TYPE": "float", "DEFAULT": 0.08, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Density", "LABEL": "Density", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Warp", "LABEL": "Warp", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Coarse", "LABEL": "Coarse", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Middle", "LABEL": "Middle", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Fine", "LABEL": "Fine", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Gap", "LABEL": "Gap", "TYPE": "float", "DEFAULT": 0.2, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1, "LABELS": ["Classic", "Ember", "Deep Sea", "Neon"] },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "HueSpeed", "LABEL": "Hue Speed", "TYPE": "float", "DEFAULT": 0.1, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 }
    ],
    "PASSES": [
        { "TARGET": "ctrl", "PERSISTENT": true, "WIDTH": "2", "HEIGHT": "1" },
        { }
    ]
}
*/

// A recipe is (op, A, B, K, M): v = op(x * A, y * B) on uint cell coordinates, level t = ((v * K) mod M) / M.
// The table is written by scripts/bit_weave_recipes.py, which scores every combination and keeps 64 that look
// good and unalike, sorted so neighbouring indices are related. Its arithmetic must match level() below.
//
// Passes: ctrl (2x1, RGBA8, persistent) then display.
// ctrl texel 0: R = current recipe, G = previous recipe (bytes), A = 1 once written.
// ctrl texel 1: R, G = progress of the dissolve from previous to current as 16 bits, A = 1.

#define Saturation_ (Saturation * 2.0)
#define Brightness_ (Brightness * 2.0)
#define MorphSec_ (0.05 + MorphTime * MorphTime * 4.0)   // seconds for a full dissolve
#define SCROLL_CELLS 8.0                                // cells a second at Scroll 1
const float TAU = 6.28318530718;
const int ORIGIN = 4096;

// BEGIN RECIPES (scripts/bit_weave_recipes.py): op | A << 3 | B << 6 | K << 9 | M << 13
// 0:xor 1,1 k1 m12; 1:xor 1,1 k1 m13; 2:xor 1,1 k1 m17; 3:xor 1,2 k1 m17; 4:xor 1,1 k1 m19; 5:xor 1,2 k1 m19; 6:xor 1,1 k1 m23; 7:xor 1,2 k1 m23; 8:xor 1,3 k1 m23; 9:xor 1,1 k2 m23; 10:xor 1,1 k1 m29; 11:xor 1,2 k1 m29; 12:xor 1,3 k1 m29; 13:xor 1,1 k2 m29; 14:xor 1,1 k1 m31; 15:xor 1,2 k1 m31; 16:xor 1,3 k1 m31; 17:xor 2,3 k1 m31; 18:xor 3,3 k1 m31; 19:xor 1,1 k2 m31; 20:xor 1,1 k3 m31; 21:xor 1,1 k1 m37; 22:xor 1,2 k1 m37; 23:xor 1,3 k1 m37; 24:xor 1,1 k2 m37; 25:xor 1,2 k2 m37; 26:xor 1,1 k3 m37; 27:or 1,1 k1 m11; 28:or 1,1 k1 m23; 29:or 1,2 k1 m23; 30:or 1,1 k2 m23; 31:or 1,1 k1 m29; 32:or 1,2 k1 m29; 33:or 1,3 k1 m29; 34:or 1,5 k1 m29; 35:or 1,1 k2 m29; 36:or 1,3 k1 m31; 37:or 1,1 k1 m37; 38:or 1,2 k1 m37; 39:or 1,3 k1 m37; 40:or 1,5 k1 m37; 41:or 1,1 k2 m37; 42:and 1,1 k1 m19; 43:and 1,1 k1 m23; 44:and 1,1 k1 m31; 45:and 1,3 k1 m31; 46:and 1,5 k1 m31; 47:and 1,1 k1 m37; 48:and 1,2 k1 m37; 49:and 1,3 k1 m37; 50:sumdiff 1,2 k3 m13; 51:sumdiff 3,2 k3 m13; 52:sumdiff 1,1 k7 m15; 53:sumdiff 1,2 k5 m19; 54:sumdiff 2,2 k5 m19; 55:sumdiff 3,2 k5 m19; 56:sumdiff 1,1 k1 m29; 57:sumdiff 1,2 k7 m29; 58:sumdiff 2,2 k7 m29; 59:sumdiff 3,2 k7 m29; 60:sumdiff 5,2 k7 m29; 61:sumdiff 1,1 k1 m31; 62:sumdiff 1,1 k1 m37; 63:sumdiff 2,1 k1 m37
const int NREC = 64;
const int RECIPES[64] = int[64](
    98888, 107080, 139848, 139912, 156232, 156296, 189000, 189064,
    189128, 189512, 238152, 238216, 238280, 238664, 254536, 254600,
    254664, 254672, 254680, 255048, 255560, 303688, 303752, 303816,
    304200, 304264, 304712, 90697, 189001, 189065, 189513, 238153,
    238217, 238281, 238409, 238665, 254665, 303689, 303753, 303817,
    303945, 304201, 156234, 189002, 254538, 254666, 254794, 303690,
    303754, 303818, 108172, 108188, 126540, 158348, 158356, 158364,
    238156, 241292, 241300, 241308, 241324, 254540, 303692, 303700
);
// END RECIPES

int byteOf(float v) { return int(floor(v * 255.0 + 0.5)); }
int recipeIndex() { return clamp(int(floor(Recipe + 0.5)), 0, NREC - 1); }

struct Ctrl { int cur; int prev; float prog; bool fresh; };

Ctrl readCtrl() {
    vec4 a = texelFetch(ctrl, ivec2(0, 0), 0);
    vec4 b = texelFetch(ctrl, ivec2(1, 0), 0);
    Ctrl k;
    k.fresh = a.a < 0.5 || b.a < 0.5;
    k.cur = clamp(byteOf(a.r), 0, NREC - 1);
    k.prev = clamp(byteOf(a.g), 0, NREC - 1);
    k.prog = float(byteOf(b.r) * 256 + byteOf(b.g)) / 65535.0;
    return k;
}

vec4 ctrlPass() {
    Ctrl k = readCtrl();
    int want = recipeIndex();
    int cur = k.cur, prev = k.prev;
    float prog = k.prog;
    if (k.fresh) {
        cur = want; prev = want; prog = 1.0;
    } else if (want != cur) {
        prev = cur; cur = want; prog = 0.0;
    } else {
        prog = min(1.0, prog + clamp(TIMEDELTA, 0.0, 0.25) / MorphSec_);
    }
    if (int(gl_FragCoord.x) == 0) return vec4(float(cur), float(prev), 0.0, 255.0) / 255.0;
    int p = int(floor(prog * 65535.0 + 0.5));
    return vec4(float(p / 256), float(p % 256), 0.0, 255.0) / 255.0;
}

// Level 0..1 of a cell under one recipe; v (the raw op result) feeds the bit lighting.
float level(int code, uvec2 c, out uint v) {
    int op = code & 7;
    uint a = c.x * uint((code >> 3) & 7);
    uint b = c.y * uint((code >> 6) & 7);
    uint k = uint((code >> 9) & 15);
    uint m = uint((code >> 13) & 63);
    if (op == 0) v = a ^ b;
    else if (op == 1) v = a | b;
    else if (op == 2) v = a & b;
    else if (op == 3) v = a * b;
    else v = (a + b) ^ (a - b);
    // Warp 0: exactly ((v * K) mod M) / M. Warp stretches the modulus, so the levels drift as moire bands.
    float w = float((v * k) % (m * 4096u));
    return fract(w / (float(m) * (1.0 + Warp * 0.5)));
}

float bitsMean(uint v, int lo, int hi) {
    float s = 0.0, n = 0.0;
    for (int i = 0; i < 16; i++) {
        if (i < lo || i > hi) continue;
        s += float((v >> uint(i)) & 1u);
        n += 1.0;
    }
    return n > 0.0 ? s / n : 0.5;
}

vec3 palette(float t, float hue, int mode) {
    vec3 a = vec3(0.5);
    vec3 b = vec3(0.5);
    vec3 c = vec3(1.0);
    vec3 d = vec3(0.0, 0.33, 0.67);
    if (mode == 1) {            // ember
        c = vec3(1.0, 0.8, 0.6);
        d = vec3(0.0, 0.12, 0.25);
    } else if (mode == 2) {     // deep sea
        a = vec3(0.4, 0.5, 0.55);
        c = vec3(0.9, 1.0, 0.7);
        d = vec3(0.55, 0.35, 0.2);
    } else if (mode == 3) {     // neon
        d = vec3(0.85, 0.2, 0.5);
    }
    return a + b * cos(TAU * (c * t + d + hue));
}

// Black is transparent: alpha follows the brightest channel (see metaballs).
vec4 blackToAlpha(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    float a = max(c.r, max(c.g, c.b));
    return vec4(c / max(a, 1e-4), a);
}

vec4 displayPass() {
    Ctrl k = readCtrl();
    if (k.fresh) { k.cur = recipeIndex(); k.prev = k.cur; k.prog = 1.0; }
    float aspect = RENDERSIZE.x / RENDERSIZE.y;
    float logCells = mix(3.0, 8.0, Cells);              // 8 to 256 squares down the frame
    float cells = exp2(logCells);
    vec2 scroll = vec2(mod(ScrollXPhase * SCROLL_CELLS, 32768.0), mod(ScrollYPhase * SCROLL_CELLS, 32768.0));
    vec2 f = (isf_FragNormCoord - 0.5) * vec2(aspect, 1.0) * cells + scroll;
    vec2 cell = floor(f);
    uvec2 c = uvec2(ivec2(cell) + ORIGIN);

    // The dissolve sweeps in x XOR y order, so the change itself is a bit pattern.
    float thr = (float((c.x ^ c.y) & 63u) + 0.5) / 64.0;
    int code = RECIPES[thr < k.prog ? k.cur : k.prev];
    uint v;
    float t = level(code, c, v);
    if (t >= Density) return vec4(0.0);

    // Bit lighting: bit i of v is a block of 2^i squares; the coarsest on screen is about log2(cells).
    int top = int(logCells) - 1;
    float lit = 1.0;
    lit *= mix(1.0, 0.3 + 1.4 * bitsMean(v, top - 1, top), Coarse);
    lit *= mix(1.0, 0.3 + 1.4 * bitsMean(v, top - 3, top - 2), Middle);
    lit *= mix(1.0, 0.3 + 1.4 * bitsMean(v, max(top - 6, 0), top - 4), Fine);

    // Squares with a gap between them, antialiased at the cell edge.
    vec2 q = abs(fract(f) - 0.5);
    float edge = max(q.x, q.y);
    float half_ = 0.5 - Gap * 0.35;
    float aa = 0.75 * cells / RENDERSIZE.y;
    float mask = Gap <= 0.0 ? 1.0 : 1.0 - smoothstep(half_ - aa, half_ + aa, edge);

    vec3 col = palette(t * 0.7, HueOffset + HuePhase * 0.05, clamp(int(floor(PaletteMode + 0.5)), 0, 3));
    col *= lit * mask;
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(lum), col, Saturation_) * Brightness_;
    return blackToAlpha(col);
}

void main() {
    if (PASSINDEX == 0) gl_FragColor = ctrlPass();
    else gl_FragColor = displayPass();
}

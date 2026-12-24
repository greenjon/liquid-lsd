#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Voronoi Dive: an endless zoom into Voronoi cells. Inside every cell are more cells, forever: three generations are drawn at once and the camera dives toward the centre cell; each generation brings new cells and its own idea of 'nearest' (round, taxicab diamonds, chessboard squares, stars, bare cracks or weighted cells). Sync locks one generation to a beat-clocked ramp (Dive Clock, 4 bars by default); off, it dives at Dive Speed.",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Geometric"
    ],
    "LSD_PHASES": {"DivePhase": ["DiveSpeed"], "WobblePhase": ["Wobble"]},
    "LSD_COST": 2,
    "INPUTS": [
        { "NAME": "Sync", "LABEL": "Sync", "TYPE": "float", "DEFAULT": 1.0, "MIN": 0.0, "MAX": 1.0, "STEP": 1, "LABELS": ["Off", "On"] },
        { "NAME": "DiveClock", "LABEL": "Dive Clock", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Ease", "LABEL": "Ease", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "DiveSpeed", "LABEL": "Dive Speed", "TYPE": "float", "DEFAULT": 0.3, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Depth", "LABEL": "Depth", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Rule", "LABEL": "Rule", "TYPE": "float", "DEFAULT": 1.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1, "LABELS": ["Fixed", "Cycle", "Random"] },
        { "NAME": "Shape", "LABEL": "Shape", "TYPE": "float", "DEFAULT": 0.55, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Weight", "LABEL": "Weight", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "ColorMethod", "LABEL": "Style", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1, "LABELS": ["Cells", "Cracks", "Facets"] },
        { "NAME": "CellScale", "LABEL": "Cell Scale", "TYPE": "float", "DEFAULT": 0.3, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "EdgeWidth", "LABEL": "Edge Width", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "EdgeGlow", "LABEL": "Edge Glow", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Spin", "LABEL": "Spin", "TYPE": "float", "DEFAULT": 0.15, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Jitter", "LABEL": "Jitter", "TYPE": "float", "DEFAULT": 0.75, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Wobble", "LABEL": "Wobble", "TYPE": "float", "DEFAULT": 0.2, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "HueStep", "LABEL": "Hue Step", "TYPE": "float", "DEFAULT": 0.15, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1 },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.75, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Detail", "LABEL": "Quality", "TYPE": "float", "DEFAULT": 2.0, "MIN": 1.0, "MAX": 3.0, "STEP": 1 }
    ],
    "PASSES": [
        { "TARGET": "ctrl", "PERSISTENT": true, "WIDTH": "1", "HEIGHT": "1" },
        { }
    ]
}
*/

// Inputs are normalized to 0..1 / -1..1; these remap them to the shader's working units.
#define Depth_ (2.0+Depth*6.0)                 // K: a child cell is 1/K the size of its parent
#define CellScale_ (1.5+CellScale*4.5)         // cells across the screen height at the generation in focus
#define EdgeWidth_ (0.002+EdgeWidth*0.012)     // edge width in screen heights at the generation in focus
#define EdgeGlow_ (EdgeGlow*2.0)
#define Spin_ (Spin*1.04719755)                // turn per generation (up to 60 degrees)
#define Saturation_ (Saturation*1.6)
#define Brightness_ (Brightness*2.0)

const float TAU = 6.28318531;

// The zoom loops. Level i (i = 0, 1, 2) is generation n = G + i, drawn at "depth" x = i - f, where G counts
// generations and f in [0, 1) is the way through the current one. Everything a level shows (its seed, rule,
// colours, turn, size K^x, opacity and edge strength) is a function of (n, x) alone, so when f wraps from 1 to 0
// and G steps on, level i + 1 becomes level i exactly: no seam. Level x = -1 (leaving) is hidden under the opaque
// level at x = 0, level x >= 1.5 (arriving) is fully transparent.
//
// Passes: ctrl (1x1, persistent, RGBA8): R,G = generation counter G (16 bits), B = last frame's Dive Clock byte,
// A = 1 once written (0 = fresh or reallocated). With Sync on, f = Dive Clock (a beat-clocked ramp in the stock
// default) and the counter steps when the clock wraps: a fall of more than half = +1, a rise of more than half
// (a falling ramp wrapping) = -1. With Sync off, G and f come from DivePhase (Dive Speed integrated).

uint hashu(uint x) {
    x ^= x >> 16; x *= 0x7feb352du;
    x ^= x >> 15; x *= 0x846ca68bu;
    x ^= x >> 16;
    return x;
}

uint hashCell(ivec2 c, uint salt) {
    return hashu(uint(c.x) * 1597334677u ^ uint(c.y) * 3812015801u ^ salt);
}

float u01(uint h, int shift) {
    return float((h >> uint(shift)) & 255u) * (1.0 / 255.0);
}

int byteOf(float v) { return int(floor(v * 255.0 + 0.5)); }

// ---------------------------------------------------------------- control pass

vec4 ctrlPass() {
    vec4 s = texelFetch(ctrl, ivec2(0, 0), 0);
    int g = byteOf(s.r) + 256 * byteOf(s.g);
    int clock = clamp(byteOf(DiveClock), 0, 255);
    if (s.a < 0.5) {
        g = int(floor(fract(sin(TIME * 12.9898 + 7.3) * 43758.5453) * 60000.0));
    } else {
        int d = clock - byteOf(s.b);
        if (d < -128) g += 1;
        else if (d > 128) g -= 1;
        g = ((g % 65536) + 65536) % 65536;
    }
    return vec4(float(g % 256), float(g / 256), float(clock), 255.0) / 255.0;
}

// ---------------------------------------------------------------- distance rules

// Shape 0..1 -> Minkowski exponent p, as Voronoi Cells: 0 = p 0.4 (star), 0.3 = 1 (taxicab), 0.55 = 2 (round),
// 1 = 64 (as good as chessboard).
float shapeExponent(float s) {
    float l = s < 0.3 ? mix(-1.32, 0.0, s / 0.3)
            : s < 0.55 ? mix(0.0, 1.0, (s - 0.3) / 0.25)
            : 1.0 + 5.0 * pow((s - 0.55) / 0.45, 2.0);
    return exp2(l);
}

float metric(vec2 d, float p, float norm) {
    vec2 a = abs(d);
    float m = max(a.x, a.y);
    if (m < 1e-6) return 0.0;
    vec2 r = a / m;
    return m * pow(pow(r.x, p) + pow(r.y, p), 1.0 / p) * norm;
}

// The exact taxicab, round and chessboard cases (every rule but the star) skip the pow: the general form
// costs about three times as much, and three generations run the search. Chessboard from p 48 (Shape about
// 0.96), where the general form is within 1.5 % of it.
float metricFast(vec2 d, float p, float norm, int kind) {
    vec2 a = abs(d);
    if (kind == 1) return (a.x + a.y) * norm;
    if (kind == 2) return length(d);
    if (kind == 3) return max(a.x, a.y) * norm;
    return metric(d, p, norm);
}

int metricKind(float p) {
    if (abs(p - 1.0) < 1e-3) return 1;
    if (abs(p - 2.0) < 1e-3) return 2;
    if (p >= 48.0) return 3;
    return 0;
}

// The six rules a generation can have (Cycle walks them in order, Random picks one, seldom the previous one):
// round, taxicab, square, star, cracks (round, drawn as bare glowing cracks), weighted (round, heavy sites).
const vec2 RULES[6] = vec2[6](vec2(0.55, 0.0), vec2(0.3, 0.0), vec2(1.0, 0.0), vec2(0.1, 0.0), vec2(0.55, 0.0), vec2(0.55, 0.9));

int ruleOf(int n, int mode) {
    if (mode == 1) return ((n % 6) + 6) % 6;
    int r = int(hashu(uint(n) * 0x9E3779B9u + 17u) % 6u);
    int prev = int(hashu(uint(n - 1) * 0x9E3779B9u + 17u) % 6u);
    return r == prev ? (r + 1) % 6 : r;
}

// ---------------------------------------------------------------- colour

vec3 hsv2rgb(vec3 c) {
    vec3 k = clamp(abs(fract(c.x + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return c.z * mix(vec3(1.0), k, c.y);
}

vec3 palette(float t, int mode) {
    if (mode == 0) return hsv2rgb(vec3(t, 0.8, 0.95));
    vec3 d = mode == 1 ? vec3(0.00, 0.10, 0.20) : (mode == 2 ? vec3(0.55, 0.65, 0.75) : vec3(0.60, 0.62, 0.64));
    float f = mode == 3 ? 0.35 : 1.0;
    return 0.5 + 0.5 * cos(TAU * (vec3(f) * t + d));
}

vec3 hueRotate(vec3 c, float a) {
    float ca = cos(a), sa = sin(a);
    vec3 k = vec3(0.57735027);
    return c * ca + cross(k, c) * sa + k * dot(k, c) * (1.0 - ca);
}

// ---------------------------------------------------------------- one generation

// Fill opacity and edge strength of a level by its depth x (see the top comment).
// Both are 0 from x = 1.5, so the third level is only drawn in the second half of a generation (cost).
float levelOpacity(float x) { return pow(1.0 - smoothstep(0.0, 1.5, x), 1.5); }
float levelEdges(float x) { return smoothstep(-1.0, -0.4, x) * (1.0 - smoothstep(0.5, 1.5, x)); }

// sin(TAU t) to within about 1 %, without the transcendental: 27 to 75 sites per pixel each orbit.
vec2 sinTau(vec2 t) {
    vec2 s = abs(fract(t + 0.25) - 0.5) * 4.0 - 1.0;   // triangle wave in phase with sin
    return s * (1.5 - 0.5 * s * s);
}

// The static (un-wobbled) site of a cell: the dive centre sits exactly on one, so the camera always falls
// into the middle of a cell.
vec2 siteStatic(uint h, float jit) {
    return 0.5 + 0.8 * jit * (vec2(u01(h, 0), u01(h, 8)) - 0.5);
}

struct Gen { vec3 fill; vec3 edgeCol; float edge; float glow; float opacity; };

Gen generation(vec2 uv, int n, float x, float K, int ruleMode, int style, int pal, float px) {
    Gen g;
    // This generation's rule.
    float shape = Shape, wt = Weight;
    bool cracks = false;
    if (ruleMode != 0) {
        int r = ruleOf(n, ruleMode);
        shape = RULES[r].x;
        wt = clamp(RULES[r].y + Weight, 0.0, 1.0);
        cracks = r == 4;
    }
    float mp = shapeExponent(shape);
    float mn = exp2(0.5 - 1.0 / mp);
    int kind = metricKind(mp);
    if (kind == 3) mn = 1.41421356;
    wt *= 0.45;

    uint salt = hashu(uint(n) * 0x2545F491u + 0x9E3779B9u);
    ivec2 base = ivec2(int(salt & 1023u), int((salt >> 10) & 1023u)) - 512;
    vec2 centre = vec2(base) + siteStatic(hashCell(base, salt), Jitter);

    float cps = CellScale_ * pow(K, x);              // cells per screen height
    float a = Spin_ * x;
    float ca = cos(a), sa = sin(a);
    vec2 p = mat2(ca, sa, -sa, ca) * uv * cps + centre;

    ivec2 ic = ivec2(floor(p));
    float f1 = 1e4, f2 = 1e4;
    uint id1 = 0u;
    vec2 d1 = vec2(0.0);
    int rad = mp < 0.98 ? 2 : 1;
    float wob = WobblePhase * 0.25;
    for (int j = -rad; j <= rad; j++) {
        for (int i = -rad; i <= rad; i++) {
            ivec2 c = ic + ivec2(i, j);
            uint h = hashCell(c, salt);
            vec2 o = siteStatic(h, Jitter);
            // A small orbit; integer cycle counts keep it seamless.
            vec2 k = vec2(1.0 + floor(u01(h, 16) * 1.99), 1.0 + floor(u01(h, 24) * 1.99));
            o += 0.1 * Jitter * sinTau(vec2(u01(h, 4), u01(h, 12)) + k * wob);
            vec2 d = vec2(c) + o - p;
            float m = metricFast(d, mp, mn, kind);
            if (wt > 0.0) m -= wt * u01(h * 2654435761u, 24);
            if (m < f1) { f2 = f1; f1 = m; id1 = h; d1 = d; }
            else if (m < f2) { f2 = m; }
        }
    }

    // F2 - F1 in screen heights; the edge narrows with depth so parents read thicker than children.
    float es = max(f2 - f1, 0.0) / cps;
    float t = EdgeWidth_ * pow(K, -0.35 * x);
    float aa = px;
    g.edge = (1.0 - smoothstep(t - aa, t + aa, es)) * levelEdges(x);
    g.glow = exp(-es / (t * 3.0 + 1e-4)) * levelEdges(x) * EdgeGlow_;

    float hue = fract(float(((n % 16) + 16) % 16) * HueStep + u01(id1, 0) * 0.45);
    vec3 cell = palette(hue, pal);
    if (style == 2) {
        vec3 nrm = normalize(vec3(-d1 * 1.2, 0.6));
        vec3 L = normalize(vec3(-0.5, 0.6, 0.65));
        float lam = clamp(dot(nrm, L), 0.0, 1.0);
        float spec = pow(max(dot(nrm, normalize(L + vec3(0.0, 0.0, 1.0))), 0.0), 24.0);
        g.fill = cell * (0.25 + 0.95 * lam) + vec3(spec * 0.5);
        g.edgeCol = vec3(1.0, 0.97, 0.9);
    } else if (style == 1 || cracks) {
        g.fill = cell * 0.12;
        g.edgeCol = mix(vec3(1.0, 0.95, 0.85), cell, 0.3) * 1.2;
    } else {
        g.fill = cell * (0.75 + 0.25 * u01(id1, 20));
        g.edgeCol = cell * 0.08;
    }
    // Opaque at x <= 0 whatever the rule: that is what hides the leaving level (see the top comment).
    g.opacity = levelOpacity(x);
    return g;
}

vec3 dive(vec2 uv, int G, float f, float K, int ruleMode, int style, int pal, float px) {
    vec3 col = vec3(0.0);
    vec3 glow = vec3(0.0);
    for (int i = 0; i < 3; i++) {
        float x = float(i) - f;
        if (i == 2 && x >= 1.5) break;
        Gen g = generation(uv, G + i, x, K, ruleMode, style, pal, px);
        col = i == 0 ? g.fill : mix(col, g.fill, g.opacity);
        col = mix(col, g.edgeCol, g.edge);
        glow += g.edgeCol * g.glow * (style == 0 ? 0.0 : 0.35) + g.fill * g.glow * 0.25;
    }
    return col + glow;
}

// Black is transparent: alpha follows the brightest channel (the renderer stores colour x alpha).
vec4 blackToAlpha(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    float a = max(c.r, max(c.g, c.b));
    return vec4(c / max(a, 1e-4), a);
}

void main() {
    if (PASSINDEX == 0) {
        gl_FragColor = ctrlPass();
        return;
    }
    float aspect = RENDERSIZE.x / RENDERSIZE.y;
    vec2 uv = (isf_FragNormCoord - 0.5) * vec2(aspect, 1.0);
    int style = clamp(int(floor(ColorMethod + 0.5)), 0, 2);
    int pal = clamp(int(floor(PaletteMode + 0.5)), 0, 3);
    int ruleMode = clamp(int(floor(Rule + 0.5)), 0, 2);
    int q = clamp(int(floor(Detail + 0.5)), 1, 3);
    float K = Depth_;

    int G;
    float f;
    if (Sync > 0.5) {
        vec4 s = texelFetch(ctrl, ivec2(0, 0), 0);
        G = byteOf(s.r) + 256 * byteOf(s.g);
        f = clamp(DiveClock, 0.0, 0.9999);
    } else {
        float z = DivePhase * 0.5;
        G = int(floor(z));
        f = z - floor(z);
    }
    // Ease: the zoom surges at the start of a generation (the downbeat, when synced) and glides into the next.
    f = mix(f, 1.0 - pow(1.0 - f, 3.0), Ease);

    float px = 1.0 / RENDERSIZE.y;
    vec3 col;
    if (q == 3) {
        col = vec3(0.0);
        for (int s = 0; s < 4; s++) {
            vec2 o = (vec2(float(s & 1), float(s >> 1)) - 0.5) * 0.5 * px;
            col += dive(uv + o, G, f, K, ruleMode, style, pal, px * 0.5);
        }
        col *= 0.25;
    } else {
        col = dive(uv, G, f, K, ruleMode, style, pal, q == 1 ? px * 0.25 : px);
    }

    col = hueRotate(col, HueOffset * TAU);
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(lum), col, Saturation_);
    col *= Brightness_;
    gl_FragColor = blackToAlpha(col);
}

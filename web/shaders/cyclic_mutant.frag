#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Mutant Automaton: a cyclic cellular automaton whose rule mutates on every Mutate trigger (once a bar by default) without reseeding, so the old pattern is re-read by the new rule and the screen never settles. Mutations and Stamp triggers (kick hits by default) punch pinwheels, ring waves and static discs into the grid; the grid breathes between 128, 256 and 512 cells; each mutation brings a new palette.",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Simulation"
    ],
    "INPUTS": [
        { "NAME": "Mutate", "LABEL": "Mutate", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Stamp", "LABEL": "Stamp", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Wildness", "LABEL": "Wildness", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "StampSize", "LABEL": "Stamp Size", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "StampAmount", "LABEL": "Stamps per Mutation", "TYPE": "float", "DEFAULT": 0.34, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Speed", "LABEL": "Speed", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "GridMode", "LABEL": "Grid", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1, "LABELS": ["Breathe", "128", "256", "512"] },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 4.0, "STEP": 1, "LABELS": ["Random", "Classic", "Ember", "Deep Sea", "Neon"] },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Quality", "LABEL": "Quality", "TYPE": "float", "DEFAULT": 0.2, "MIN": 0.0, "MAX": 1.0 }
    ],
    "PASSES": [
        { "TARGET": "ctrl", "PERSISTENT": true, "WIDTH": "2", "HEIGHT": "1" },
        { "TARGET": "simA", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { "TARGET": "simB", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { "TARGET": "simC", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { "TARGET": "simD", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { }
    ]
}
*/

// Inputs are normalized to 0..1; these remap them to the shader's working units.
#define Speed_ (4.0+Speed*86.0)                // automaton generations per second (4 sub-steps/frame max)
#define Saturation_ (Saturation*2.0)
#define Brightness_ (Brightness*2.0)

// Passes: ctrl (2x1 control state), simA..simD (four chained sub-steps on a 512x512 texture), display.
//
// ctrl texel 0: R,G = mutation counter (16 bits), B = stamp counter.
// ctrl texel 1: R = flags (1 last Mutate level, 2 last Stamp level, 4 mutated this frame, 8 stamped this frame,
//               16 breathing towards coarse), G = grid level + 4 x last frame's grid level, B = mutations since the
//               last grid step. A = 1 on every written texel; A = 0 means never written (fresh or reallocated).
// The rule, the palette and every stamp are hashes of the counters, so nothing else needs storing.
//
// Cells (RGBA8, toroidal over the active G x G corner of the texture, G = 128 << level): R = state byte, G = the
// colour count the cell was written with, A = 1. The key difference from cyclic_ca: a rule change never reseeds.
// Every cell (and every neighbour read) is rescaled by phase to the new colour count, and the old pattern is
// simply stepped under the new rule, so it keeps morphing instead of settling into the rule's attractor.
//
// Sub-stepping is as in cyclic_ca: generations due this frame = floor(TIME*rate) - floor((TIME-dt)*rate), pass k
// steps if k < due. Pass 0 also resamples the grid when its level changed; pass 1 applies this frame's stamps.
const int TEX = 512;
const int BREATHE_EVERY = 4;                   // mutations per grid step when Grid is Breathe
const int MAXR = 3;

// Rule pool, ordered tame to wild: (radius, threshold, colours, neighbourhood 0 = Moore / 1 = von Neumann).
// Classic cyclic-CA parameter sets (Fisch, Gravner & Griffeath 1991 and the usual named variants).
const ivec4 RULES[12] = ivec4[12](
    ivec4(1, 3, 4, 0),    // perfect spirals
    ivec4(1, 1, 16, 0),   // rainbow octagons
    ivec4(1, 3, 3, 0),    // 313
    ivec4(1, 1, 14, 1),   // CCA
    ivec4(1, 2, 4, 0),    // imperfect spirals
    ivec4(2, 2, 6, 1),    // squarish spirals
    ivec4(3, 5, 8, 0),    // cyclic spirals
    ivec4(2, 3, 5, 1),    // maps
    ivec4(3, 4, 5, 1),    // stripes
    ivec4(2, 5, 8, 0),    // turbulent
    ivec4(2, 9, 4, 0),    // fossil debris
    ivec4(2, 10, 3, 0)    // lava lamp
);

uint hashu(uint x) {
    x ^= x >> 16; x *= 0x7feb352du;
    x ^= x >> 15; x *= 0x846ca68bu;
    x ^= x >> 16;
    return x;
}
float rnd(uint a, uint b) { return float(hashu(a * 0x9E3779B9u ^ hashu(b + 0x632BE5ABu)) >> 8) / 16777216.0; }
float rndc(ivec2 c, uint salt) { return rnd(uint(c.x) * 73856093u ^ uint(c.y) * 19349663u, salt); }

int byteOf(float v) { return int(floor(v * 255.0 + 0.5)); }
int wrapG(int x, int g) { return ((x % g) + g) % g; }

struct Ctrl { int m; int stampCtr; int flags; int level; int prevLevel; int sinceZoom; bool fresh; };

Ctrl readCtrl() {
    vec4 a = texelFetch(ctrl, ivec2(0, 0), 0);
    vec4 b = texelFetch(ctrl, ivec2(1, 0), 0);
    Ctrl k;
    k.fresh = a.a < 0.5 || b.a < 0.5;
    k.m = byteOf(a.r) + 256 * byteOf(a.g);
    k.stampCtr = byteOf(a.b);
    k.flags = byteOf(b.r);
    int g = byteOf(b.g);
    k.level = g % 4;
    k.prevLevel = (g / 4) % 4;
    k.sinceZoom = byteOf(b.b);
    return k;
}

int gridMode() { return int(floor(GridMode + 0.5)); }

vec4 ctrlPass() {
    Ctrl k = readCtrl();
    bool mOn = Mutate > 0.5;
    bool sOn = Stamp > 0.5;
    int mode = gridMode();
    int m = k.m, sc = k.stampCtr, level = k.level, since = k.sinceZoom;
    bool down = (k.flags & 16) != 0;
    bool mutated = false, stamped = false;
    if (k.fresh) {
        m = int(floor(fract(sin(TIME * 12.9898 + 4.1) * 43758.5453) * 60000.0));
        sc = 0; since = 0; down = false;
        level = mode == 0 ? 0 : mode - 1;
    } else {
        mutated = mOn && (k.flags & 1) == 0;
        stamped = sOn && (k.flags & 2) == 0;
        if (mutated) {
            m = (m + 1) % 65536;
            since++;
            if (mode == 0 && since >= BREATHE_EVERY) {
                since = 0;
                if (level >= 2) down = true;
                if (level <= 0) down = false;
                level += down ? -1 : 1;
            }
        }
        if (stamped) sc = (sc + 1) % 256;
        if (mode != 0) { level = mode - 1; since = 0; }
    }
    int prevLevel = k.fresh ? level : k.level;
    int flags = (mOn ? 1 : 0) + (sOn ? 2 : 0) + (mutated ? 4 : 0) + (stamped ? 8 : 0) + (down ? 16 : 0);
    if (int(gl_FragCoord.x) == 0) return vec4(float(m % 256), float(m / 256), float(sc), 255.0) / 255.0;
    return vec4(float(flags), float(level + 4 * prevLevel), float(min(since, 255)), 255.0) / 255.0;
}

// The rule for mutation m. Wildness widens the pool from the 6 spiral rules to all 12, and above 0.5 also
// jitters threshold and colour count. A pick equal to the previous mutation's is moved on, so every Mutate shows.
int rulePick(int m, float w) {
    int count = 6 + int(floor(w * 6.0 + 0.5));
    return int(floor(rnd(uint(m), 11u) * float(count))) % count;
}
ivec4 ruleFor(int m) {
    float w = clamp(Wildness, 0.0, 1.0);
    int count = 6 + int(floor(w * 6.0 + 0.5));
    int p = rulePick(m, w);
    if (p == rulePick(m - 1, w)) p = (p + 1) % count;
    ivec4 r = RULES[p];
    float j = max(w - 0.5, 0.0) * 2.0;
    if (j > 0.0) {
        int maxT = r.w == 0 ? (2 * r.x + 1) * (2 * r.x + 1) - 1 : 2 * r.x * (r.x + 1);
        r.y = clamp(r.y + int(floor((rnd(uint(m), 23u) - 0.5) * 2.0 * j + 0.5)), 1, maxT);
        r.z = clamp(r.z + int(floor((rnd(uint(m), 29u) - 0.3) * 4.0 * j + 0.5)), 3, 16);
    }
    return r;
}

// A cell's state under colour count n: if it was written with another count, rescale by phase.
int stateIn(vec4 v, int n) {
    int raw = byteOf(v.r);
    int oldN = byteOf(v.g);
    if (oldN >= 2 && oldN != n) return int(floor(float(raw % oldN) * float(n) / float(oldN) + 0.5)) % n;
    return raw % n;
}
vec4 written(int s, int n) { return vec4(float(s), float(n), 0.0, 255.0) / 255.0; }

vec4 fetchPrev(ivec2 c, int g) {
    c = ivec2(wrapG(c.x, g), wrapG(c.y, g));
    if (PASSINDEX == 1) return texelFetch(simD, c, 0);
    if (PASSINDEX == 2) return texelFetch(simA, c, 0);
    if (PASSINDEX == 3) return texelFetch(simB, c, 0);
    return texelFetch(simC, c, 0);
}

// Stamp i of a burst: centre, radius and kind from the hash; returns -1 outside the disc, else the new state.
int stampState(ivec2 c, int g, int n, uint seed, uint salt) {
    vec2 centre = vec2(rnd(seed, salt), rnd(seed, salt + 1u)) * float(g);
    float rad = float(g) * (0.04 + clamp(StampSize, 0.0, 1.0) * 0.2) * (0.6 + 0.8 * rnd(seed, salt + 2u));
    vec2 d = vec2(c) + 0.5 - centre;
    d -= float(g) * floor(d / float(g) + 0.5);   // toroidal
    float len = length(d);
    float kind = rnd(seed, salt + 3u);
    bool flip = rnd(seed, salt + 4u) < 0.5;
    int s;
    if (kind < 0.4) {
        // pinwheel: every state around a point seeds a spiral core
        if (len > rad) return -1;
        float arms = rnd(seed, salt + 5u) < 0.3 ? 2.0 : 1.0;
        float a = atan(d.y, d.x) / 6.28318530718 + 0.5;
        s = int(floor(fract(a * arms) * float(n))) % n;
    } else if (kind < 0.75) {
        // rings: state by distance, launching target waves
        if (len > rad) return -1;
        float width = 1.0 + floor(rnd(seed, salt + 6u) * 3.0);
        s = int(floor(len / width)) % n;
    } else {
        // static: a noise disc with a ragged edge
        if (len > rad * (0.85 + 0.3 * rndc(c, seed + 91u))) return -1;
        s = int(floor(rndc(c, seed * 7u + salt) * float(n))) % n;
    }
    return flip ? n - 1 - s : s;
}

vec4 simPass() {
    ivec2 c = ivec2(floor(gl_FragCoord.xy));
    Ctrl k = readCtrl();
    int g = 128 << k.level;
    if (c.x >= g || c.y >= g) return vec4(0.0, 0.0, 0.0, 1.0);
    ivec4 rule = ruleFor(k.m);
    int R = rule.x, T = rule.y, n = rule.z, hood = rule.w;
    int pass = PASSINDEX - 1;

    if (pass == 0 && k.level != k.prevLevel) {
        // Grid step: read the old grid at half or double resolution so the structures survive.
        ivec2 src = k.level > k.prevLevel ? c >> (k.level - k.prevLevel) : c << (k.prevLevel - k.level);
        vec4 v = texelFetch(simD, src, 0);
        if (v.a > 0.5) return v;
    }

    vec4 me = fetchPrev(c, g);
    if (me.a < 0.5) {
        float salt = fract(TIME * 0.0137) * 977.0;
        return written(int(floor(rndc(c, uint(salt)) * float(n))) % n, n);
    }
    int s = stateIn(me, n);

    if (pass == 1) {
        int st = -1;
        if ((k.flags & 8) != 0) st = stampState(c, g, n, uint(k.stampCtr) + 40000u * uint(k.m % 7 + 1), 100u);
        if ((k.flags & 4) != 0) {
            int bursts = int(floor(clamp(StampAmount, 0.0, 1.0) * 3.0 + 0.5));
            for (int i = 0; i < 3; i++) {
                if (i >= bursts) break;
                int t = stampState(c, g, n, uint(k.m), 200u + uint(i) * 16u);
                if (t >= 0) st = t;
            }
        }
        if (st >= 0) return written(st, n);
    }

    float dt = clamp(TIMEDELTA, 0.0, 0.1);
    float t0 = max(TIME - dt, 0.0);
    int due = int(floor(TIME * Speed_) - floor(t0 * Speed_));
    if (dt <= 0.0) due = 0;
    if (pass < due) {
        int nxt = (s + 1) % n;
        int count = 0;
        for (int j = -MAXR; j <= MAXR; j++) {
            if (abs(j) > R) continue;
            for (int i = -MAXR; i <= MAXR; i++) {
                if (abs(i) > R || (i == 0 && j == 0)) continue;
                if (hood == 1 && abs(i) + abs(j) > R) continue;
                count += (stateIn(fetchPrev(c + ivec2(i, j), g), n) == nxt) ? 1 : 0;
            }
        }
        if (count >= T) s = nxt;
    }
    return written(s, n);
}

vec3 hsv2rgb(vec3 c) {
    vec3 p = abs(fract(c.xxx + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
    return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y);
}

vec3 stateColor(int s, int n, int m) {
    int mode = int(floor(PaletteMode + 0.5));
    float t = float(s) / float(n);
    if (mode >= 1) {
        // The four cyclic_ca cosine palettes (periodic, so state n-1 -> 0 has no seam).
        vec3 a = vec3(0.5), b = vec3(0.5), d = vec3(0.0, 0.33, 0.67);
        if (mode == 2) { a = vec3(0.5, 0.3, 0.2); b = vec3(0.5, 0.4, 0.3); d = vec3(0.0, 0.1, 0.2); }
        else if (mode == 3) { a = vec3(0.35, 0.5, 0.55); b = vec3(0.35, 0.4, 0.4); d = vec3(0.55, 0.4, 0.3); }
        else if (mode == 4) { d = vec3(0.85, 0.2, 0.5); }
        return clamp(a + b * cos(6.28318530718 * (t + d + HueOffset)), 0.0, 1.0);
    }
    // Random palette per mutation: a rainbow wheel, a few random picks, or a one-hue ramp; sometimes state 0 is black.
    uint um = uint(m);
    float h0 = rnd(um, 41u) + HueOffset;
    float kind = rnd(um, 43u);
    bool black = rnd(um, 47u) < 0.3 && kind < 0.75;
    if (black && s == 0) return vec3(0.0);
    if (kind < 0.4) return hsv2rgb(vec3(h0 + t, 0.85, 1.0));
    if (kind < 0.75) {
        uint us = uint(s);
        return hsv2rgb(vec3(h0 + rnd(um * 31u + us, 53u) * 0.6, 0.55 + 0.45 * rnd(um * 31u + us, 59u),
                            0.65 + 0.35 * rnd(um * 31u + us, 61u)));
    }
    float tri = 1.0 - abs(2.0 * t - 1.0);
    return hsv2rgb(vec3(h0 + 0.08 * t, 0.7 + 0.25 * rnd(um, 67u), 0.12 + 0.88 * tri * tri));
}

vec3 cellColor(ivec2 c, int g, int n, int m) {
    c = ivec2(wrapG(c.x, g), wrapG(c.y, g));
    return stateColor(stateIn(texelFetch(simD, c, 0), n), n, m);
}

// Black is transparent: alpha follows the brightest channel (as in cyclic_ca).
vec4 blackToAlpha(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    float a = max(c.r, max(c.g, c.b));
    return vec4(c / max(a, 1e-4), a);
}

vec4 displayPass() {
    Ctrl k = readCtrl();
    int g = 128 << k.level;
    int n = ruleFor(k.m).z;
    float aspect = RENDERSIZE.x / RENDERSIZE.y;
    vec2 scale = aspect > 1.0 ? vec2(1.0, 1.0 / aspect) : vec2(aspect, 1.0);
    vec2 uv = (isf_FragNormCoord - 0.5) * scale + 0.5;       // square grid covers the frame
    vec2 gp = uv * float(g);
    float q = clamp(Quality, 0.0, 1.0);
    vec3 col;
    if (q < 0.34) {
        col = cellColor(ivec2(floor(gp)), g, n, k.m);          // crisp cells
    } else {
        vec2 h = gp - 0.5;
        ivec2 i0 = ivec2(floor(h));
        vec2 f = fract(h);
        if (q > 0.67) f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
        vec3 c00 = cellColor(i0, g, n, k.m);
        vec3 c10 = cellColor(i0 + ivec2(1, 0), g, n, k.m);
        vec3 c01 = cellColor(i0 + ivec2(0, 1), g, n, k.m);
        vec3 c11 = cellColor(i0 + ivec2(1, 1), g, n, k.m);
        col = mix(mix(c00, c10, f.x), mix(c01, c11, f.x), f.y);
    }
    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(lum), col, Saturation_) * Brightness_;
    col = clamp(col, 0.0, 1.0);
    if (!(col.r == col.r && col.g == col.g && col.b == col.b)) col = vec3(0.0);
    return blackToAlpha(col);
}

void main() {
    if (PASSINDEX == 0) gl_FragColor = ctrlPass();
    else if (PASSINDEX < 5) gl_FragColor = simPass();
    else gl_FragColor = displayPass();
}

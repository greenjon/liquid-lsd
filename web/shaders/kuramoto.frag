#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Kuramoto Field: a grid of coupled oscillators. Every cell holds a phase that turns at its own speed and pulls towards its neighbours' phases (the Kuramoto model). Coupling sweeps the picture from shimmering static through rotating spiral waves to the whole frame pulsing as one; Range couples cells further apart (patches of order and chaos side by side), Twist makes the waves travel, Entrain locks the field to the Drive clock (a beat-locked ramp in the stock default). Kicks punch new spiral cores and scrambled patches in.",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Simulation"
    ],
    "LSD_PHASES": {"PulsePhase": ["PulseRate"]},
    "INPUTS": [
        { "NAME": "Coupling", "LABEL": "Coupling", "TYPE": "float", "DEFAULT": 0.6, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Spread", "LABEL": "Spread", "TYPE": "float", "DEFAULT": 0.3, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Noise", "LABEL": "Noise", "TYPE": "float", "DEFAULT": 0.15, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Range", "LABEL": "Range", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Twist", "LABEL": "Twist", "TYPE": "float", "DEFAULT": 0.25, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Entrain", "LABEL": "Entrain", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Drive", "LABEL": "Drive", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "PulseRate", "LABEL": "Pulse Rate", "TYPE": "float", "DEFAULT": 0.0, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Speed", "LABEL": "Speed", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Kick", "LABEL": "Kick", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "KickSize", "LABEL": "Kick Size", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Reseed", "LABEL": "Reseed", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "GridMode", "LABEL": "Grid", "TYPE": "float", "DEFAULT": 1.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1, "LABELS": ["128", "256", "512"] },
        { "NAME": "View", "LABEL": "View", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1, "LABELS": ["Phase", "Pulse", "Defects", "Contours"] },
        { "NAME": "Bands", "LABEL": "Bands", "TYPE": "float", "DEFAULT": 1.0, "MIN": 1.0, "MAX": 4.0, "STEP": 1 },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1, "LABELS": ["Classic", "Ember", "Deep Sea", "Neon"] },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 }
    ],
    "PASSES": [
        { "TARGET": "ctrl", "PERSISTENT": true, "WIDTH": "2", "HEIGHT": "1" },
        { "TARGET": "phA", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { "TARGET": "phB", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { "TARGET": "phC", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { "TARGET": "phD", "PERSISTENT": true, "WIDTH": "512", "HEIGHT": "512" },
        { }
    ]
}
*/

// Inputs are normalized to 0..1 / -1..1; these remap them to the shader's working units (rad/s unless noted).
#define Coupling_ (Coupling*Coupling*36.0)     // K: pull towards the neighbours' mean phase
#define Spread_ (Spread*6.0)                   // spread of the natural frequencies around the mean
#define Noise_ (Noise*Noise*6.0)               // phase noise, rad per sqrt(s)
#define Range_ (1.0+Range*7.0)                 // coupling radius in cells (1 = the 8 nearest only)
#define Twist_ (Twist*1.45)                    // phase lag alpha, rad (Kuramoto-Sakaguchi)
#define Entrain_ (Entrain*Entrain*14.0)        // pull towards the Drive phase
#define Speed_ (0.15+Speed*2.85)               // simulated seconds per second
#define KickSize_ (0.05+KickSize*0.25)         // stamp radius, fraction of the grid
#define PULSE_HZ 1.5                           // Pulse Rate 1 = 1.5 turns a second
#define Saturation_ (Saturation*2.0)
#define Brightness_ (Brightness*2.0)

// The Kuramoto model (Kuramoto 1975) on a torus, with phase lag (Sakaguchi & Kuramoto 1986), nonlocal coupling
// (Kuramoto & Battogtokh 2002), noise and a global drive:
//   dtheta_i/dt = w_i + K/n sum_j [sin(theta_j - theta_i - a) + sin a] + F sin(D - theta_i) + noise
// It is simulated in the frame that turns with the drive: phi = theta - D. The common frequency (Drive, and the
// host-integrated PulsePhase) moves every cell alike, so it never enters the simulation and only rotates the
// colours in the display; the w_i are zero-mean. The "+ sin a" keeps a synchronised field from drifting with the
// lag. Phase is in turns throughout.
//
// Passes: ctrl (2x1 control state), phA..phD (four chained sub-steps on a 512x512 texture), display.
// ctrl texel 0: R,G = kick counter (16 bits), B = seed counter. texel 1: R = flags (1 last Kick level, 2 last
// Reseed level, 4 kicked this frame, 8 reseeded this frame), G = grid level + 4 x last frame's level.
// A = 1 on every written texel; A = 0 means never written (fresh or reallocated).
//
// Cells (RGBA8, toroidal over the active G x G corner, G = 128 << level): R,G = phase as 16 bits, B = local
// coherence |mean of e^(i theta)| over the cell and its 8 neighbours (for the Defects view), A = 1. The web stores
// FLOAT passes as RGBA8 when the browser lacks float targets, so every number here is 8-bit-safe; the phase is
// rounded stochastically, so slow drifts are not lost to the 1/65536-turn step.
// Each pass integrates a quarter of the frame's time (frame-rate independent), with the step capped for
// stability when the coupling is stiff.
const float TAU = 6.28318530718;
const int NL = 16;                             // nonlocal taps when Range > 1.5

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

struct Ctrl { int kick; int seed; int flags; int level; int prevLevel; bool fresh; };

Ctrl readCtrl() {
    vec4 a = texelFetch(ctrl, ivec2(0, 0), 0);
    vec4 b = texelFetch(ctrl, ivec2(1, 0), 0);
    Ctrl k;
    k.fresh = a.a < 0.5 || b.a < 0.5;
    k.kick = byteOf(a.r) + 256 * byteOf(a.g);
    k.seed = byteOf(a.b);
    k.flags = byteOf(b.r);
    int g = byteOf(b.g);
    k.level = g % 4;
    k.prevLevel = (g / 4) % 4;
    return k;
}

int gridLevel() { return clamp(int(floor(GridMode + 0.5)), 0, 2); }

vec4 ctrlPass() {
    Ctrl k = readCtrl();
    bool kOn = Kick > 0.5;
    bool rOn = Reseed > 0.5;
    int kick = k.kick, seed = k.seed;
    bool kicked = false, reseeded = false;
    if (k.fresh) {
        seed = int(floor(fract(sin(TIME * 12.9898 + 7.3) * 43758.5453) * 255.0));
        kick = seed * 97;
    } else {
        kicked = kOn && (k.flags & 1) == 0;
        reseeded = rOn && (k.flags & 2) == 0;
        if (kicked) kick = (kick + 1) % 65536;
        if (reseeded) seed = (seed + 1) % 256;
    }
    int level = gridLevel();
    int prevLevel = k.fresh ? level : k.level;
    int flags = (kOn ? 1 : 0) + (rOn ? 2 : 0) + (kicked ? 4 : 0) + (reseeded ? 8 : 0);
    if (int(gl_FragCoord.x) == 0) return vec4(float(kick % 256), float(kick / 256), float(seed), 255.0) / 255.0;
    return vec4(float(flags), float(level + 4 * prevLevel), 0.0, 255.0) / 255.0;
}

// Natural frequency of a cell, zero-mean, about -1..1: half a smooth field (eight blobs across the grid, so
// faster patches become pacemakers that send out target waves), half per-cell grain.
float vnoiseG(vec2 p, int period, uint salt) {
    ivec2 i = ivec2(floor(p));
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    ivec2 i1 = i + 1;
    i = ivec2(wrapG(i.x, period), wrapG(i.y, period));
    i1 = ivec2(wrapG(i1.x, period), wrapG(i1.y, period));
    return mix(mix(rndc(i, salt), rndc(ivec2(i1.x, i.y), salt), f.x),
               mix(rndc(ivec2(i.x, i1.y), salt), rndc(i1, salt), f.x), f.y);
}
float natFreq(ivec2 c, int g, int seed) {
    uint s = uint(seed) * 7919u + 13u;
    float smoothPart = vnoiseG(vec2(c) * (8.0 / float(g)), 8, s) * 2.0 - 1.0;
    float grain = rndc(c, s + 101u) + rndc(c, s + 211u) - 1.0;
    return 0.6 * smoothPart + 0.4 * grain;
}

float phaseOf(vec4 v) { return float(byteOf(v.r) * 256 + byteOf(v.g)) / 65536.0; }

vec4 written(float phi, float coh, ivec2 c, uint salt) {
    float u = fract(phi) * 65536.0;
    int p = int(floor(u + rndc(c, salt)));      // stochastic rounding
    p = ((p % 65536) + 65536) % 65536;
    return vec4(float(p / 256), float(p % 256), floor(clamp(coh, 0.0, 1.0) * 255.0 + 0.5), 255.0) / 255.0;
}

vec4 fetchPrev(ivec2 c, int g) {
    c = ivec2(wrapG(c.x, g), wrapG(c.y, g));
    if (PASSINDEX == 1) return texelFetch(phD, c, 0);
    if (PASSINDEX == 2) return texelFetch(phA, c, 0);
    if (PASSINDEX == 3) return texelFetch(phB, c, 0);
    return texelFetch(phC, c, 0);
}

// Kick stamp: a spiral core (phase winds once or twice around a point), a core pair of opposite winding, or a
// scrambled disc (new defects). Returns false outside the stamp, else true with the new phase in ph.
bool stampPhase(ivec2 c, int g, uint seed, float base, out float ph) {
    ph = base;
    vec2 centre = vec2(rnd(seed, 1u), rnd(seed, 2u)) * float(g);
    float rad = float(g) * KickSize_ * (0.6 + 0.8 * rnd(seed, 3u));
    vec2 d = vec2(c) + 0.5 - centre;
    d -= float(g) * floor(d / float(g) + 0.5);   // toroidal
    // Ragged edge: the outer quarter is stamped with falling probability, so the disc leaves no circular seam.
    float edge = smoothstep(rad, rad * 0.75, length(d));
    if (rndc(c, seed + 77u) >= edge) return false;
    float kind = rnd(seed, 4u);
    float sgn = rnd(seed, 5u) < 0.5 ? -1.0 : 1.0;
    if (kind < 0.45) {
        float wind = rnd(seed, 6u) < 0.3 ? 2.0 : 1.0;
        ph = base + sgn * wind * atan(d.y, d.x) / TAU;
        return true;
    }
    if (kind < 0.7) {
        vec2 off = vec2(rad * 0.35, 0.0);
        ph = base + sgn * (atan(d.y - off.y, d.x - off.x) - atan(d.y + off.y, d.x + off.x)) / TAU;
        return true;
    }
    ph = rndc(c, seed * 31u + 7u);
    return true;
}

vec4 simPass() {
    ivec2 c = ivec2(floor(gl_FragCoord.xy));
    Ctrl k = readCtrl();
    int g = 128 << k.level;
    if (c.x >= g || c.y >= g) return vec4(0.0, 0.0, 0.0, 1.0);
    int pass = PASSINDEX - 1;
    uint tsalt = floatBitsToUint(TIME) * 3u + uint(pass);

    if (pass == 0 && k.level != k.prevLevel) {
        // Grid step: read the old grid at half or double resolution so the waves survive.
        ivec2 src = k.level > k.prevLevel ? c >> (k.level - k.prevLevel) : c << (k.prevLevel - k.level);
        vec4 v = texelFetch(phD, src, 0);
        if (v.a > 0.5) return v;
    }

    vec4 me = fetchPrev(c, g);
    if (me.a < 0.5 || (pass == 0 && (k.flags & 8) != 0)) {
        return written(rndc(c, tsalt + 17u), 0.0, c, tsalt);
    }
    float phi = phaseOf(me);

    if (pass == 1 && (k.flags & 4) != 0) {
        float st;
        if (stampPhase(c, g, uint(k.kick) * 2654435761u + uint(k.seed), phi, st)) return written(st, 0.0, c, tsalt);
    }

    float a = Twist_;
    float sa = sin(a);
    float s = 0.0;
    float n = 0.0;
    vec2 z = vec2(cos(TAU * phi), sin(TAU * phi));
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            if (i == 0 && j == 0) continue;
            float pj = phaseOf(fetchPrev(c + ivec2(i, j), g));
            float d = TAU * (pj - phi);
            s += sin(d - a) + sa;
            z += vec2(cos(TAU * pj), sin(TAU * pj));
            n += 1.0;
        }
    }
    float R = Range_;
    if (R > 1.5) {
        // Nonlocal taps on a sunflower ring from 1.5 to R cells, turned per cell so the lattice leaves no pattern.
        float rot = rndc(c, 404u) * TAU;
        for (int t = 0; t < NL; t++) {
            float r = mix(1.5, R, sqrt((float(t) + 0.5) / float(NL)));
            float ang = float(t) * 2.39996323 + rot;
            ivec2 o = ivec2(floor(r * vec2(cos(ang), sin(ang)) + 0.5));
            float pj = phaseOf(fetchPrev(c + o, g));
            s += sin(TAU * (pj - phi) - a) + sa;
            n += 1.0;
        }
    }
    float coh = length(z) / 9.0;

    float K = Coupling_;
    float F = Entrain_;
    float dt = clamp(TIMEDELTA, 0.0, 0.1) * Speed_ * 0.25;
    dt = min(dt, 0.5 / (K * (1.0 + 2.0 * sa) + F + 1e-3));
    float w = Spread_ * natFreq(c, g, k.seed);
    float dphi = w + K * s / n - F * sin(TAU * phi);
    // Gaussian noise (Box-Muller), scaled by sqrt(dt) as for a Wiener process.
    float u1 = max(rndc(c, tsalt * 5u + 1u), 1e-6);
    float u2 = rndc(c, tsalt * 5u + 2u);
    float gauss = sqrt(-2.0 * log(u1)) * cos(TAU * u2);
    phi += (dphi * dt + Noise_ * sqrt(dt) * gauss) / TAU;
    if (!(phi == phi)) phi = 0.0;
    return written(phi, coh, c, tsalt + 3u);
}

vec3 hsv2rgb(vec3 c) {
    vec3 p = abs(fract(c.xxx + vec3(1.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0);
    return c.z * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), c.y);
}

// The cyclic_ca cosine palettes: periodic, so a phase that wraps leaves no seam.
vec3 palette(float t) {
    int mode = clamp(int(floor(PaletteMode + 0.5)), 0, 3);
    vec3 a = vec3(0.5), b = vec3(0.5), d = vec3(0.0, 0.33, 0.67);
    if (mode == 1) { a = vec3(0.5, 0.3, 0.2); b = vec3(0.5, 0.4, 0.3); d = vec3(0.0, 0.1, 0.2); }
    else if (mode == 2) { a = vec3(0.35, 0.5, 0.55); b = vec3(0.35, 0.4, 0.4); d = vec3(0.55, 0.4, 0.3); }
    else if (mode == 3) { d = vec3(0.85, 0.2, 0.5); }
    return clamp(a + b * cos(TAU * (t + d)), 0.0, 1.0);
}

// A cell as (cos, sin, coherence).
vec3 cellAt(ivec2 c, int g) {
    c = ivec2(wrapG(c.x, g), wrapG(c.y, g));
    vec4 v = texelFetch(phD, c, 0);
    float p = phaseOf(v);
    return vec3(cos(TAU * p), sin(TAU * p), v.b);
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
    float aspect = RENDERSIZE.x / RENDERSIZE.y;
    vec2 scale = aspect > 1.0 ? vec2(1.0, 1.0 / aspect) : vec2(aspect, 1.0);
    vec2 uv = (isf_FragNormCoord - 0.5) * scale + 0.5;       // square grid covers the frame
    vec2 h = uv * float(g) - 0.5;
    ivec2 i0 = ivec2(floor(h));
    vec2 f = fract(h);
    f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    int view = clamp(int(floor(View + 0.5)), 0, 3);
    vec3 c00 = cellAt(i0, g);
    vec3 c10 = cellAt(i0 + ivec2(1, 0), g);
    vec3 c01 = cellAt(i0 + ivec2(0, 1), g);
    vec3 c11 = cellAt(i0 + ivec2(1, 1), g);
    vec3 cv = mix(mix(c00, c10, f.x), mix(c01, c11, f.x), f.y);
    // Interpolate the phase as a unit vector, so it never jumps where it wraps.
    float phi = atan(cv.y, cv.x) / TAU;
    float coh = cv.z;
    float theta = phi + Drive + PulsePhase * PULSE_HZ;
    float bands = clamp(floor(Bands + 0.5), 1.0, 4.0);
    float t = fract(theta * bands);
    vec3 col;
    if (view == 0) {
        col = palette(t + HueOffset);
    } else if (view == 1) {
        // Fireflies: each cell flashes as its phase passes zero, tinted by the smooth part of its natural
        // frequency (the same field the simulation uses, sampled at the pixel; the per-cell grain is left out).
        float fq = vnoiseG(h * (8.0 / float(g)), 8, uint(k.seed) * 7919u + 13u) * 2.0 - 1.0;
        float flash = pow(0.5 + 0.5 * cos(TAU * t), 3.0);
        col = palette(HueOffset + 0.35 * fq) * (0.04 + 0.96 * flash);
    } else if (view == 2) {
        // Defects: phase colour fading to black where neighbours disagree (spiral cores, turbulence).
        float m = smoothstep(0.7, 0.985, coh);
        col = palette(t + HueOffset) * m * sqrt(m);
    } else {
        // Contours: thin lines along equal phase, the wave fronts, coloured by coherence.
        float wv = length(fwidth(cv.xy)) / TAU * bands;
        float d = abs(fract(theta * bands * 3.0 + 0.5) - 0.5) / 3.0;
        float line = 1.0 - smoothstep(wv * 0.6, wv * 1.8 + 1e-4, d);
        col = palette(HueOffset + 0.5 * coh + 0.25 * t) * (line + 0.25 * exp(-d * 60.0));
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

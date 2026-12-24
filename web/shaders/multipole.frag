#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Multipole Flow: the field lines of a ring of poles, each a source or a sink with a swirl (the flow of a 2D multipole). Dashes and dots march along the lines with the flow, coloured ink sprays from the poles and is carried off in streaks that spiral into the sinks, and Order tears the perfect N-fold symmetry apart: the poles wander, the swirls wobble and the ink churns. Flip reverses the whole flow (every 2 bars in the stock default).",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Geometry"
    ],
    "LSD_PHASES": {"SpinPhase": ["Spin"], "FlowPhase": ["Flow"], "WanderPhase": ["Wander"]},
    "INPUTS": [
        { "NAME": "Poles", "LABEL": "Poles", "TYPE": "float", "DEFAULT": 6.0, "MIN": 2.0, "MAX": 12.0, "STEP": 1 },
        { "NAME": "Pattern", "LABEL": "Pattern", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1, "LABELS": ["Alternating", "Same", "Pairs"] },
        { "NAME": "Layout", "LABEL": "Layout", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1, "LABELS": ["Ring", "Two Rings", "Ring + Centre"] },
        { "NAME": "Radius", "LABEL": "Radius", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Swirl", "LABEL": "Swirl", "TYPE": "float", "DEFAULT": 0.3, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Order", "LABEL": "Order", "TYPE": "float", "DEFAULT": 0.75, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Wander", "LABEL": "Wander", "TYPE": "float", "DEFAULT": 0.3, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Spin", "LABEL": "Spin", "TYPE": "float", "DEFAULT": 0.15, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Flip", "LABEL": "Flip", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Lines", "LABEL": "Lines", "TYPE": "float", "DEFAULT": 12.0, "MIN": 4.0, "MAX": 32.0, "STEP": 1 },
        { "NAME": "Dashes", "LABEL": "Dashes", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Flow", "LABEL": "Flow", "TYPE": "float", "DEFAULT": 0.4, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "DashLength", "LABEL": "Dash Length", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Rings", "LABEL": "Rings", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "LineWidth", "LABEL": "Line Width", "TYPE": "float", "DEFAULT": 0.3, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Ink", "LABEL": "Ink", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Trail", "LABEL": "Trail", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Kick", "LABEL": "Kick", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Color", "LABEL": "Colour", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1, "LABELS": ["Spectrum", "Ember", "Deep Sea", "Neon"] },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 }
    ],
    "PASSES": [
        { "TARGET": "poles", "WIDTH": "32", "HEIGHT": "2" },
        { "TARGET": "ink", "PERSISTENT": true, "WIDTH": "1024", "HEIGHT": "1024" },
        { }
    ]
}
*/

// Inputs are normalized to 0..1 / -1..1; these remap them to the shader's working units. Coordinates: z, with the
// frame's half-height = 1 and the centre at 0.
#define Radius_ (0.25+Radius*0.75)          // ring radius
#define Swirl_ (Swirl*2.5)                  // b: imaginary part of every charge (spiral tightness)
#define Chaos_ (1.0-Order)
#define Dashes_ (1.5+Dashes*10.0)           // dashes per e-fold of distance from a lone pole
#define LineW_ (0.6+LineWidth*2.2)          // line half-width, px
#define Trail_ (0.25+Trail*Trail*5.0)       // ink fade time constant, s
#define SPIN_TURNS 0.1                      // Spin 1 = a tenth of a turn a second
#define FLOW_DASHES 1.2                     // Flow 1 = 1.2 dash periods a second
#define INK_EXT 1.8                         // the ink texture covers [-INK_EXT, INK_EXT]^2 (frames up to 1.8:1 fill)
#define MAXP 25                             // two rings of 12, or a ring of 12 + centre
#define Saturation_ (Saturation*2.0)
#define Brightness_ (Brightness*2.0)

// The complex potential of the poles: W(z) = sum_k q_k log(z - p_k), q_k = s_k (1 + i b_k), s_k = +-1.
//   psi   = Im W = sum s_k (theta_k + b_k ln r_k)   streamlines. The theta part jumps by 2 pi s_k at the atan cut, so
//           lines every 2 pi / L (whole L) are seamless, and so is the line index mod L.
//   phi_a = sum s_k ln r_k                           the potential without the swirl term: single valued (no cut) and
//           rising along the flow, so dashes cut from it march with the flow and stay seamless for any swirl.
// Velocity = grad phi = conj(W'), W' = sum q_k / (z - p_k); |grad psi| = |W'|. Every width is worked out from these
// analytic gradients (fwidth would spike at the cuts). Real parts stay +-1 whatever Order does, or the seams return.
//
// Passes: poles (32 x 2, every frame: each pole's position, swirl and sign, worked out once instead of per pixel),
// ink (1024 x 1024 persistent RGBA8), display. The pole table is RGBA8 (the web may store FLOAT passes as 8 bits):
// texel (k, 0) = x, y as 16 bits each over [-3, 3]; texel (k, 1) = b as 16 bits over [-6, 6], sign in B.
const float TAU = 6.28318530718;

uint hashu(uint x) {
    x ^= x >> 16; x *= 0x7feb352du;
    x ^= x >> 15; x *= 0x846ca68bu;
    x ^= x >> 16;
    return x;
}
float rnd(uint a, uint b) { return float(hashu(a * 0x9E3779B9u ^ hashu(b + 0x632BE5ABu)) >> 8) / 16777216.0; }
float rndc(ivec2 c, uint salt) { return rnd(uint(c.x) * 73856093u ^ uint(c.y) * 19349663u, salt); }

int ringCount() { return clamp(int(floor(Poles + 0.5)), 2, 12); }
int layoutMode() { return clamp(int(floor(Layout + 0.5)), 0, 2); }
int poleTotal() {
    int n = ringCount();
    int l = layoutMode();
    return l == 1 ? 2 * n : (l == 2 ? n + 1 : n);
}

float patternSign(int k) {
    int pat = clamp(int(floor(Pattern + 0.5)), 0, 2);
    if (pat == 1) return 1.0;
    if (pat == 2) return ((k / 2) % 2) == 0 ? 1.0 : -1.0;
    return (k % 2) == 0 ? 1.0 : -1.0;
}

// Pole k: position, sign s and swirl b. Order 1 is the exact ring; lower, each pole wanders on its own pair of
// sines (WanderPhase) and its swirl wobbles.
void computePole(int k, int n, out vec2 p, out float s, out float b) {
    int l = layoutMode();
    float spin = SpinPhase * SPIN_TURNS * TAU;
    float flip = Flip > 0.5 ? -1.0 : 1.0;
    uint uk = uint(k);
    float w = WanderPhase;
    float c = Chaos_;
    b = Swirl_ + c * 1.4 * sin(w * (0.7 + 0.8 * rnd(uk, 3u)) + TAU * rnd(uk, 4u));
    if (l == 2 && k == n) {                                   // centre pole
        p = c * 0.3 * Radius_ * vec2(sin(w * 0.83 + 1.0), sin(w * 0.67 + 2.0));
        s = flip;
        return;
    }
    bool inner = l == 1 && k >= n;
    int j = inner ? k - n : k;
    float r = inner ? Radius_ * 0.5 : Radius_;
    float a = TAU * float(j) / float(n) + (inner ? TAU * 0.5 / float(n) - spin : spin);
    p = r * vec2(cos(a), sin(a));
    p += c * 0.45 * Radius_ * vec2(sin(w * (0.6 + 0.8 * rnd(uk, 1u)) + TAU * rnd(uk, 5u)),
                                   sin(w * (0.6 + 0.8 * rnd(uk, 2u)) + TAU * rnd(uk, 6u)));
    s = patternSign(j) * (inner ? -1.0 : 1.0) * flip;
}

vec2 enc16(float v, float lo, float hi) {
    float t = floor(clamp((v - lo) / (hi - lo), 0.0, 1.0) * 65535.0 + 0.5);
    return vec2(floor(t / 256.0), mod(t, 256.0)) / 255.0;
}
float dec16(vec2 e, float lo, float hi) {
    vec2 bytes = floor(e * 255.0 + 0.5);
    return lo + (hi - lo) * (bytes.x * 256.0 + bytes.y) / 65535.0;
}

vec4 polesPass() {
    ivec2 c = ivec2(floor(gl_FragCoord.xy));
    vec2 p; float s, b;
    computePole(min(c.x, MAXP - 1), ringCount(), p, s, b);
    if (c.y == 0) return vec4(enc16(p.x, -3.0, 3.0), enc16(p.y, -3.0, 3.0));
    return vec4(enc16(b, -6.0, 6.0), s > 0.0 ? 1.0 : 0.0, 1.0);
}

void pole(int k, out vec2 p, out float s, out float b) {
    vec4 a = texelFetch(poles, ivec2(k, 0), 0);
    vec4 e = texelFetch(poles, ivec2(k, 1), 0);
    p = vec2(dec16(a.rg, -3.0, 3.0), dec16(a.ba, -3.0, 3.0));
    b = dec16(e.rg, -6.0, 6.0);
    s = e.b > 0.5 ? 1.0 : -1.0;
}

struct Field { float psi; float phi; vec2 dW; vec2 gphi; float eye; };

Field field(vec2 z, float px) {
    Field f;
    f.psi = 0.0; f.phi = 0.0; f.dW = vec2(0.0); f.gphi = vec2(0.0); f.eye = 0.0;
    int total = poleTotal();
    for (int k = 0; k < MAXP; k++) {
        if (k >= total) break;
        vec2 p; float s, b;
        pole(k, p, s, b);
        vec2 d = z - p;
        float r2 = dot(d, d) + 1e-7;
        float lr = 0.5 * log(r2);
        f.psi += s * (atan(d.y, d.x) + b * lr);
        f.phi += s * lr;
        // q / (z - p) = q conj(d) / r2, q = s (1, b)
        f.dW += s * vec2(d.x + b * d.y, b * d.x - d.y) / r2;
        f.gphi += s * d / r2;
        // The eye: a thin ring round every pole.
        float rr = sqrt(r2);
        f.eye = max(f.eye, 1.0 - smoothstep(0.5, 1.5, abs(rr - 0.035) / px));
    }
    return f;
}

// Velocity of the flow at z (no atan or log: the ink pass needs only this).
vec2 velocity(vec2 z) {
    int total = poleTotal();
    vec2 v = vec2(0.0);
    for (int k = 0; k < MAXP; k++) {
        if (k >= total) break;
        vec2 p; float s, b;
        pole(k, p, s, b);
        vec2 d = z - p;
        float r2 = dot(d, d) + 1e-5;
        v += s * vec2(d.x + b * d.y, d.y - b * d.x) / r2;    // conj(q / (z - p))
    }
    return v;
}

// The cyclic_ca cosine palettes; Spectrum is the full hue wheel.
vec3 palette(float t) {
    int mode = clamp(int(floor(PaletteMode + 0.5)), 0, 3);
    vec3 a = vec3(0.5), b = vec3(0.5), d = vec3(0.0, 0.33, 0.67);
    if (mode == 1) { a = vec3(0.5, 0.3, 0.2); b = vec3(0.5, 0.4, 0.3); d = vec3(0.0, 0.1, 0.2); }
    else if (mode == 2) { a = vec3(0.35, 0.5, 0.55); b = vec3(0.35, 0.4, 0.4); d = vec3(0.55, 0.4, 0.3); }
    else if (mode == 3) { d = vec3(0.85, 0.2, 0.5); }
    return clamp(a + b * cos(TAU * (t + d)), 0.0, 1.0);
}

// Ink: advected by the flow, fading, sprayed from the poles as single-texel speckles that the flow draws into streaks.
vec4 inkPass() {
    ivec2 c = ivec2(floor(gl_FragCoord.xy));
    vec2 uv = gl_FragCoord.xy / RENDERSIZE;
    vec2 z = (uv * 2.0 - 1.0) * INK_EXT;
    float dt = clamp(TIMEDELTA, 0.0, 0.1);
    uint salt = floatBitsToUint(TIME) * 7u + 11u;

    vec2 v = velocity(z);
    float sp = length(v);
    v *= 1.0 / (1.0 + 0.35 * sp);                            // soft cap near the poles
    // Turbulence with Order down: the curl of a drifting sine field (divergence free, so it churns without clumping).
    float c2 = Chaos_;
    if (c2 > 0.001) {
        float t = WanderPhase;
        vec2 q = z * 2.3 + vec2(t * 0.7, -t * 0.5);
        vec2 q2 = z * 4.1 + vec2(-t * 0.9, t * 0.6) + 1.7;
        // psi_n = sin(q.x) sin(q.y) + 0.5 sin(q2.x) sin(q2.y); velocity (d/dy, -d/dx)
        vec2 tv = vec2(2.3 * sin(q.x) * cos(q.y) + 0.5 * 4.1 * sin(q2.x) * cos(q2.y),
                       -(2.3 * cos(q.x) * sin(q.y) + 0.5 * 4.1 * cos(q2.x) * sin(q2.y)));
        v += tv * c2 * 0.35;
    }
    vec2 disp = v * Flow * dt * 0.6;
    vec3 prev = texture(ink, uv - disp / (2.0 * INK_EXT)).rgb;
    // Exponential fade plus a small linear one, so the dim haze that bilinear resampling leaves goes while bright
    // streaks stay.
    vec3 col = max(prev * exp(-dt / Trail_) - dt * 0.05, 0.0);
    col += (rndc(c, salt) - 0.5) / 255.0;                     // dither, so slow fades do not stall at 8 bits

    int total = poleTotal();
    float burst = Ink * (0.06 + 0.2 * Kick);                 // speckles per texel per 60 Hz frame at a pole
    float reach = 0.06 + 0.06 * Kick;
    for (int k = 0; k < MAXP; k++) {
        if (k >= total) break;
        vec2 p; float s, b;
        pole(k, p, s, b);
        float r = length(z - p);
        if (r < 0.012) { col = vec3(0.0); continue; }         // the pole itself swallows ink
        if (r > 6.0 * reach) continue;
        float prob = burst * exp(-r / reach) * dt * 60.0;
        if (rndc(c, salt + uint(k) * 131u) < prob) {
            // Hue runs fast with time, so each streak is a little spectrum from its head back to its tail.
            float hue = float(k) / float(total) + 0.1 * rndc(c, salt + 5u) + HueOffset + 0.6 * TIME;
            col = max(col, palette(hue));
        }
    }
    col = clamp(col, 0.0, 1.0);
    if (!(col.r == col.r && col.g == col.g && col.b == col.b)) col = vec3(0.0);
    return vec4(col, 1.0);
}

// Black is transparent: alpha follows the brightest channel (as in cyclic_ca).
vec4 blackToAlpha(vec3 c) {
    c = clamp(c, 0.0, 1.0);
    float a = max(c.r, max(c.g, c.b));
    return vec4(c / max(a, 1e-4), a);
}

vec4 displayPass() {
    // isf_FragNormCoord, not gl_FragCoord: it carries the deck's Zoom and Rotate. px is one pixel in field units at that zoom.
    vec2 z = (isf_FragNormCoord - 0.5) * vec2(RENDERSIZE.x / RENDERSIZE.y, 1.0) * 2.0;
    float px = max(length(dFdx(z)), 1e-6);
    Field f = field(z, px);
    float L = clamp(floor(Lines + 0.5), 4.0, 32.0);
    float gpsi = max(length(f.dW), 1e-6);
    float gphi = max(length(f.gphi), 1e-6);
    float w = LineW_;

    // Streamlines: one every 2 pi / L of psi.
    float u = f.psi * L / TAU;
    float spacing = (TAU / L) / gpsi / px;                   // px between neighbouring lines here
    float dl = abs(fract(u + 0.5) - 0.5) * spacing;           // px to the nearest line
    // Integer wrap: mod() of floats may return L instead of 0, which gave one line two styles across a pole's cut.
    int Li = int(L);
    int line = ((int(floor(u + 0.5)) % Li) + Li) % Li;
    float idx = float(line);
    uint li = uint(line);
    float h1 = rnd(li, 21u), h2 = rnd(li, 22u), h3 = rnd(li, 23u), h4 = rnd(li, 24u);
    float pack = smoothstep(1.5 * w + 1.0, 4.0 * w + 4.0, spacing); // lines that pack tighter than a few px fade out

    // Along the line: dashes (45%), dots (35%) or a faint solid line (20%), each line its own speed and offset.
    float dmult = h1 < 0.45 ? 1.0 : (h1 < 0.8 ? 2.5 : 1.0);
    float vAlong = f.phi * Dashes_ * dmult - FlowPhase * FLOW_DASHES * (0.75 + 0.5 * h2) * dmult + h3;
    float period = 1.0 / (Dashes_ * dmult) / gphi / px;      // px per dash period here
    float fa = fract(vAlong);
    float mark;
    if (h1 < 0.45) {
        float duty = 0.2 + 0.6 * DashLength;
        float inside = min(fa, duty - fa) * period;           // px inside the dash (negative outside)
        float across = 1.0 - smoothstep(w - 0.5, w + 0.5, dl);
        mark = across * clamp(inside + 0.5, 0.0, 1.0);
        mark = mix(across * duty, mark, smoothstep(3.0, 8.0, period)); // dashes too fine to draw: their average
    } else if (h1 < 0.8) {
        float along = abs(fa - 0.5) * period;
        float rad = w * 1.5;
        float dotm = 1.0 - smoothstep(rad - 0.5, rad + 0.5, length(vec2(dl, along)));
        mark = mix((1.0 - smoothstep(w - 0.5, w + 0.5, dl)) * 0.3, dotm, smoothstep(2.5 * rad, 4.0 * rad, period));
    } else {
        mark = (1.0 - smoothstep(w * 0.6 - 0.5, w * 0.6 + 0.5, dl)) * 0.35;
    }
    mark *= pack;
    vec3 lineCol = h4 < Color ? palette(idx / L + HueOffset + 0.15 * h2) : vec3(0.55 + 0.45 * h3);
    vec3 col = lineCol * mark;

    // Equipotential rings: dotted contours of phi_a, every half e-fold, dots spaced by the streamlines.
    if (Rings > 0.001) {
        float rs = 0.5 / gphi / px;                            // px between rings
        float dr = abs(fract(f.phi * 2.0 + 0.5) - 0.5) * rs;
        float ds = abs(fract(f.psi * L * 2.0 / TAU) - 0.5) * spacing * 0.5;
        float dotR = 0.9 + 0.5 * w;
        float rd = 1.0 - smoothstep(dotR - 0.5, dotR + 0.5, length(vec2(dr, ds)));
        rd *= smoothstep(3.0, 8.0, rs) * smoothstep(2.0, 5.0, spacing * 0.5);
        col += vec3(0.8) * rd * Rings;
    }

    col += vec3(0.9) * f.eye;

    // Ink, sampled where this pixel sits in the ink square.
    vec2 iuv = z / (2.0 * INK_EXT) + 0.5;
    if (all(greaterThanEqual(iuv, vec2(0.0))) && all(lessThanEqual(iuv, vec2(1.0)))) {
        vec3 ik = texture(ink, iuv).rgb;
        ik = min(ik * ik * 2.5, 1.0);                          // contrast: streaks stay bright, the resampling haze drops
        col = col + ik * (1.0 - 0.5 * col);
    }

    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(lum), col, Saturation_) * Brightness_;
    col = clamp(col, 0.0, 1.0);
    if (!(col.r == col.r && col.g == col.g && col.b == col.b)) col = vec3(0.0);
    return blackToAlpha(col);
}

void main() {
    if (PASSINDEX == 0) gl_FragColor = polesPass();
    else if (PASSINDEX == 1) gl_FragColor = inkPass();
    else gl_FragColor = displayPass();
}

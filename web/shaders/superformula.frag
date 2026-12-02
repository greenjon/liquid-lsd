#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Gielis superformula: one organic shape (circle, polygon, star, flower, starfish, pinched blob) drawn as 1 to 12 nested echo copies that grow out of the centre, each a little behind in time. Symmetry crossfades between whole lobe counts, or runs free with its seam showing (Broken). Spike, Pinch and Bulge set the three exponents; fill, outline or glow.",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Geometric"
    ],
    "LSD_PHASES": {"RotPhase": ["RotateSpeed"], "MorphPhase": ["MorphSpeed"], "FlowPhase": ["FlowSpeed"]},
    "INPUTS": [
        { "NAME": "Symmetry", "LABEL": "Symmetry", "TYPE": "float", "DEFAULT": 5.0, "MIN": 1.0, "MAX": 16.0 },
        { "NAME": "Broken", "LABEL": "Broken", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0, "STEP": 1 },
        { "NAME": "Spike", "LABEL": "Spike", "TYPE": "float", "DEFAULT": 0.55, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Pinch", "LABEL": "Pinch", "TYPE": "float", "DEFAULT": 0.68, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Bulge", "LABEL": "Bulge", "TYPE": "float", "DEFAULT": 0.42, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Link", "LABEL": "Link", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0, "STEP": 1 },
        { "NAME": "Stretch", "LABEL": "Stretch", "TYPE": "float", "DEFAULT": 0.0, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Rings", "LABEL": "Rings", "TYPE": "float", "DEFAULT": 5.0, "MIN": 1.0, "MAX": 12.0, "STEP": 1 },
        { "NAME": "RingSpacing", "LABEL": "Ring Spacing", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "RingLag", "LABEL": "Ring Lag", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "FlowSpeed", "LABEL": "Flow Speed", "TYPE": "float", "DEFAULT": 0.25, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "RotateSpeed", "LABEL": "Rotate Speed", "TYPE": "float", "DEFAULT": 0.15, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Morph", "LABEL": "Morph", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "MorphSpeed", "LABEL": "Morph Speed", "TYPE": "float", "DEFAULT": 0.3, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Size", "LABEL": "Size", "TYPE": "float", "DEFAULT": 0.7, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Thickness", "LABEL": "Thickness", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "ColorMethod", "LABEL": "Style", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1 },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1 },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.85, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Quality", "LABEL": "Quality", "TYPE": "float", "DEFAULT": 0.3, "MIN": 0.0, "MAX": 1.0 }
    ]
}
*/

// Superformula (Gielis 2003): r(phi) = ( |cos(m phi/4) / a|^n2 + |sin(m phi/4) / b|^n3 )^(-1/n1).
// Inputs are normalized to 0..1 / -1..1; the exponents are log-mapped because the shape changes most
// near the low end. Radii are handled in log2 space and normalised so no setting overflows.

const float TAU = 6.28318530717958647692;
const float PI = 3.14159265358979323846;
const float HALF_PI = 1.57079632679489661923;
const int MAXR = 12;

#define Size_ (0.12 + Size * 0.36)
#define Brightness_ (Brightness * 2.0)

// Exponents and aspect for one copy. n = (n1, n2, n3), ab = (a, b).
struct Shape { vec3 n; vec2 ab; vec3 norm; };

// log2 of the raw radius at superformula angle x (= m phi / 4); clamped so tiny sums never overflow.
float lr(float x, vec3 n, vec2 ab) {
    float c = pow(max(abs(cos(x)) / ab.x, 1e-6), n.y);
    float s = pow(max(abs(sin(x)) / ab.y, 1e-6), n.z);
    return clamp(-log2(max(c + s, 1e-12)) / n.x, -24.0, 24.0);
}

Shape makeShape(float spike, float pinch, float bulge) {
    Shape sh;
    float n1 = exp(mix(log(12.0), log(0.15), clamp(spike, 0.0, 1.0)));
    float n2 = exp(mix(log(16.0), log(0.25), clamp(pinch, 0.0, 1.0)));   // 0.5 -> 2
    float n3 = Link >= 0.5 ? n2 : exp(mix(log(0.25), log(16.0), clamp(bulge, 0.0, 1.0)));
    sh.n = vec3(n1, n2, n3);
    float a = exp2(Stretch * 0.8);
    sh.ab = vec2(a, 1.0 / a);
    // r(0), r(pi/2) are the lobe tip / valley ends, r(pi/4) the middle; the largest scales the shape to 1.
    float l0 = lr(0.0, sh.n, sh.ab);
    float l1 = lr(HALF_PI * 0.5, sh.n, sh.ab);
    float l2 = lr(HALF_PI, sh.n, sh.ab);
    sh.norm = vec3(l0, l2, max(l0, max(l1, l2)));
    return sh;
}

// Normalised radius at polar angle phi for lobe count m.
// Clean: one sector of 2 pi / m spans x = 0..pi/2 and repeats, so the curve always closes; a linear
// correction makes the two sector ends meet when a != b (it is zero when a == b).
// Broken: the raw formula with x = m phi / 4, phi in -pi..pi, so a fractional (or odd, asymmetric) m
// leaves a seam at phi = pi.
float radius(float phi, float m, bool broken, Shape sh) {
    float l;
    if (broken) {
        l = lr(m * phi * 0.25, sh.n, sh.ab);
    } else {
        float w = TAU / m;
        float t = fract(phi / w);
        l = lr(t * HALF_PI, sh.n, sh.ab);
        float r = exp2(l - sh.norm.z) + t * (exp2(sh.norm.x - sh.norm.z) - exp2(sh.norm.y - sh.norm.z));
        return min(r, 2.0);
    }
    return min(exp2(l - sh.norm.z), 2.0);
}

// Clean mode sits on whole lobe counts and crossfades quickly between neighbours.
float shapeRadius(float phi, bool broken, Shape sh) {
    float m = clamp(Symmetry, 1.0, 16.0);
    if (broken) return radius(phi, m, true, sh);
    float m0 = floor(m);
    float f = smoothstep(0.42, 0.58, m - m0);
    float r0 = radius(phi, m0, false, sh);
    if (f <= 0.0) return r0;
    return mix(r0, radius(phi, min(m0 + 1.0, 16.0), false, sh), f);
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

void main() {
    float aspect = RENDERSIZE.x / RENDERSIZE.y;
    vec2 pix = 1.0 / RENDERSIZE;
    float px = pix.y;
    int n = clamp(int(floor(Rings + 0.5)), 1, MAXR);
    int style = clamp(int(floor(ColorMethod + 0.5)), 0, 2);
    int pmode = clamp(int(floor(PaletteMode + 0.5)), 0, 3);
    bool broken = Broken >= 0.5;

    float gap = mix(0.06, 0.45, RingSpacing);           // log scale step between copies
    float flow = n > 1 ? FlowPhase * 0.35 : 0.0;
    float base = fract(flow);
    float shift = floor(flow);
    float rot0 = mod(RotPhase * 0.6, TAU);
    float morph0 = mod(MorphPhase * 0.9, TAU * 6.0);
    float lagSpan = RingLag * 2.5;                      // seconds-ish of phase between innermost and outermost
    float width = px * (1.0 + Thickness * 10.0);
    float glowW = 0.004 + Thickness * 0.05;
    float reach = style == 2 ? glowW * 9.0 : width + px * 2.0;

    int aa = Quality >= 0.5 ? 2 : 1;
    vec3 acc = vec3(0.0);
    for (int sj = 0; sj < 2; sj++) {
        for (int si = 0; si < 2; si++) {
            if (si >= aa || sj >= aa) continue;
            vec2 o = aa == 2 ? (vec2(float(si), float(sj)) - 0.5) * 0.5 : vec2(0.0);
            vec2 p = (isf_FragNormCoord + o * pix - 0.5) * vec2(aspect, 1.0);
            float rho = length(p);
            float ang = atan(p.y, p.x);

            vec3 col = vec3(0.0);
            // j = N-1 is the outermost (oldest) copy; drawn first so fills stack inward.
            for (int jj = MAXR - 1; jj >= 0; jj--) {
                if (jj >= n) continue;
                float u = n > 1 ? (float(jj) + base) / float(n) : 1.0;   // 0 = centre, 1 = outer edge
                float scale = Size_ * exp(-(1.0 - u) * float(n) * gap);
                float fade = n > 1 ? smoothstep(0.0, 0.12, u) * (1.0 - smoothstep(0.88, 1.0, u)) : 1.0;
                if (fade <= 0.0) continue;
                // radius never exceeds 2 x scale: a pixel well outside this copy gets nothing from it
                if (rho > scale * 2.0 + reach) continue;
                float id = mod(float(jj) - shift, float(n));     // stays with the copy as it flows
                // outer copies show the past
                float lag = u * lagSpan;
                float mp = morph0 - lag * 0.9;
                Shape sh = makeShape(Spike + Morph * 0.35 * sin(mp),
                                     Pinch + Morph * 0.35 * sin(mp * 0.73 + 1.7),
                                     Bulge + Morph * 0.35 * sin(mp * 1.31 + 4.1));
                float phi = ang - (rot0 - lag * 0.6 * RotateSpeed);
                phi = mod(phi + PI, TAU) - PI;
                float r = scale * shapeRadius(phi, broken, sh);
                // distance to the polar curve: (rho - r) / sqrt(1 + (r' / r)^2), r' by forward difference,
                // the slope taken at the curve (at the pixel radius it draws spokes near the centre)
                float eps = 0.004;
                float phi2 = phi + eps;
                if (phi2 > PI) phi2 -= TAU;
                float r2 = scale * shapeRadius(phi2, broken, sh);
                float dr = min(abs(r2 - r) / eps / max(r, 1e-3), 30.0);
                float d = (rho - r) / sqrt(1.0 + dr * dr);
                // the slope term is only good near the curve: past the outermost tip (normalised radius 1)
                // the true distance is at least rho - scale, else thin spikes cast glow rays to the edge
                d = max(d, rho - scale * 1.02);

                float t = id / float(n) * 0.65 + 0.07 * u;
                vec3 c = palette(t, HueOffset, pmode);
                if (style == 0) {
                    // fill: flat colour, lighter towards the rim, a dark seam so the copies separate
                    float inside = 1.0 - smoothstep(-px, px, d);
                    float rim = smoothstep(-scale * 0.35, 0.0, d);
                    vec3 fillc = c * (0.45 + 0.55 * rim);
                    float seam = smoothstep(0.0, width, abs(d));
                    col = mix(col, fillc * mix(0.15, 1.0, seam), inside * fade);
                } else if (style == 1) {
                    float line = 1.0 - smoothstep(width * 0.5, width * 0.5 + px * 1.5, abs(d));
                    col += c * line * fade;
                } else {
                    float ad = abs(d);
                    float core = 1.0 - smoothstep(px * 0.8, px * 2.2, ad);
                    float glow = exp(-ad / glowW);
                    col += (c * (core * 0.9 + glow * 0.55) + vec3(core * 0.25)) * fade;
                }
            }
            acc += col;
        }
    }
    vec3 col = acc / float(aa * aa);
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(luma), col, Saturation) * Brightness_;
    gl_FragColor = blackToAlpha(col);
}

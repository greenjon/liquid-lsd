#version 300 es
precision highp float;
/*
{
    "DESCRIPTION": "Gielis supershape: the superformula in 3D, one solid made of two superformulas (around the equator and from pole to pole). Spheres, cushions, crowns, urchins, gems, star fruit and twisted columns, lit and coloured per lobe, drawn as a glowing wire globe, or as up to 4 nested glass shells that grow out of the centre, each a little behind in time. Symmetry and Tiers crossfade between whole lobe counts, or run free with their seams showing (Broken).",
    "CREDIT": "Liquid LSD",
    "ISFVSN": "2.0",
    "CATEGORIES": [
        "Generator",
        "Geometric"
    ],
    "LSD_COST": 3,
    "LSD_PHASES": {"RotPhase": ["RotateSpeed"], "MorphPhase": ["MorphSpeed"], "OrbitPhase": ["OrbitSpeed"], "FlowPhase": ["FlowSpeed"]},
    "INPUTS": [
        { "NAME": "Symmetry", "LABEL": "Symmetry", "TYPE": "float", "DEFAULT": 6.0, "MIN": 1.0, "MAX": 16.0 },
        { "NAME": "Tiers", "LABEL": "Tiers", "TYPE": "float", "DEFAULT": 2.0, "MIN": 1.0, "MAX": 8.0 },
        { "NAME": "Broken", "LABEL": "Broken", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0, "STEP": 1 },
        { "NAME": "Spike", "LABEL": "Spike", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Pinch", "LABEL": "Pinch", "TYPE": "float", "DEFAULT": 0.65, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Bulge", "LABEL": "Bulge", "TYPE": "float", "DEFAULT": 0.45, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Link", "LABEL": "Link", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0, "STEP": 1 },
        { "NAME": "Stretch", "LABEL": "Stretch", "TYPE": "float", "DEFAULT": 0.0, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "RoundPoles", "LABEL": "Round Poles", "TYPE": "float", "DEFAULT": 0.3, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Twist", "LABEL": "Twist", "TYPE": "float", "DEFAULT": 0.0, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Morph", "LABEL": "Morph", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "MorphSpeed", "LABEL": "Morph Speed", "TYPE": "float", "DEFAULT": 0.3, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "RotateSpeed", "LABEL": "Rotate Speed", "TYPE": "float", "DEFAULT": 0.15, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "OrbitSpeed", "LABEL": "Orbit Speed", "TYPE": "float", "DEFAULT": 0.1, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Tilt", "LABEL": "Tilt", "TYPE": "float", "DEFAULT": 0.35, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Size", "LABEL": "Size", "TYPE": "float", "DEFAULT": 0.6, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Thickness", "LABEL": "Thickness", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "ColorMethod", "LABEL": "Style", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 2.0, "STEP": 1 },
        { "NAME": "Rings", "LABEL": "Rings", "TYPE": "float", "DEFAULT": 2.0, "MIN": 1.0, "MAX": 4.0, "STEP": 1 },
        { "NAME": "RingSpacing", "LABEL": "Ring Spacing", "TYPE": "float", "DEFAULT": 0.45, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "RingLag", "LABEL": "Ring Lag", "TYPE": "float", "DEFAULT": 0.35, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "FlowSpeed", "LABEL": "Flow Speed", "TYPE": "float", "DEFAULT": 0.2, "MIN": -1.0, "MAX": 1.0 },
        { "NAME": "Facets", "LABEL": "Facets", "TYPE": "float", "DEFAULT": 0.6, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "PaletteMode", "LABEL": "Palette", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 3.0, "STEP": 1 },
        { "NAME": "HueOffset", "LABEL": "Hue Offset", "TYPE": "float", "DEFAULT": 0.0, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Saturation", "LABEL": "Saturation", "TYPE": "float", "DEFAULT": 0.85, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Brightness", "LABEL": "Brightness", "TYPE": "float", "DEFAULT": 0.5, "MIN": 0.0, "MAX": 1.0 },
        { "NAME": "Quality", "LABEL": "Quality", "TYPE": "float", "DEFAULT": 0.4, "MIN": 0.0, "MAX": 1.0 }
    ]
}
*/

// Supershape (Gielis 2003): the spherical product of two superformulas
//   r(x) = ( |cos(x) / a|^n2 + |sin(x) / b|^n3 )^(-1/n1),  x = m angle / 4
//   surface(theta, phi) = ( r1(theta) cos theta  r2(phi) cos phi,  r1(theta) sin theta  r2(phi) cos phi,  r2(phi) sin phi )
// r1 runs around the equator (Symmetry lobes), r2 from pole to pole (Tiers lobes). The inside test has a
// closed form: undo r1 in the xy plane, then the point q = (|xy| / r1(theta), z) is inside when
// |q| < r2(atan(q.y, q.x)). That value is no distance (spikes make it overestimate badly), so field() turns it
// into a lower bound on the distance and the ray marches on that inside the bounding sphere, then bisects at
// the first sign change. Every supershape is star-shaped from its centre, so the sign test is exact.
// Radii are handled in log2 space and normalised (as in the 2D superformula source) so nothing overflows.

const float TAU = 6.28318530717958647692;
const float PI = 3.14159265358979323846;
const float HALF_PI = 1.57079632679489661923;
const int MAX_STEPS = 800;   // loop bounds must be constant; Quality picks the live budget
const float BOUND = 1.15;    // bounding sphere of the normalised shape (radii are at most 1, a little more when Stretch != 0)
const float CORE = 0.2;      // radius of the core sphere joined to every shape
const float RMAX = 1.1;      // the normalised shape stays inside this radius (radii are at most 1)
const int MAXR = 4;          // most glass shells

#define Brightness_ (Brightness * 2.0)

// Exponents and aspect for one axis. n = (n1, n2, n3), ab = (a, b), norm = log2 radii (x = 0, x = pi/2, max),
// lip = the largest slope of the normalised radius over the axis angle (see slopeBound).
struct Shape { vec3 n; vec2 ab; vec3 norm; float lip; };

// log2 of the raw radius at superformula angle x; clamped so tiny sums never overflow.
float lr(float x, vec3 n, vec2 ab) {
    float c = pow(max(abs(cos(x)) / ab.x, 1e-6), n.y);
    float s = pow(max(abs(sin(x)) / ab.y, 1e-6), n.z);
    return clamp(-log2(max(c + s, 1e-12)) / n.x, -24.0, 24.0);
}

// round: 0 = the exponents as set, 1 = n2 = n3 = 2 and a = b, which is a circle for any n1.
Shape makeShape(float spike, float pinch, float bulge, float round) {
    Shape sh;
    float n1 = exp(mix(log(12.0), log(0.15), clamp(spike, 0.0, 1.0)));
    float l2 = mix(log(16.0), log(0.25), clamp(pinch, 0.0, 1.0));   // 0.5 -> 2
    float l3 = Link >= 0.5 ? l2 : mix(log(0.25), log(16.0), clamp(bulge, 0.0, 1.0));
    float r = clamp(round, 0.0, 1.0);
    sh.n = vec3(n1, exp(mix(l2, log(2.0), r)), exp(mix(l3, log(2.0), r)));
    float a = exp2(Stretch * 0.8 * (1.0 - r));
    sh.ab = vec2(a, 1.0 / a);
    // One lobe (x = 0..pi/2; every lobe is the same, and Broken has the same values) sampled once per pixel:
    // the largest radius normalises the shape to 1 (three samples missed the peak of some bulging lobes, and
    // the shape then poked out of its bound), and the steepest step bounds the slope for the march.
    float l0 = lr(0.0, sh.n, sh.ab);
    float lmax = l0;
    float lprev = l0;
    float dmax = 0.0;
    for (int k = 1; k <= 24; k++) {
        float l = lr(float(k) * (HALF_PI / 24.0), sh.n, sh.ab);
        lmax = max(lmax, l);
        dmax = max(dmax, abs(exp2(l) - exp2(lprev)));
        lprev = l;
    }
    sh.norm = vec3(l0, lprev, lmax);
    sh.lip = dmax * exp2(-lmax) / (HALF_PI / 24.0);   // largest |d r / d x| of the normalised radius
    return sh;
}

// Largest |d r / d angle| of one axis: x = m angle / 4, with the lobe count rounded up (steeper), which also
// covers a crossfade. The local slope at a sample point misses a razor fin next to a flat valley floor, and
// the march then steps straight through the fin; this bound does not.
float slopeBound(Shape sh, float count, float maxCount, float per) {
    return sh.lip * min(ceil(clamp(count, 1.0, maxCount)), maxCount) * per * 0.25;
}

// Normalised radius at angle ang (measured from start) for lobe count m over a full turn.
// Clean: one sector of 2 pi / m spans x = 0..pi/2 and repeats, with a linear correction so the sector ends
// meet when a != b. Broken: the raw formula, so a fractional m leaves a seam.
float radius(float ang, float m, bool broken, Shape sh) {
    if (broken) return min(exp2(lr(m * ang * 0.25, sh.n, sh.ab) - sh.norm.z), 2.0);
    float t = fract(ang * m / TAU);
    float l = lr(t * HALF_PI, sh.n, sh.ab);
    float r = exp2(l - sh.norm.z) + t * (exp2(sh.norm.x - sh.norm.z) - exp2(sh.norm.y - sh.norm.z));
    return min(r, 2.0);
}

// count lobes over the angle range; per = lobes per count over a full turn (1 around the equator, 2 for
// Tiers, which counts lobes over the half turn from pole to pole). Clean sits on whole counts and
// crossfades quickly between neighbours; the second radius is only evaluated inside the crossfade.
float axisRadius(float ang, float count, float maxCount, float per, bool broken, Shape sh) {
    float c = clamp(count, 1.0, maxCount);
    if (broken) return radius(ang, c * per, true, sh);
    float c0 = floor(c);
    float f = smoothstep(0.42, 0.58, c - c0);
    float r0 = radius(ang, c0 * per, false, sh);
    if (f <= 0.0) return r0;
    return mix(r0, radius(ang, min(c0 + 1.0, maxCount) * per, false, sh), f);
}

// Twist turns the equator angle with height.
vec3 twist(vec3 p) {
    float a = Twist * p.z * 2.4;
    float c = cos(a), s = sin(a);
    return vec3(c * p.x - s * p.y, s * p.x + c * p.y, p.z);
}

// Inside test in shape space: negative inside. The value is made a distance bound: scaled by r1, then divided
// by the slope of both radii, both the local one (r' / r by forward difference, as the 2D source does) and the
// lobe-wide bound (slopeBound over the distance from the centre, plus the shear Twist adds), whichever is
// steeper. Without that it overestimates beside thin fins and the march leaves combs on their edges.
// A small core sphere is joined in so a very spiky setting is an urchin, not a few invisible needles.
// ang = (theta, phi) of the point, for colouring.
float field(vec3 p, bool broken, Shape se, Shape sp, out vec2 ang) {
    p = twist(p);
    float th = atan(p.y, p.x);
    float r1 = max(axisRadius(th, Symmetry, 16.0, 1.0, broken, se), 1e-4);
    vec2 q = vec2(length(p.xy) / r1, p.z);
    float ph = atan(q.y, q.x);                       // -pi/2..pi/2, q.x >= 0
    // latitude measured from the south pole, so whole tier counts put both poles on sector ends
    float r2 = max(axisRadius(ph + HALF_PI, Tiers, 8.0, 2.0, broken, sp), 1e-4);
    const float EPS = 0.004;
    float th2 = th + EPS;
    if (th2 > PI) th2 -= TAU;
    float s1 = min(abs(axisRadius(th2, Symmetry, 16.0, 1.0, broken, se) - r1) / (EPS * r1), 30.0);
    float s2 = min(abs(axisRadius(ph + HALF_PI + EPS, Tiers, 8.0, 2.0, broken, sp) - r2) / (EPS * r2), 30.0);
    ang = vec2(th, ph);
    float f = (length(q) - r2) * min(r1, 1.0);
    float lp = max(length(p), CORE);
    float sh = se.lip * Twist * 2.4;
    float g = (se.lip * se.lip + sp.lip * sp.lip) / (lp * lp) + sh * sh;
    float d = f / sqrt(1.0 + max(s1 * s1 + s2 * s2, g));
    // the normalised shape stays inside radius RMAX, so that is a second lower bound: much the larger far out
    d = max(d, length(p) - RMAX);
    return min(d, length(p) - CORE);
}

mat3 rotX(float a) { float c = cos(a), s = sin(a); return mat3(1.0, 0.0, 0.0, 0.0, c, s, 0.0, -s, c); }
mat3 rotZ(float a) { float c = cos(a), s = sin(a); return mat3(c, s, 0.0, -s, c, 0.0, 0.0, 0.0, 1.0); }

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

// March one shell; so, sd in that shell's shape space. Returns the shape-space t of the first hit, or -1.
// Steps follow the distance bound; never longer than 1/40 of the chord (a safety net) and never shorter than
// half a pixel (thinner than that is not visible anyway). steps is the budget: most rays finish in a few dozen
// steps, but rays that graze a spiky shape crawl, and a small budget left holes.
float march(vec3 so, vec3 sd, int steps, bool broken, Shape se, Shape sp) {
    float b = dot(so, sd);
    float disc = b * b - (dot(so, so) - BOUND * BOUND);
    if (disc <= 0.0) return -1.0;
    float sq = sqrt(disc);
    float t0 = max(-b - sq, 0.0);
    float t1 = -b + sq;
    float dtMax = (t1 - t0) / 40.0;
    float pxw = 0.5 / (RENDERSIZE.y * 1.9);      // half a pixel per unit of ray length
    vec2 ang;
    float hit = -1.0;
    float t = t0;
    float dt = dtMax;
    for (int i = 0; i < MAX_STEPS; i++) {
        if (i >= steps || t > t1) break;
        float f = field(so + sd * t, broken, se, sp, ang);
        if (f < 0.0) { hit = t; break; }
        dt = clamp(f * 0.9, max(pxw * t, 1e-4), dtMax);
        t += dt;
    }
    if (hit < 0.0) return -1.0;
    // bisect between the last outside sample and the first inside one
    float lo = max(hit - dt, t0);
    float hi = hit;
    for (int k = 0; k < 7; k++) {
        float mid = 0.5 * (lo + hi);
        if (field(so + sd * mid, broken, se, sp, ang) < 0.0) hi = mid; else lo = mid;
    }
    return hi;
}

// Colour and coverage of the surface at p (shape space). style 0 solid, 1 wire, 2 glass; hueShift tells
// glass shells apart.
vec4 shade(vec3 p, vec3 sd, vec3 ldir, int style, int pmode, float hueShift, bool broken, Shape se, Shape sp) {
    vec2 ang;
    field(p, broken, se, sp, ang);
    // normal from the field gradient (tetrahedral differences); only its direction matters
    float e = 0.0025;
    vec2 tmp;
    vec2 k1 = vec2(1.0, -1.0);
    vec3 g = k1.xyy * field(p + k1.xyy * e, broken, se, sp, tmp)
           + k1.yyx * field(p + k1.yyx * e, broken, se, sp, tmp)
           + k1.yxy * field(p + k1.yxy * e, broken, se, sp, tmp)
           + k1.xxx * field(p + k1.xxx * e, broken, se, sp, tmp);
    vec3 nor = normalize(g + 1e-9);

    // colour: lobe index (faceted) or a smooth ramp over radius and latitude
    float m = max(floor(Symmetry + 0.5), 1.0);
    float lobeT = fract(ang.x / TAU + 1.0) * m;
    float lobeP = (ang.y + HALF_PI) / PI * Tiers;
    float rad = length(p);
    float smoothT = rad * 0.9 + ang.y * 0.2;
    float facetT = mod(floor(lobeT + 0.5), m) / m + floor(lobeP + 0.5) * 0.37 + rad * 0.1;
    float tc = mix(smoothT, facetT, Facets) + hueShift;
    vec3 base = palette(tc, HueOffset, pmode);
    vec3 rimCol = palette(tc + 0.35, HueOffset, pmode);

    vec3 v = -sd;
    float diff = max(dot(nor, ldir), 0.0);
    float fres = pow(1.0 - max(dot(nor, v), 0.0), 3.0);
    float spec = pow(max(dot(reflect(-ldir, nor), v), 0.0), 28.0);
    // valleys sit closer to the centre: a free occlusion term
    float ao = mix(0.3, 1.0, smoothstep(0.1, 0.95, rad));

    if (style == 0) {
        return vec4(base * (0.12 + 0.88 * diff) * ao
                  + rimCol * fres * (0.2 + Thickness * 0.9) * ao
                  + vec3(spec * 0.35 * ao), 1.0);
    }
    if (style == 1) {
        // wire globe: meridians on lobe tips and valleys, parallels on tier ends and middles
        float w = 0.025 + Thickness * 0.11;
        float aa = 0.04;
        float du = abs(fract(lobeT * 2.0 + 0.5) - 0.5);
        float dv = abs(fract(lobeP * 2.0 + 0.5) - 0.5);
        // meridians crowd at the poles: thin them by the distance from the axis
        du *= mix(1.0, 3.0, 1.0 - smoothstep(0.0, 0.5, length(p.xy)));
        float line = 1.0 - smoothstep(w, w + aa, min(du, dv));
        float lit = 0.35 + 0.65 * diff;
        return vec4(base * (line * lit * 1.3 + 0.05 * ao) + rimCol * fres * 0.25 + vec3(line * spec * 0.4), 1.0);
    }
    // glass: a thin tinted film, clear where it faces the viewer and opaque at grazing angles (fresnel), with
    // a bright rim and a highlight; what is behind shows through
    float a = mix(0.2 + 0.25 * Thickness, 1.0, fres);
    vec3 c = base * (0.55 + 0.75 * diff) * ao + rimCol * fres * (1.0 + Thickness * 1.5) + vec3(spec);
    return vec4(c, a);
}

void main() {
    float aspect = RENDERSIZE.x / RENDERSIZE.y;
    vec2 uv = (isf_FragNormCoord - 0.5) * vec2(aspect, 1.0);
    bool broken = Broken >= 0.5;
    int style = clamp(int(floor(ColorMethod + 0.5)), 0, 2);
    int pmode = clamp(int(floor(PaletteMode + 0.5)), 0, 3);
    int steps = int(160.0 + 640.0 * clamp(Quality, 0.0, 1.0) + 0.5);
    // Rings only apply to Glass: an opaque style would hide the inner shells and still pay to march them
    int n = style == 2 ? clamp(int(floor(Rings + 0.5)), 1, MAXR) : 1;

    // Camera orbits the shape axis (z up); the shape spins about its own axis.
    float orbit = mod(OrbitPhase * 0.5, TAU);
    float spin0 = mod(RotPhase * 0.6, TAU);
    float mp0 = mod(MorphPhase * 0.9, TAU * 6.0);
    float elev = Tilt * 1.2;
    float scale = 0.4 + Size * 0.75;
    mat3 cam = rotZ(orbit) * rotX(HALF_PI - elev);              // camera to world
    vec3 ro = cam * vec3(0.0, 0.0, 4.0);
    vec3 rd = cam * normalize(vec3(uv, -1.9));
    vec3 lcam = cam * normalize(vec3(-0.5, 0.7, 0.6));           // light from the camera's upper left
    float wob = Morph * 0.35;

    // Shells as in the 2D source: u = 0 at the centre, 1 at full size; Flow moves them outward, the outer
    // one fades as a new one grows from the centre, and Ring Lag runs outer shells behind in time.
    float gap = mix(0.1, 0.5, RingSpacing);
    float flow = n > 1 ? FlowPhase * 0.3 : 0.0;
    float fbase = fract(flow);
    float shift = floor(flow);
    float lagSpan = RingLag * 2.5;

    vec3 col = vec3(0.0);
    float trans = 1.0;
    // outermost shell first (j = n - 1), compositing front to back as it goes. Shells that interpenetrate
    // (spiky, Ring Spacing low) are composited in nesting order, not ray order: not worth a hit list, which
    // made the loop much heavier to compile (Solid lost a third of its speed on Intel). The loop is bounded
    // by n, not a constant, so the compiler cannot unroll it into four copies of the march.
    for (int k = 0; k < n; k++) {
        int jj = n - 1 - k;
        float u = n > 1 ? (float(jj) + fbase) / float(n) : 1.0;
        float fade = n > 1 ? smoothstep(0.0, 0.15, u) * (1.0 - smoothstep(0.85, 1.0, u)) : 1.0;
        if (fade <= 0.0) continue;
        // one step larger than the 2D layout, so the biggest fully visible shell matches the solid's size
        float ss = scale * (n > 1 ? exp(gap - (1.0 - u) * float(n) * gap) : 1.0);
        float lag = n > 1 ? u * lagSpan : 0.0;
        float mp = mp0 - lag * 0.9;
        float spin = spin0 - lag * 0.6 * RotateSpeed;
        mat3 toShape = rotZ(-spin);
        vec3 so = toShape * ro / ss;
        vec3 sd = toShape * rd;
        // a ray that misses the bounding sphere skips the shape setup (50 superformula samples per shell),
        // which most of the frame does
        float bb = dot(so, sd);
        if (bb * bb - dot(so, so) + BOUND * BOUND <= 0.0) continue;
        Shape se = makeShape(Spike + wob * sin(mp), Pinch + wob * sin(mp * 0.73 + 1.7), Bulge + wob * sin(mp * 1.31 + 4.1), 0.0);
        Shape sp = makeShape(Spike + wob * sin(mp * 0.87 + 2.3), Pinch + wob * sin(mp * 0.61 + 0.4), Bulge + wob * sin(mp * 1.13 + 5.2), RoundPoles);
        se.lip = slopeBound(se, Symmetry, 16.0, 1.0);
        sp.lip = slopeBound(sp, Tiers, 8.0, 2.0);
        float t = march(so, sd, steps, broken, se, sp);
        if (t < 0.0) continue;
        float id = n > 1 ? mod(float(jj) - shift, float(n)) : 0.0;
        vec4 c = shade(so + sd * t, sd, toShape * lcam, style, pmode, id / float(n) * 0.65, broken, se, sp);
        float a = c.a * fade;
        col += trans * a * c.rgb;
        trans *= 1.0 - a;
        if (trans < 0.02) break;
    }
    col *= Brightness_;
    float luma = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(luma), col, Saturation);
    if (!(col.x == col.x) || !(col.y == col.y) || !(col.z == col.z)) col = vec3(0.0);
    gl_FragColor = blackToAlpha(col);
}

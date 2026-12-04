#version 300 es
precision highp float;
/*{
    "DESCRIPTION": "Gasket: folds the input through mirrors and repeated circle inversion, packing it into a Poincare-disk tiling of circles within circles; Bend and Twist break the tiling into shards",
    "CREDIT": "Liquid LSD (MIT License)",
    "ISFVSN": "2.0",
    "CATEGORIES": ["Geometry", "Distortion", "Psychedelic"],
    "LSD_PHASES": {"SpinPhase": ["spinSpeed"]},
    "INPUTS": [
        {
            "NAME": "inputImage",
            "TYPE": "image"
        },
        {
            "NAME": "tileSides",
            "LABEL": "Tile Sides",
            "TYPE": "float",
            "DEFAULT": 4.0,
            "MIN": 3.0,
            "MAX": 8.0,
            "STEP": 1
        },
        {
            "NAME": "tilesPerVertex",
            "LABEL": "Tiles Per Vertex",
            "TYPE": "float",
            "DEFAULT": 5.0,
            "MIN": 3.0,
            "MAX": 8.0,
            "STEP": 1
        },
        {
            "NAME": "bend",
            "LABEL": "Bend",
            "TYPE": "float",
            "DEFAULT": 0.5,
            "MIN": 0.0,
            "MAX": 1.0
        },
        {
            "NAME": "twist",
            "LABEL": "Twist",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -1.0,
            "MAX": 1.0,
            "IDENTITY": 0.0
        },
        {
            "NAME": "depth",
            "LABEL": "Depth",
            "TYPE": "float",
            "DEFAULT": 24.0,
            "MIN": 4.0,
            "MAX": 32.0,
            "STEP": 1
        },
        {
            "NAME": "zoom",
            "LABEL": "Zoom",
            "TYPE": "float",
            "DEFAULT": 0.5,
            "MIN": 0.0,
            "MAX": 1.0
        },
        {
            "NAME": "drift",
            "LABEL": "Drift",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -1.0,
            "MAX": 1.0,
            "IDENTITY": 0.0
        },
        {
            "NAME": "rotation",
            "LABEL": "Rotation",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -3.14159,
            "MAX": 3.14159,
            "IDENTITY": 0.0
        },
        {
            "NAME": "spinSpeed",
            "LABEL": "Spin Speed",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -1.0,
            "MAX": 1.0,
            "IDENTITY": 0.0
        },
        {
            "NAME": "centerX",
            "LABEL": "Center X",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -1.0,
            "MAX": 1.0,
            "IDENTITY": 0.0
        },
        {
            "NAME": "centerY",
            "LABEL": "Center Y",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -1.0,
            "MAX": 1.0,
            "IDENTITY": 0.0
        },
        {
            "NAME": "sourceX",
            "LABEL": "Source X",
            "TYPE": "float",
            "DEFAULT": 0.5,
            "MIN": 0.0,
            "MAX": 1.0
        },
        {
            "NAME": "sourceY",
            "LABEL": "Source Y",
            "TYPE": "float",
            "DEFAULT": 0.5,
            "MIN": 0.0,
            "MAX": 1.0
        },
        {
            "NAME": "sourceSize",
            "LABEL": "Source Size",
            "TYPE": "float",
            "DEFAULT": 0.5,
            "MIN": 0.0,
            "MAX": 1.0
        },
        {
            "NAME": "depthShade",
            "LABEL": "Depth Shade",
            "TYPE": "float",
            "DEFAULT": 0.3,
            "MIN": 0.0,
            "MAX": 1.0
        }
    ]
}*/

// Liquid LSD Engine - Cleanroom ISF Shader
// License: MIT License
//
// The (2, P, Q) reflection triangle of the Poincare disk: two mirror lines through the centre at angle PI/P and a
// mirror circle orthogonal to the rim that meets the first line at PI/Q. Every pixel is folded into the triangle
// (dihedral fold, then invert in the circle while inside it, until nothing applies), and the triangle shows a
// window of the input with mirror-wrap. Bend moves the circle off its exact place (the tiling breaks into
// overlapping shards); Twist turns the plane between folds.

// Inputs are normalized to 0..1 / -1..1; these remap them to the shader's working units.
#define zoom_ exp2(6.0 * zoom - 3.0)                                       // 1/8..8, disk fills the height at 1
#define bend_ (bend < 0.5 ? exp2((bend - 0.5) * 0.24) : exp2(bend - 0.5)) // circle distance x 0.92..1.41
#define twist_ (twist * 0.8)                                               // radians per fold
#define drift_ (drift * 0.9)                                               // Mobius shift along the x axis
#define window_ mix(0.05, 1.0, sourceSize)                                 // input window, fraction of its height
#define VIEW 2.2                                                           // disk diameter = screen height / 1.1
#define MAX_DEPTH 32

#define PI 3.14159265359

vec2 rot2(vec2 p, float a) {
    float c = cos(a);
    float s = sin(a);
    return vec2(c * p.x - s * p.y, s * p.x + c * p.y);
}

vec2 mirrorWrap(vec2 uv) {
    return 1.0 - abs(mod(uv, 2.0) - 1.0);
}

void main() {
    float aspect = RENDERSIZE.x / max(RENDERSIZE.y, 1.0);
    vec2 s = isf_FragNormCoord - 0.5 - 0.5 * vec2(centerX, centerY);
    s.x *= aspect;
    vec2 p = rot2(s * (VIEW / zoom_), rotation + mod(SpinPhase * 0.5, 2.0 * PI));
    float pixel = VIEW / zoom_ / max(RENDERSIZE.y, 1.0);
    float J = 1.0;  // |d folded / d screen|, for the anti-alias fade

    // Valid hyperbolic pair: (P-2)(Q-2) > 4; Q is raised to the smallest valid value.
    int np = int(clamp(floor(tileSides + 0.5), 3.0, 8.0));
    int nq = int(clamp(floor(tilesPerVertex + 0.5), 3.0, 8.0));
    nq = max(nq, 4 / (np - 2) + 3);
    float a = PI / float(np);
    float b = PI / float(nq);
    float sa = sin(a);
    float cb = cos(b);
    float R2 = sa * sa / max(cb * cb - sa * sa, 1e-4);
    float R = sqrt(R2);
    float c = sqrt(1.0 + R2) * bend_;
    vec2 C = vec2(c, 0.0);
    // Triangle corners: centre, (L, 0) on the circle, and where the circle meets the PI/P line.
    float L = max(c - R, 0.02);
    float dv = c * cos(a) - sqrt(max(c * c * cos(a) * cos(a) - c * c + R2, 0.0));
    vec2 triMid = (vec2(L, 0.0) + dv * vec2(cos(a), sin(a))) / 3.0;

    // Drift: the disk automorphism z -> (z + t) / (1 + t z), t real.
    float t = drift_;
    vec2 den = vec2(1.0 + t * p.x, t * p.y);
    float den2 = max(dot(den, den), 1e-8);
    vec2 num = vec2(p.x + t, p.y);
    p = vec2(num.x * den.x + num.y * den.y, num.y * den.x - num.x * den.y) / den2;
    J *= (1.0 - t * t) / den2;

    // Outside the rim: mirror in the unit circle.
    float r2 = dot(p, p);
    if (r2 > 1.0) {
        p /= r2;
        J /= r2;
    }

    int dmax = int(clamp(depth, 4.0, float(MAX_DEPTH)) + 0.5);
    float sector = 2.0 * a;
    float n = 0.0;
    bool done = false;
    for (int i = 0; i < MAX_DEPTH; i++) {
        if (i >= dmax) break;
        p = rot2(p, twist_);
        float ang = mod(atan(p.y, p.x), sector);
        if (ang > a) ang = sector - ang;
        p = length(p) * vec2(cos(ang), sin(ang));
        vec2 d = p - C;
        float dd = dot(d, d);
        if (dd >= R2) {
            done = true;
            break;
        }
        float k = R2 / max(dd, 1e-12);
        p = C + d * k;
        J *= k;
        n += 1.0;
    }

    // The triangle shows a square window of the input; mirror-wrap keeps neighbouring tiles seamless.
    float win = window_;
    vec2 src = vec2(sourceX, sourceY);
    vec2 q = (p - triMid) / L;
    vec4 col = IMG_NORM_PIXEL(inputImage, mirrorWrap(src + vec2(q.x / aspect, q.y) * win));

    // Tiles smaller than a pixel would shimmer: fade them to the window's average colour.
    vec4 lim = IMG_NORM_PIXEL(inputImage, mirrorWrap(src));
    lim += IMG_NORM_PIXEL(inputImage, mirrorWrap(src + vec2(0.3 / aspect, 0.3) * win));
    lim += IMG_NORM_PIXEL(inputImage, mirrorWrap(src + vec2(-0.3 / aspect, 0.3) * win));
    lim += IMG_NORM_PIXEL(inputImage, mirrorWrap(src + vec2(0.3 / aspect, -0.3) * win));
    lim += IMG_NORM_PIXEL(inputImage, mirrorWrap(src + vec2(-0.3 / aspect, -0.3) * win));
    lim *= 0.2;
    float foot = min(J, 1e6) * pixel / L * win;
    float fade = done ? smoothstep(0.04, 0.25, foot) : 1.0;
    col = mix(col, lim, fade);
    col.rgb *= 1.0 / (1.0 + depthShade * 0.15 * n);
    gl_FragColor = col;
}

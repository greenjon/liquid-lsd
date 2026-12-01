#version 300 es
precision highp float;
/*{
    "DESCRIPTION": "Wallpaper tiling: repeats a window of the input across the plane in any of the 17 wallpaper symmetry groups, from plain shifts (p1) through mirrors and glides to six-fold hexagonal kaleidoscopes (p6m)",
    "CREDIT": "Liquid LSD (MIT License)",
    "ISFVSN": "2.0",
    "CATEGORIES": ["Geometry", "Distortion", "Psychedelic"],
    "INPUTS": [
        {
            "NAME": "inputImage",
            "TYPE": "image"
        },
        {
            "NAME": "group",
            "LABEL": "Group",
            "TYPE": "long",
            "DEFAULT": 16,
            "MIN": 0,
            "MAX": 16,
            "VALUES": [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16],
            "LABELS": [
                "p1 · slanted, shifts only",
                "p2 · slanted, half turns",
                "pm · mirrors",
                "pg · glides",
                "pmm · crossed mirrors",
                "pmg · mirrors + glides",
                "pgg · crossed glides",
                "cm · staggered mirrors",
                "cmm · staggered crossed mirrors",
                "p4 · square, quarter turns",
                "p4m · square, all mirrors",
                "p4g · square, turns + offset mirrors",
                "p3 · hex, third turns",
                "p3m1 · hex, thirds + mirrors",
                "p31m · hex, thirds + offset mirrors",
                "p6 · hex, sixth turns",
                "p6m · hex, all mirrors"
            ]
        },
        {
            "NAME": "scale",
            "LABEL": "Scale",
            "TYPE": "float",
            "DEFAULT": 0.4,
            "MIN": 0.0,
            "MAX": 1.0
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
            "NAME": "offsetX",
            "LABEL": "Offset X",
            "TYPE": "float",
            "DEFAULT": 0.0,
            "MIN": -1.0,
            "MAX": 1.0,
            "IDENTITY": 0.0
        },
        {
            "NAME": "offsetY",
            "LABEL": "Offset Y",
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
            "NAME": "cellShape",
            "LABEL": "Cell Shape",
            "TYPE": "float",
            "DEFAULT": 0.5,
            "MIN": 0.0,
            "MAX": 1.0
        }
    ]
}*/

// Liquid LSD Engine - Cleanroom ISF Shader
// License: MIT License

// Inputs are normalized to 0..1 / -1..1; these remap them to the shader's working units.
#define cells_ exp2(1.0 + 4.0 * scale)              // 2..32 cells across the screen height
#define window_ mix(0.05, 1.0, sourceSize)          // input window per cell, as a fraction of the input height
#define ratio_ exp2(2.0 * cellShape - 1.0)          // rectangular cells: height/width 0.5..2
#define slant_ (0.5 * cellShape)                    // slanted cells: second edge leans 0..0.5 cell

#define PI 3.14159265359
#define THIRD 2.09439510239
#define SIXTH 1.0471975512
#define TWELFTH 0.52359877560

vec2 polar(float r, float a) { return r * vec2(cos(a), sin(a)); }

// Folds p (lattice units, one cell = 1) into the group's fundamental domain and returns it relative to the
// cell centre (roughly -0.5..0.5), so every copy of a point under the group gives the same answer.
vec2 foldWallpaper(vec2 p, int g) {
    if (g >= 12) {
        // Hexagonal groups: nearest point of a unit triangular lattice, then turns (and mirrors) about it.
        vec2 h = vec2(1.0, 1.7320508075688772);
        vec2 a1 = mod(p, h) - 0.5 * h;
        vec2 a2 = mod(p - 0.5 * h, h) - 0.5 * h;
        vec2 q = dot(a1, a1) < dot(a2, a2) ? a1 : a2;
        float r = length(q);
        float a = atan(q.y, q.x + 1e-9);
        if (g == 12) {                       // p3
            a = mod(a, THIRD);
        } else if (g == 13) {                // p3m1: mirrors through the triangle centres (30, 90, 150 degrees)
            a = mod(a + TWELFTH, THIRD) - TWELFTH;
            if (a > TWELFTH) a = SIXTH - a;
        } else if (g == 14) {                // p31m: mirrors along the lattice rows (0, 60, 120 degrees)
            a = mod(a, THIRD);
            if (a > SIXTH) a = THIRD - a;
        } else if (g == 15) {                // p6
            a = mod(a, SIXTH);
        } else {                             // p6m
            a = mod(a, SIXTH);
            if (a > TWELFTH) a = SIXTH - a;
        }
        return polar(r, a);
    }
    if (g >= 9) {
        // Square groups: quarter turns about the lattice point.
        vec2 c = fract(p + 0.5) - 0.5;
        if (c.x < 0.0) c = -c;
        if (c.y < 0.0) c = vec2(-c.y, c.x);
        if (g == 10 && c.y > c.x) c = c.yx;                                          // p4m: diagonal mirror
        if (g == 11 && c.x + c.y > 0.5) c = vec2(0.5 - c.y, 0.5 - c.x);              // p4g: mirror x + y = 1/2
        return c;
    }
    // Slanted (p1, p2) and rectangular (the rest) cells, folded in cell coordinates f = 0..1.
    vec2 b2 = g <= 1 ? vec2(slant_, 1.0) : vec2(0.0, ratio_);
    float t = p.y / b2.y;
    vec2 f = fract(vec2(p.x - t * b2.x, t));
    if (g == 1) {                            // p2: half turn about the cell centre
        if (f.y > 0.5) f = 1.0 - f;
    } else if (g == 2) {                     // pm
        f.x = 0.5 - abs(f.x - 0.5);
    } else if (g == 3) {                     // pg: flip x and slide half a cell up
        if (f.y >= 0.5) f = vec2(1.0 - f.x, f.y - 0.5);
    } else if (g == 4) {                     // pmm
        f = 0.5 - abs(f - 0.5);
    } else if (g == 5) {                     // pmg: mirrors at x = 1/4, 3/4, half turns at (1/2, 0)
        if (f.x < 0.25) f.x = 0.5 - f.x;
        else if (f.x > 0.75) f.x = 1.5 - f.x;
        if (f.y > 0.5) f = 1.0 - f;
    } else if (g == 6) {                     // pgg: half turns, then a glide along x
        if (f.y > 0.5) f = 1.0 - f;
        if (f.y > 0.25) f = vec2(fract(f.x + 0.5), 0.5 - f.y);
    } else if (g == 7) {                     // cm: centred cell, mirrors at x = 0, 1/2
        if (f.y >= 0.5) f = vec2(fract(f.x + 0.5), f.y - 0.5);
        f.x = 0.5 - abs(f.x - 0.5);
    } else if (g == 8) {                     // cmm: crossed mirrors, centring as a half turn about (1/4, 1/4)
        f = 0.5 - abs(f - 0.5);
        if (f.x + f.y > 0.5) f = 0.5 - f;
    }
    f -= 0.5;
    return vec2(f.x + f.y * b2.x, f.y * b2.y);
}

void main() {
    float aspect = RENDERSIZE.x / max(RENDERSIZE.y, 1.0);
    vec2 p = isf_FragNormCoord - 0.5;
    p.x *= aspect;
    float c = cos(rotation);
    float s = sin(rotation);
    p = vec2(c * p.x - s * p.y, s * p.x + c * p.y) * cells_ + 2.0 * vec2(offsetX, offsetY);

    int g = int(clamp(float(group), 0.0, 16.0) + 0.5);
    vec2 q = foldWallpaper(p, g);

    // The cell shows a square window of the input; mirror-wrap keeps windows near the edge seamless.
    vec2 uv = vec2(sourceX, sourceY) + vec2(q.x / aspect, q.y) * window_;
    uv = 1.0 - abs(mod(uv, 2.0) - 1.0);
    gl_FragColor = IMG_NORM_PIXEL(inputImage, uv);
}

"""Wave 4 (2026-12-09): die rolls per stock effect and per stock transition (mid-fade), with the synthetic music.
FX: Deck A plays Mandala with the effect alone in slot 1; the deck die rolls the source and the effect together
(there is no effect-only die), so each sheet starts with the effect off for reference. Transitions: A = Mandala,
B = Voronoi Cells, crossfader parked mid-fade, the transition die rolled 8 times.
Checks flag blank/flat frames and rolls that change nothing; the contact sheets go into the review pack (fxrolls)."""
import os
from dsl import B
from w2_rolls import stats, diff
FILTERS=('3d_elevation anamorphic_streak bloom color_levels directional_blur faceted_glass feedback fluid_smear gasket gradient_map '
 'halftone invert kaleidoscope luma_displace luma_key mirror_sphere neon_edge pinch_bulge pixelate polar_tunnel radial_blur retro_crt '
 'rgb_split thermal_scanner vhs_glitch video_strobe vortex_swirl wallpaper wave_displace').split()
TRANS='cyber_datamosh film_burn kinetic_zoom linear_crossfade liquid_displacement luminous_flash noise_dissolve vortex_swirl'.split()
ROLLS=8
CASES={}; CHECKS={}
def shot(b,l): b.st('move',x=1279,y=719,durationSec=.05); b.st('output_view',value=1); b.t+=2.2; b.shot(l,.1); b.st('output_view',value=0); b.t+=.2
def mkfx(f):
    def build():
        b=B(); b.audio='m60.wav'; b.st('randomization',value=1); b.st('load_source',deck='A',target='mandala'); b.st('crossfade',value=-1)
        b.st('fx_clear',deck='A'); b.st('set_page',target='ab'); b.t+=1; shot(b,'off')
        b.st('fx_filter',deck='A',slot=0,target=f); b.t+=.5; shot(b,'r0')
        for i in range(1,ROLLS+1): b.click('btnid_perf_rand_A'); shot(b,f'r{i}')
        b.st('audit_chain',deck='A',target='end'); return b
    CASES['fx_'+f]=build; CHECKS['fx_'+f]=chk
def mktr(t):
    def build():
        b=B(); b.audio='m60.wav'; b.st('randomization',value=1); b.st('load_source',deck='A',target='mandala'); b.st('load_source',deck='B',target='voronoi_cells')
        b.st('transition',target=t); b.st('crossfade',value=0); b.st('set_page',target='mixer'); b.t+=1.5; shot(b,'r0')
        for i in range(1,ROLLS+1): b.click('perf_trans_rand'); shot(b,f'r{i}')
        return b
    CASES['tr_'+t]=build; CHECKS['tr_'+t]=chk
def chk(r):
    d=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}_shots')
    S=[stats(os.path.join(d,f'r{i}.png')) for i in range(ROLLS+1)]
    r.extra=r.rolls=[dict(mean=round(s['mean'],1),std=round(s['std'],1),dark=round(s['dark'],2)) for s in S]
    duds=[i for i,s in enumerate(S) if s['dark']>.995 or s['std']<1.5]
    dim=[i for i,s in enumerate(S) if i not in duds and s['mean']<4]
    r.lines.append(f'  NOTE {r.n}: very dim rolls {dim}' if dim else f'  NOTE {r.n}: no very dim rolls')
    same=[i for i in range(1,ROLLS+1) if diff(S[i]['img'],S[i-1]['img'])<1.0]
    r.check('first frame not blank',0 not in duds,r.rolls[0])
    r.check('no blank or flat rolls',not [i for i in duds if i],[(i,r.rolls[i]) for i in duds])
    r.check('every roll changes the picture',not same,same)
    r.check('no tour warnings',not r.warn,r.warn[:3])
for f in FILTERS: mkfx(f)
for t in TRANS: mktr(t)

"""Wave 2 (2026-12-08): die rolls per stock source, picked fresh (not a preset), with the synthetic dance128 music.
Each roll: Mixer page die (clock_trig_randDeckA), then the full-window output view for a clean shot.
Checks flag duds by numbers (near-black, flat, roll did nothing); the contact sheets go into the review pack."""
import os
from dsl import B
SOURCES=('apollonian aurora_ribbons celestial_engine chladni_cymatics cyclic_ca cyclic_mutant domain_warp_fluid dynamic_spiral '
 'escape_time girih_stars glitch_blocks gyroid_hyperspace halftone_matrix hyperbolic_tiling hyper_slice icosa_h3 isometric_voxels '
 'kali_set kifs kifs_storm kuramoto lenia mandala mandelbox mandelbulb metaballs nebula_volume pseudo_kleinian quasicrystal '
 'reaction_diffusion scope spectrogram superformula superformula_3d thin_film tunnel_scenes video_feedback voronoi_cells voronoi_dive wave_ripples').split()
ROLLS=8
CASES={}; CHECKS={}
def stats(p):
    from PIL import Image, ImageStat
    im=Image.open(p).convert('L').resize((320,180)); s=ImageStat.Stat(im)
    h=im.histogram(); dark=sum(h[:12])/sum(h)
    return dict(mean=s.mean[0],std=s.stddev[0],dark=dark,img=im)
def diff(a,b):
    from PIL import ImageChops, ImageStat
    return ImageStat.Stat(ImageChops.difference(a,b)).mean[0]
def mk(src):
    def build():
        b=B(); b.audio='m60.wav'; b.st('randomization',value=1); b.st('load_source',deck='A',target=src)
        b.st('set_page',target='mixer'); b.st('move',x=1279,y=719,durationSec=.1); b.st('output_view',value=1); b.t+=2.5; b.shot('r0',.1)
        for i in range(1,ROLLS+1):
            b.st('output_view',value=0); b.t+=.2; b.click('clock_trig_randDeckA'); b.st('move',x=1279,y=719,durationSec=.05)
            b.st('output_view',value=1); b.t+=2.2; b.shot(f'r{i}',.1)
        return b
    def chk(r):
        d=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}_shots')
        S=[stats(os.path.join(d,f'r{i}.png')) for i in range(ROLLS+1)]
        r.extra=r.rolls=[dict(mean=round(s['mean'],1),std=round(s['std'],1),dark=round(s['dark'],2)) for s in S]
        duds=[i for i,s in enumerate(S) if s['dark']>.995 or s['std']<1.5]   # blank or flat
        dim=[i for i,s in enumerate(S) if i not in duds and s['mean']<4]          # very dim: for the review, not a failure
        r.lines.append(f'  NOTE {r.n}: very dim rolls {dim}' if dim else f'  NOTE {r.n}: no very dim rolls')
        same=[i for i in range(1,ROLLS+1) if diff(S[i]['img'],S[i-1]['img'])<1.0]
        r.check('first frame not blank',0 not in duds,r.rolls[0])
        r.check('no blank or flat rolls',not [i for i in duds if i],[(i,r.rolls[i]) for i in duds])
        r.check('every roll changes the picture',not same,same)
        r.check('no tour warnings',not r.warn,r.warn[:3])
    CASES['roll_'+src]=build; CHECKS['roll_'+src]=chk
for s in SOURCES: mk(s)

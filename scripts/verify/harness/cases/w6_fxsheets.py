"""Wave 6 (2026-12-09): Wallpaper's 17 groups and Gasket's Tile Sides x Tiles Per Vertex grid on Mandala, one still each
(checklist §6 Wallpaper FX / Gasket FX), plus a 20 s clip of each at its defaults with music (Bend/Twist moved on Gasket
halfway) for flicker and rim shimmer. Checks: no blank tile, each setting changes the picture. Pack: fxsheets."""
import os
from dsl import B
from w2_rolls import stats, diff
GROUPS=['p1','p2','pm','pg','pmm','pmg','pgg','cm','cmm','p4','p4m','p4g','p3','p3m1','p31m','p6','p6m']
GRID=[(p,q) for p in range(3,9) for q in range(3,9)]
CASES={}; CHECKS={}; ENVS={}
def base(b,f):
    b.audio='m60.wav'; b.st('load_source',deck='A',target='mandala'); b.st('crossfade',value=-1); b.st('fx_clear',deck='A')
    b.st('fx_filter',deck='A',slot=0,target=f); b.st('move',x=1279,y=719,durationSec=.1); b.st('output_view',value=1); b.t+=1.5
def wallpaper():
    b=B(); base(b,'wallpaper')
    for i,g in enumerate(GROUPS): b.st('fx_param',deck='A',slot=0,param='group',value=float(i)); b.t+=.6; b.shot(f'g{i:02d}',.05)
    b.st('fx_param',deck='A',slot=0,param='group',value=16.0); b.t+=.5; b.st('chapter',target='clip'); b.t+=20; return b
def gasket():
    b=B(); base(b,'gasket')
    for p,q in GRID:
        b.st('fx_param',deck='A',slot=0,param='tileSides',value=float(p)); b.st('fx_param',deck='A',slot=0,param='tilesPerVertex',value=float(q)); b.t+=.6; b.shot(f'p{p}q{q}',.05)
    b.st('fx_param',deck='A',slot=0,param='tileSides',value=4.0); b.st('fx_param',deck='A',slot=0,param='tilesPerVertex',value=5.0); b.t+=.5
    b.st('chapter',target='clip'); b.t+=10
    b.st('fx_param',deck='A',slot=0,param='bend',value=1.0,durationSec=5); b.st('fx_param',deck='A',slot=0,param='twist',value=.8,durationSec=5); b.t+=10; return b
def chk_for(labels):
    def chk(r):
        d=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}_shots'); S=[stats(os.path.join(d,l+'.png')) for l in labels]
        blank=[labels[i] for i,s in enumerate(S) if s['dark']>.995 or s['std']<1.5]
        same=[labels[i] for i in range(1,len(S)) if diff(S[i]['img'],S[i-1]['img'])<1.0]
        r.check('no blank tiles',not blank,blank); r.check('each setting changes the picture',not same,same); r.check('no tour warnings',not r.warn,r.warn[:3])
    return chk
CASES['fxs_wallpaper']=wallpaper; CHECKS['fxs_wallpaper']=chk_for([f'g{i:02d}' for i in range(17)])
CASES['fxs_gasket']=gasket; CHECKS['fxs_gasket']=chk_for([f'p{p}q{q}' for p,q in GRID])
# Rim shimmer is a 1080p question
CASES['fxs_gasket_1080']=gasket; CHECKS['fxs_gasket_1080']=chk_for([f'p{p}q{q}' for p,q in GRID]); ENVS['fxs_gasket_1080']=dict(LSD_TOUR_W='1920',LSD_TOUR_H='1080')

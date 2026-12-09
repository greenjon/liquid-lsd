"""Wave 5 (2026-12-09): one 40 s reel per source that has open look questions (checklist §4 Cymatics, §13 Generators),
fresh from the stock defaults, on a real techno cut: 20 s of breakdown, then the drop (cuts.json, trimmed to
w/music/reel_<id>.wav on first use). A few variants set one parameter (Escape Time families, Voronoi Shape/Weight).
Checks per frame strip (every 0.5 s): blank/flat frames, frozen picture, flicker (frame-to-frame jumps far above the
reel's own median). The clip with sound goes into the review pack (reels)."""
import json,os,subprocess
from dsl import B
from w2_rolls import stats, diff
H=os.path.dirname(os.path.abspath(__file__)); W=os.path.realpath(H+'/../../../../tests/web/.cache/harness/w')
CUTS=[c for c in (json.load(open(W+'/music/cuts.json')) if os.path.exists(W+'/music/cuts.json') else []) if not c['control']]
DUR=40.0; PRE=20.0
# (case, source, [(param NAME, value)], what to look at)
REELS=[
 ('chladni_cymatics','chladni_cymatics',[],'Plates read as thin lines (not blobs); the figure changes with the music, busier on the drop but not every beat.'),
 ('mandelbox','mandelbox',[],'Fluid on the drop, no flicker or banding, camera never inside a wall.'),
 ('kifs','kifs',[],'Shapes stay readable, motion follows the music.'),
 ('kifs_storm','kifs_storm',[],'The storm look holds together; the drop hits without flashing.'),
 ('icosa_h3','icosa_h3',[],'Icosahedral type with Vertex and two-tone colour: clean and stable.'),
 ('reaction_diffusion','reaction_diffusion',[],'Patterns grow and keep moving; no blackout or flat fill.'),
 ('lenia','lenia',[],'Creatures live through the breakdown and react to the drop; no extinction or white-out.'),
 ('cyclic_mutant','cyclic_mutant',[],'Rule mutates per bar without reseeding; stamps on hits; never static noise.'),
 ('kuramoto','kuramoto',[],'From static to spirals to one pulsing frame; the drop locks the field.'),
 ('superformula','superformula',[],'2D shapes: crisp, morphs follow the music.'),
 ('superformula_3d','superformula_3d',[],'Heavy 3D supershape: no fin-edge artefacts, smooth rotation.'),
 ('superformula_3d_glass','superformula_3d',[('ColorMethod',2.0)],'Glass phase: refraction reads well, not muddy.'),
 ('voronoi_cells','voronoi_cells',[],'Cells with the new Shape and Weight defaults.'),
 ('voronoi_cells_shape','voronoi_cells',[('Shape',1.0),('Weight',0.7)],'Shape and Weight turned up: distinct look, no seams.'),
 ('voronoi_dive','voronoi_dive',[],'Endless dive; the handover between levels never jumps.'),
 ('escape_time','escape_time',[],'Classic family at its defaults.'),
 ('escape_time_tricorn','escape_time',[('FractalType',3.0),('Plane',1.0)],'Tricorn, Mandelbrot set.'),
 ('escape_time_hybrid','escape_time',[('FractalType',4.0),('Rule',4.0)],'Hybrid, Three-Way rule.'),
 ('spectrogram','spectrogram',[],'Spectrogram: full axis, not burnt in on loud parts, still alive in the breakdown.'),
 ('scope','scope',[],'Scope: trace readable, follows the music.'),
 ('gyroid_hyperspace','gyroid_hyperspace',[],'Gyroid: the hard cut through walls, acceptable or not?'),
]
CASES={}; CHECKS={}
def track(i):
    c=CUTS[i%len(CUTS)]; out=f"{W}/music/reel_{c['id']}.wav"
    if not os.path.exists(out):
        a=max(0.0,c['bd_end']-PRE)
        subprocess.run(['ffmpeg','-v','error','-y','-ss',str(a),'-t',str(DUR),'-i',os.path.realpath(W+'/../'+c['file']),out],check=True)
    return c,out
def mk(i,name,src,params,ask):
    def build():
        c,wav=track(i); b=B(); b.audio=wav; b.st('load_source',deck='A',target=src); b.st('crossfade',value=-1); b.t+=.3
        for k,v in params: b.st('set_param',deck='A',param=k,value=v)
        b.st('move',x=1279,y=719,durationSec=.1); b.st('output_view',value=1)
        t=1.0
        while t<DUR-.5: b.t=t; b.shot(f's{int(t*10):04d}',.02); t+=.5
        b.t=DUR; return b
    def chk(r):
        d=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}_shots')
        fs=sorted(f for f in os.listdir(d) if f.startswith('s'))
        S=[stats(os.path.join(d,f)) for f in fs]
        D=[diff(S[j]['img'],S[j-1]['img']) for j in range(1,len(S))]
        med=sorted(D)[len(D)//2] if D else 0
        blank=[fs[j] for j,s in enumerate(S) if s['dark']>.995 or s['std']<1.5]
        frozen=max((len(x) for x in ''.join('1' if v<.3 else '0' for v in D).split('0')),default=0)*.5
        spikes=[round(1+j*.5+.5,1) for j,v in enumerate(D) if j>=3 and med>0 and v>max(6*med,12)]  # first 2.5 s: the source settling in
        r.extra=dict(track=CUTS[i%len(CUTS)]['id'],drop_at=PRE,median_change=round(med,2),flicker_at=spikes[:10],frozen_s=frozen,blank=len(blank),
                     mean=round(sum(s['mean'] for s in S)/max(1,len(S)),1))
        r.check('no blank or flat frames',not blank,blank[:5])
        r.check('picture never frozen 3 s or more',frozen<3,frozen)
        r.lines.append(f'  NOTE {r.n}: frame-to-frame jumps over 6x the median at {spikes[:10]} s' if spikes else f'  NOTE {r.n}: no flicker spikes')
        r.check('no tour warnings',not r.warn,r.warn[:3])
    CASES['reel_'+name]=build; CHECKS['reel_'+name]=chk; ASK['reel_'+name]=ask
ASK={}
for i,(n,s,p,a) in enumerate(REELS): mk(i,n,s,p,a)

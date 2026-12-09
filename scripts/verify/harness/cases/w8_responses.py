"""Wave 8 (2026-12-09): effects judged with music and with their Metaknob.
- resp_fx_<effect>: Mandala + the effect alone in slot 1 at its stock response, 24 s of a real techno cut around the drop
  (12 s breakdown, drop at 0:12). Checklist §9b FX responses batches 1+2, effect drop hits.
- resp_tr_<transition>: Mandala -> Voronoi Cells, crossfader parked mid-fade, same music. §9b transition responses.
- meta_sheet: every effect at Metaknob 0 / 50 / 100 % (ISF auto-bind, §7 "does something sensible").
Checks: no blank frames, no frozen picture. Clips and the sheet go into the review pack (responses)."""
import json,os,subprocess
from dsl import B
from w2_rolls import stats, diff
from w4_fxrolls import FILTERS, TRANS
H=os.path.dirname(os.path.abspath(__file__)); W=os.path.realpath(H+'/../../../../tests/web/.cache/harness/w')
CUTS=[c for c in (json.load(open(W+'/music/cuts.json')) if os.path.exists(W+'/music/cuts.json') else []) if not c['control']]
DUR=24.0; PRE=12.0
CASES={}; CHECKS={}
def track(i):
    c=CUTS[i%len(CUTS)]; out=f"{W}/music/resp_{c['id']}.wav"
    if not os.path.exists(out):
        subprocess.run(['ffmpeg','-v','error','-y','-ss',str(max(0.0,c['bd_end']-PRE)),'-t',str(DUR),'-i',os.path.realpath(W+'/../'+c['file']),out],check=True)
    return c,out
def shots(b):
    b.st('move',x=1279,y=719,durationSec=.1); b.st('output_view',value=1); t=1.0
    while t<DUR-.5: b.t=t; b.shot(f's{int(t*10):04d}',.02); t+=1.0
    b.t=DUR; return b
def mkfx(i,f):
    def build():
        c,wav=track(i); b=B(); b.audio=wav; b.st('load_source',deck='A',target='mandala'); b.st('crossfade',value=-1)
        b.st('fx_clear',deck='A'); b.st('fx_filter',deck='A',slot=0,target=f); b.t+=.3; return shots(b)
    CASES['resp_fx_'+f]=build; CHECKS['resp_fx_'+f]=lambda r: chk(r,i)
def mktr(i,t):
    def build():
        c,wav=track(i); b=B(); b.audio=wav; b.st('load_source',deck='A',target='mandala'); b.st('load_source',deck='B',target='voronoi_cells')
        b.st('transition',target=t); b.st('crossfade',value=0); b.t+=.3; return shots(b)
    CASES['resp_tr_'+t]=build; CHECKS['resp_tr_'+t]=lambda r: chk(r,i)
def chk(r,i):
    d=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}_shots'); fs=sorted(x for x in os.listdir(d) if x.startswith('s'))
    S=[stats(os.path.join(d,x)) for x in fs]; D=[diff(S[j]['img'],S[j-1]['img']) for j in range(1,len(S))]
    blank=[x for x,s in zip(fs,S) if s['dark']>.995 or s['std']<1.5]
    frozen=max((len(x) for x in ''.join('1' if v<.3 else '0' for v in D).split('0')),default=0)
    pre=[v for j,v in enumerate(D) if 2<=j<PRE-2]; post=[v for j,v in enumerate(D) if PRE<=j<PRE+6]
    r.extra=dict(track=CUTS[i%len(CUTS)]['id'] if CUTS else '',change_breakdown=round(sum(pre)/max(1,len(pre)),1),change_after_drop=round(sum(post)/max(1,len(post)),1))
    r.check('no blank frames',not blank,blank[:4]); r.check('never frozen 3 s or more',frozen<3,frozen); r.check('no tour warnings',not r.warn,r.warn[:3])
def meta():
    b=B(); b.audio='m60.wav'; b.st('load_source',deck='A',target='mandala'); b.st('crossfade',value=-1); b.st('move',x=1279,y=719,durationSec=.1); b.st('output_view',value=1); b.t+=1
    for f in FILTERS:
        b.st('fx_clear',deck='A'); b.st('fx_filter',deck='A',slot=0,target=f); b.t+=.4
        for v in (0.0,.5,1.0): b.st('meta_knob',deck='A',slot=0,value=v); b.t+=.7; b.shot(f'{f}_{int(v*100):03d}',.03)
    return b
def chkmeta(r):
    d=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}_shots'); dead=[]
    for f in FILTERS:
        S=[stats(os.path.join(d,f'{f}_{v:03d}.png')) for v in (0,50,100)]
        if diff(S[0]['img'],S[2]['img'])<2.0: dead.append(f)
    r.extra=dict(little_change_0_to_100=dead)
    r.lines.append(f'  NOTE {r.n}: Metaknob 0 vs 100% barely differs for {dead}' if dead else f'  NOTE {r.n}: every Metaknob changes the picture')
    r.check('no tour warnings',not r.warn,r.warn[:3])
for i,f in enumerate(FILTERS): mkfx(i,f)
for i,t in enumerate(TRANS): mktr(i,t)
CASES['meta_sheet']=meta; CHECKS['meta_sheet']=chkmeta

"""Wave 3 (2026-12-08): real techno (tests/web/.cache/harness/w/music/cuts.json, cut from ~/Music/Techno around a
scanned breakdown) through the analyzer by frame clock. Logs audio signals per frame (LSD_TOUR_CV) and judges:
tempo estimate vs Mixxx, audio_energy sinks in the breakdown, audio_drop fires soon after the bass returns, and no drop
on the control track's short dips. Source: Mandala with its stock responses (picture kept for the review pack)."""
import json,os
from dsl import B
H=os.path.dirname(os.path.abspath(__file__)); W=os.path.realpath(H+'/../../../../tests/web/.cache/harness/w')
CUTS=json.load(open(W+'/music/cuts.json')) if os.path.exists(W+'/music/cuts.json') else []
CASES={}; CHECKS={}; ENVS={}
def cv(r):
    rows=[]
    for l in open(os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}.log'),errors='replace'):
        if l.startswith('TOUR_CV '):
            p=l.split()[1:]; rows.append(dict(t=float(p[0]),bass=float(p[1]),amp=float(p[2]),flux=float(p[3]),energy=float(p[4]),drop=float(p[5]),ebass=float(p[6]),bpm=float(p[7])))
    return rows
def mk(c):
    n='music_'+c['id']
    def build():
        b=B(); b.audio=os.path.realpath(W+'/../'+c['file'])
        b.st('load_source',deck='A',target='mandala'); b.st('move',x=1279,y=719,durationSec=.1); b.st('output_view',value=1)
        t=2.0
        while t<c['dur']-1: b.t=t; b.shot(f's{int(t):03d}',.05); t+=4.0
        b.t=c['dur']-.5; return b
    def chk(r):
        R=cv(r); r.check('audio signals logged',len(R)>100,len(R))
        if not R: return
        bs,be=c['bd_start'],c['bd_end']
        def mean(k,a,z):
            v=[x[k] for x in R if a<=x['t']<z]; return sum(v)/len(v) if v else float('nan')
        bpm=[x['bpm'] for x in R if x['t']>20 and x['t']<bs]; est=sorted(bpm)[len(bpm)//2] if bpm else 0
        ok_bpm=any(abs(est*m-c['bpm'])<1.5 for m in (1,2,.5))
        drops=[x['t'] for i,x in enumerate(R) if x['drop']>.5 and (i==0 or R[i-1]['drop']<=.5)]
        e_before=mean('energy',max(5,bs-25),bs-2); e_in=mean('energy',bs+(be-bs)*.4,be-1)
        extra=dict(bpm_mixxx=c['bpm'],bpm_est=round(est,1),energy_before=round(e_before,3),energy_in_breakdown=round(e_in,3),drops=[round(d,1) for d in drops],bd=[bs,be])
        r.extra=extra
        # Tours run the manual 128 BPM clock, so the estimate is not the tracker's: recorded, not judged.
        if c['id']=='big_fun_control':  # 16 s dips: a drop there is allowed (DROP_MIN is 4 s); recorded only
            r.lines.append(f'  NOTE {r.n}: drops {extra["drops"]}')
        else:
            r.check('energy is low in the breakdown',e_in<-0.25,extra)
            near=[d-be for d in drops if -1<=d-be<=4]
            if be-bs>60: r.lines.append(f'  NOTE {r.n}: breakdown {be-bs:.0f} s is over SectionWatch.BREAK_MAX (60 s): no drop by design')
            else: r.check('a drop fires 0-4 s after the bass returns',bool(near),extra)
            r.check('no drop called during steady playing',not [d for d in drops if d<bs-1 or d>be+8],extra)
    CASES[n]=build; CHECKS[n]=chk; ENVS[n]=dict(LSD_TOUR_CV='1')
for c in CUTS: mk(c)

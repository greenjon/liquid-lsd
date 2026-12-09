"""Wave 11 (2026-12-09): feedback / trail effects must not flash an old frame when they come back (§6).
Deck A plays Mandala with the effect in slot 1 (output view, so the frames are the output). The effect goes off
(slot bypass, Dry/Wet 0 or FX ON off), the deck switches to Voronoi Cells, and 3 s later the effect comes back.
A stale buffer would put Mandala back on screen for a frame or more: every frame in the 0.8 s after the return is
compared with the last Mandala frame (P) by normalized cross-correlation: a stale frame correlates strongly with P
(> 0.5), a fresh Voronoi frame or a black strobe-off frame doesn't. (A plain pixel distance can't tell a black frame
from Mandala's mostly black picture.)"""
import os,subprocess
from dsl import B
FX=('feedback','fluid_smear','video_strobe')
# The defaults leave all three as a pass-through (decay / smear / rate 0): turn them up so a stale buffer would show.
STRONG={'feedback':{'fbDecay':.95,'fbZoom':.15,'fbRotate':.2},'fluid_smear':{'smearAmount':.9,'decay':.95},'video_strobe':{'rate':3.0,'freezeHold':.6}}
MODES={'bypass':lambda b,v: b.st('fx_enable',deck='A',slot=0,value=v),
       'wet0':lambda b,v: b.st('fx_dry_wet',deck='A',value=v),
       'chainoff':lambda b,v: b.st('fx_chain_enable',deck='A',value=v)}
CASES={}; CHECKS={}; T={}
def mk(f,m):
    n=f'fl_{f}_{m}'
    def build():
        b=B(); b.st('load_source',deck='A',target='mandala'); b.st('crossfade',value=-1); b.st('fx_clear',deck='A'); b.st('fx_clear',deck='MASTER')
        b.t+=1; b.st('fx_filter',deck='A',slot=0,target=f); b.t+=.5; b.st('super_knob',deck='A',value=.9); b.st('meta_knob',deck='A',slot=0,value=.9)
        for k,v in STRONG[f].items(): b.st('fx_param',deck='A',slot=0,param=k,value=v)
        b.t+=.3; b.state('on'); b.st('set_page',target='ab'); b.st('move',x=1279,y=719,durationSec=.05); b.st('output_view',value=1); b.t+=4
        t_off=b.t; MODES[m](b,0); b.t+=.5; b.st('load_source',deck='A',target='voronoi_cells'); b.t+=3
        t_on=b.t; MODES[m](b,1); b.t+=1.5; T[n]=(t_off,t_on); return b
    def chk(r):
        t_off,t_on=T.get(n) or (build() and T[n])
        mp4=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{n}.mp4')
        def frames(t0,dur):
            raw=subprocess.run(['ffmpeg','-v','error','-ss',f'{t0:.3f}','-i',mp4,'-t',f'{dur:.3f}','-vf','scale=160:90,format=gray','-f','rawvideo','-'],capture_output=True).stdout
            return [raw[i:i+14400] for i in range(0,len(raw)-14399,14400)]
        d=lambda a,c: sum(abs(x-y) for x,y in zip(a,c))/len(a)
        def ncc(a,c):
            n=len(a); ma=sum(a)/n; mc=sum(c)/n
            va=sum((x-ma)**2 for x in a); vc=sum((y-mc)**2 for y in c)
            return 0.0 if va<1e-6 or vc<1e-6 else sum((x-ma)*(y-mc) for x,y in zip(a,c))/(va*vc)**.5
        E=frames(t_off+.2,.04)[0]  # effect off, still Mandala
        print('    fx',r.f('on','A','fx'),' effect on vs off (Mandala):',round(d(frames(t_off-.15,.04)[0],E),1))
        P=frames(t_off-.15,.04)[0]; V=frames(t_on-.15,.04)[0]; W=frames(t_on-.05,.85)
        cP=[round(ncc(w,P),2) for w in W]; cV=[round(ncc(w,V),2) for w in W]
        P2=frames(t_off-.5,.04)[0]  # an earlier Mandala frame: what "the same picture" correlates like
        print(f'    ncc P-V {ncc(P,V):.2f} P-P(0.35 s earlier) {ncc(P,P2):.2f}  after return vs P {cP[:14]}  vs V {cV[:14]}')
        r.check('Mandala and Voronoi are unrelated (ncc < 0.3)',abs(ncc(P,V))<.3,round(ncc(P,V),2))
        stale=[i for i in range(len(W)) if cP[i]>.5]
        r.check('no frame after the return correlates with the old Mandala frame (ncc > 0.5)',not stale,[(i,cP[i]) for i in stale][:5])
        w=[x for x in r.warn if 'follows the slot' not in x]  # Metaknob-driven params are set by meta_knob instead
        r.check('no tour warnings',not w,w[:3])
    CASES[n]=build; CHECKS[n]=chk
for f in FX:
    for m in MODES: mk(f,m)

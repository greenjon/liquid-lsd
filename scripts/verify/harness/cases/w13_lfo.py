"""Wave 13 (2026-12-09): one LFO per parameter (§9, 2026-11-29): the stock Mandala and Mutant Automaton parameters that
had two LFOs now carry one LFO modulator (the second shape lives in it as LFO 2), and the LFO tab shows no
"Modulator 1 / 2" headers."""
import os,re
from dsl import B
CASES={}; CHECKS={}
PARAMS=[('A','Mandala','L3'),('A','Mandala','Hue Offset'),('A','Mandala','Recipe Select'),('B','Cyclic mutant','Mutate')]  # Mutant Automaton's display name in the app
lab=lambda d,p: f"{d}_{p.replace(' ','_')}"
def keys(b,l): b.t+=.1; b.st('audit_keys',target=l); b.t+=.05; return b
def lfo_one():
    b=B(); b.st('load_source',deck='A',target='mandala'); b.st('load_source',deck='B',target='cyclic_mutant'); b.t+=2; b.state('s')
    for d,src,p in PARAMS: b.st('audit_mods',param=f"Deck {d}/{src}/{p}",target=lab(d+src.replace(' ',''),p)); b.t+=.05
    b.st('open_params',target='deckA'); b.t+=1.2; b.click('cv_Deck A/Mandala/L3_lfo'); b.t+=.8; keys(b,'ed'); b.shot('ed')
    return b
def chk(r):
    print('    B src',r.f('s','B','src'))
    n={k:(None if v.startswith('null') else v.count('CvModulator(')) for k,v in r.mods.items()}
    lfo={k:v.count('sourceId=lfo') for k,v in r.mods.items()}
    print('    modulators',n,'lfo',lfo)
    found={k:v for k,v in n.items() if v is not None}
    # Mutate also has its audio_drop section modulator (stock section responses); only the LFO count matters here.
    r.check('Mandala L3, Hue Offset, Recipe Select and Mutant Mutate each have exactly one LFO',
            len(found)==4 and all(lfo[k]==1 for k in found),(found,lfo))
    p=os.path.join(os.path.dirname(r.lib),'..','out',f'keys_c_{r.n}_ed.txt'); k=open(p).read().split('\n') if os.path.exists(p) else []
    hdr=[x for x in k if re.search(r'Modulator [12]',x)]
    print('    editor keys with LFO',[x for x in k if 'LFO' in x or 'lfo' in x][:20])
    r.check('the LFO tab has no "Modulator 1 / 2" headers',bool(k) and not hdr,hdr[:5])
CASES['lfo_one']=lfo_one; CHECKS['lfo_one']=chk

"""Wave 12 (2026-12-09): single checklist items (§6).
- fx_shortlist_tip: the slot name's tooltip shows the shortlist position; Ctrl + wheel over the name walks the
  effect's category and off its end into the favorites (the stepping rule itself is FxShortlistTest)."""
import json,re
from dsl import B
CASES={}; CHECKS={}; SETUP={}; ENVS={}
FAVS=['kaleidoscope','bloom','invert']
def fx_shortlist_tip():
    b=B(); b.tips=True; b.st('load_source',deck='A',target='mandala'); b.st('fx_clear',deck='A'); b.st('fx_filter',deck='A',slot=0,target='gradient_map'); b.st('set_page',target='ab'); b.t+=1.2
    b.go('fxcell_deckA_fx_0'); b.t+=1.5; b.state('s0')
    for i in range(1,15):
        b.st('mark',target=f'step{i}'); b.st('mod',target='ctrl',value=1); b.st('scroll',value=-1,dt=.05); b.st('mod',target='ctrl',value=0,dt=.05); b.t+=1.2; b.state(f's{i}')
    return b
def chk_tip(r):
    fx=[(r.f(f's{i}','A','fx') or '').strip('[]').split(',')[0] for i in range(15)]
    tips=[t for _,t in r.tips if 'Shortlist:' in t]
    pos=[re.search(r'Shortlist: ([^\\\n]*?)(?: \\n|\\n|$)',t) for t in tips]; pos=[p[1].strip() for p in pos if p]
    print('    effects',fx); print('    positions',pos)
    r.check('the slot name tooltip shows the shortlist position',bool(pos) and bool(re.search(r'\d+/\d+',pos[0])),pos[:2])
    r.check('Ctrl + wheel steps the effect',len(set(fx))>3,fx)
    cat=[p for p in pos if not p.startswith('★')]; fav=[p for p in pos if p.startswith('★')]
    r.check('the walk starts in the category and later lands in the favorites',bool(cat) and bool(fav) and pos.index(fav[0])>pos.index(cat[0]),pos)
    first_fav=next((i for i,p in enumerate(pos) if p.startswith('★')),None)
    r.check('the first favorite reached is the first starred (Kaleidoscope, ★ 1/3)',first_fav is not None and pos[first_fav].startswith('★ 1/3'),pos)
CASES['fx_shortlist_tip']=fx_shortlist_tip; CHECKS['fx_shortlist_tip']=chk_tip
SETUP['fx_shortlist_tip']=lambda L: json.dump(FAVS,open(L+'/fx_shortlist.json','w'))

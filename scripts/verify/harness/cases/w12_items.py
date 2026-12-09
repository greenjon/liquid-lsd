"""Wave 12 (2026-12-09): single checklist items (§6).
- fx_shortlist_tip: the slot name's tooltip shows the shortlist position; Ctrl + wheel over the name walks the
  effect's category and off its end into the favorites (the stepping rule itself is FxShortlistTest)."""
import json,re,os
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

# ---- §16c: a saved and a renamed preset show in the Sources list at once and stay
def keys(b,l): b.t+=.1; b.st('audit_keys',target=l); b.t+=.05; return b
def kf(r,l):
    import os
    p=os.path.join(os.path.dirname(r.lib),'..','out',f'keys_c_{r.n}_{l}.txt')
    return open(p).read().split('\n') if os.path.exists(p) else []
def save_rename_list():
    b=B(); b.st('load_source',deck='A',target='mandala'); b.t+=1.2
    b.click('perf_src_more_A'); b.t+=.4; b.click('m:Save As...'); b.t+=.6; b.typ('tt_saved_now'); b.t+=1
    b.search('tt_saved'); b.t+=.4; keys(b,'k1'); b.t+=3; keys(b,'k1b')
    b.rclick('browser_row_src_tt_saved_now'); b.t+=.3; b.click('m:Rename...'); b.t+=.4; b.key('ctrl+a',.1); b.typ('tt_renamed_now'); b.t+=1
    b.search('tt_'); b.t+=.4; keys(b,'k2'); b.t+=3; keys(b,'k2b'); b.state('s'); return b
def chk_save(r):
    row=lambda n: f'browser_row_src_{n}'
    k={l:kf(r,l) for l in ('k1','k1b','k2','k2b')}
    print('    tt rows',{l:[x for x in v if 'browser_row_src_tt_' in x] for l,v in k.items()})
    r.check('it shows in the Sources list at once and stays',row('tt_saved_now') in k['k1'] and row('tt_saved_now') in k['k1b'])
    r.check('renamed on disk',r.exists('presets/tt_renamed_now.lsd') and not r.exists('presets/tt_saved_now.lsd'))
    r.check('the new name shows at once and stays, the old one is gone',row('tt_renamed_now') in k['k2'] and row('tt_renamed_now') in k['k2b'] and row('tt_saved_now') not in k['k2b'])
CASES['save_rename_list']=save_rename_list; CHECKS['save_rename_list']=chk_save

# ---- §6b: File > Restore Factory Presets adds what is missing and overwrites nothing
def restore_setup(L):
    import os,json
    os.remove(L+'/presets/ambient-crystal.lsd'); os.remove(L+'/fx_chains/warmth.lsdfxchain')
    p=L+'/presets/bass-mandala.lsd'; d=json.load(open(p)); d['tt_user_edit']=1; json.dump(d,open(p,'w'))
def restore_factory():
    b=B(); b.t+=.5; b.click('m:File'); b.t+=.4; b.click('m:Restore Factory Presets...'); b.t+=.6; keys(b,'dlg'); b.shot('dlg')
    b.click('btn_Restore Defaults'); b.t+=1.5; b.shot('after'); return b
def chk_restore(r):
    print('    dialog buttons',[x for x in kf(r,'dlg') if 'Restore' in x or 'Cancel' in x])
    r.check('a deleted factory preset and chain come back',r.exists('presets/ambient-crystal.lsd') and r.exists('fx_chains/warmth.lsdfxchain'))
    r.check('your edited copy of a factory preset is not overwritten','tt_user_edit' in open(r.lib+'/presets/bass-mandala.lsd').read())
    toast=[l.split('TOUR_TOAST ',1)[1].strip() for l in open(os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}.log'),errors='replace') if 'TOUR_TOAST ' in l]
    print('    toasts',toast)
    r.check('a message says what came back, chains included',any(t.startswith('Restored') and '1 preset' in t and '1 FX chain' in t for t in toast),toast)
CASES['restore_factory']=restore_factory; CHECKS['restore_factory']=chk_restore; SETUP['restore_factory']=restore_setup

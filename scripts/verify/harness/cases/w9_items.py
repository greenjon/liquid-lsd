"""Wave 9 (2026-12-09): single checklist items, scripted one by one (§6, §7).
- link_auto / link_unlinked: an old fxLinkDefault=AUTO preference reads Linked; UNLINKED gives unlinked slots (§7).
- fx_mid: middle-click on the Super Knob does nothing; on a focused parameter knob it resets that parameter (§6).
- fx_focus_same: turning slot focus on changes no value (§7 Rate / speed)."""
import json,os,re
from dsl import B
CASES={}; CHECKS={}; SETUP={}; ENVS={}
def prefs(**kv):
    def f(L): open(L+'/../lsd-preferences.properties','w').write(''.join(f'{k}={v}\n' for k,v in kv.items()))
    return f
def chain(b,l): b.st('audit_chain',deck='A',target=l); b.t+=.1
def setup_fx(b,f='bloom'):
    b.st('load_source',deck='A',target='mandala'); b.st('fx_clear',deck='A'); b.st('fx_filter',deck='A',slot=0,target=f); b.st('set_page',target='ab'); b.t+=1.2
def chainc(r,l):
    log=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}.log')
    for x in open(log,errors='replace'):
        if x.startswith(f'TOUR_CHAINC {l} '): return json.loads(x.split(' ',2)[2])
    return None
def params(c):
    out={}
    def walk(o,p=''):
        if isinstance(o,dict):
            for k,v in o.items(): walk(v,p+'/'+k)
        elif isinstance(o,list):
            for i,v in enumerate(o): walk(v,p+f'[{i}]')
        elif isinstance(o,(int,float)) and not isinstance(o,bool): out[p]=o
    walk(c); return out
def links(r,l):
    st=r.st.get(l) if hasattr(r,'st') and isinstance(r.st,dict) else None
    raw=st.get('_raw','') if st else ''
    m=re.search(r'A_fx: links=\[([^\]]*)\]',raw); return m[1] if m else None
def nolink_setup(val):
    def f(L):
        prefs(fxLinkDefault=val)(L)
        d=json.load(open(L+'/fx_chains/tt_chain.lsdfxchain')); d.pop('slotSuperKnobLink',None); d['name']='tt_nolink'
        json.dump(d,open(L+'/fx_chains/tt_nolink.lsdfxchain','w'))
    return f
def mk_link(n,val,expect):
    # The preference applies to a chain with no saved link flags (FxLinkDefaults): load one.
    def build():
        b=B(); b.st('load_source',deck='A',target='mandala'); b.st('fx_chain',deck='A',target='library/fx_chains/tt_nolink.lsdfxchain'); b.t+=1.2; b.state('s'); return b
    def chk(r):
        got=links(r,'s'); r.check(f'fxLinkDefault={val}: new slots are {expect}',got is not None and all(x.strip()==('true' if expect=='linked' else 'false') for x in got.split(',')[:2]),got)
    CASES[n]=build; CHECKS[n]=chk; SETUP[n]=nolink_setup(val); ENVS[n]={'LSD_TOUR_PERSIST':'1'}
mk_link('link_auto','AUTO','linked'); mk_link('link_unlinked','UNLINKED','unlinked')
def fx_mid():
    b=B(); setup_fx(b); b.st('super_knob',deck='A',value=.6); b.t+=.4; b.state('s0')
    b.mclick('perf_0_r1_c0'); b.t+=.5; b.state('s1')
    b.click('btnid_slot_focus_deckA_fx_0'); b.t+=.6; chain(b,'c0'); b.st('audit_keys',target='focus'); b.t+=.05
    b.state('k0'); b.go('perf_0_r1_c1'); b.t+=.2; b.st('drag',dx=0,dy=-80,durationSec=.4); b.t+=1.0; chain(b,'c1'); b.state('k1')
    b.mclick('perf_0_r1_c1'); b.t+=.6; chain(b,'c2'); b.state('k2'); b.shot('after'); return b
def chk_mid(r):
    sup=[re.search(r'super=([0-9.]+)',r.st[l]['_raw'])[1] if l in r.st else None for l in ('s0','s1')]
    r.check('middle-click on the Super Knob leaves it alone',sup[0] is not None and sup[0]==sup[1],sup)
    # Perform knob values come from the (fake) Twister's knob lights: row 1 (Deck A FX) is knobs 4-7 on the ab page.
    K=[r.knobs(l) for l in ('k0','k1','k2')]; v=[k[5]['v'] if len(k)>5 and k[5] else None for k in K]
    print('    knob2 (A FX) values', v, 'all', [[x['v'] if x else None for x in k[:8]] for k in K])
    r.check('dragging focus knob 2 changes it',None not in v and abs(v[1]-v[0])>.02,v)
    r.check('middle-click puts it back to its default',None not in v and abs(v[2]-v[0])<.02,v)
CASES['tw_fx_mid']=fx_mid; CHECKS['tw_fx_mid']=chk_mid
def fx_focus_same():
    b=B(); setup_fx(b,'radial_blur'); chain(b,'c0'); b.click('btnid_slot_focus_deckA_fx_0'); b.t+=.8; chain(b,'c1')
    b.click('btnid_slot_focus_deckA_fx_0'); b.t+=.8; chain(b,'c2'); return b
def chk_focus(r):
    P=[params(chainc(r,l) or {}) for l in ('c0','c1','c2')]
    diff=[k for k in P[0] if P[0].get(k)!=P[1].get(k) or P[1].get(k)!=P[2].get(k)]
    r.check('chain dumped',bool(P[0]),len(P[0]))
    r.check('focus on and off changes no value',not diff,[(k,P[0].get(k),P[1].get(k),P[2].get(k)) for k in diff][:6])
CASES['fx_focus_same']=fx_focus_same; CHECKS['fx_focus_same']=chk_focus

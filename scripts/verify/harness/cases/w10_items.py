"""Wave 10 (2026-12-09): single checklist items, scripted one by one (§2, §6, §7, §16c). All pass.
- undo_*: what Ctrl+Z undoes after Library actions, against presets_and_library.md (preset loads and queue edits undo;
  Library loads of transitions and knob turns don't).
- tw_super_tap: a tap on an FX row's Super Knob switch does nothing; Shift + tap links / unlinks all three slots (§7).
- tw_fx_fewer: replace a focused effect (on its second parameter page) with one with fewer parameters: the row follows (§6).
- sess_1 / sess_2: a restart restores the session (decks, chain) with the previous-session startup (§16c)."""
import json,os,re
from dsl import B
CASES={}; CHECKS={}; SETUP={}; ENVS={}; KEEP_LIB=set()
class T(B):
    """Simulated Twister on bank 0 (A/B page): knob k = 0..15, channel 0 turns, 1 switches, 3 side buttons."""
    def cc(s,ch,n,v,w=.07): s.st('midi',target=f'{ch}:{n}:{v}',dt=.0); s.t+=w; return s
    def press(s,k): return s.cc(1,k,127)
    def rel(s,k): return s.cc(1,k,0)
    def tap(s,k,w=.4): s.press(k); s.rel(k); s.t+=w; return s
    def shift(s,on=1): return s.cc(3,10,127 if on else 0)
    def stap(s,k,w=.4): s.shift(1); s.tap(k,0); s.shift(0); s.t+=w; return s
    def wake(s): s.t+=1.2; s.cc(0,0,65); s.cc(0,0,63); s.t+=1.2; return s
def links(r,l):
    m=re.search(r'A_fx: links=\[([^\]]*)\]',r.st.get(l,{}).get('_raw','')); return m[1].replace(' ','') if m else None
def trans(r,l):
    m=re.search(r'trans=(.*?) xf=',r.st.get(l,{}).get('_raw','')); return m[1] if m else None

# ---- undo after Library actions
def undo_preset():
    b=B(); b.st('load_source',deck='A',target='mandala'); b.t+=1; b.state('a')
    b.search('bass-mandala'); b.t+=.4; b.dbl('browser_row_src_bass-mandala'); b.t+=1.5; b.state('b')
    b.key('ctrl+z',1.2); b.state('c'); return b
def chk_preset(r):
    # A double-click loads a preset onto the deck the crossfader is away from (here B).
    s=[(r.f(l,'B','src'),r.f(l,'B','file')) for l in 'abc']; print('   B',s)
    r.check('double-click loads the preset onto the inactive deck (B)',s[1]!=s[0] and 'bass-mandala' in str(s[1][1]),s)
    r.check('Ctrl+Z puts the previous deck back',s[2]==s[0],s)
CASES['undo_preset']=undo_preset; CHECKS['undo_preset']=chk_preset
def undo_queue():
    b=B(); b.search('bass-mandala'); b.t+=.4; b.click('browser_row_src_bass-mandala'); b.key('q',.6); b.state('a')
    b.key('ctrl+z',1); b.state('b'); return b
def chk_queue(r):
    q=[r.q(l)[0] for l in 'ab']; print('   QAB',q)
    r.check('Q adds to the A/B queue',q[0] is not None and len(q[0])==1,q)
    r.check('Ctrl+Z takes it off again',q[1]==[],q)
CASES['undo_queue']=undo_queue; CHECKS['undo_queue']=chk_queue
def undo_trans():
    b=B(); b.state('a'); b.tab('trans'); b.search('film'); b.t+=.4; b.dbl('browser_row_trans_film_burn'); b.t+=1.5; b.state('b')
    b.key('ctrl+z',1.2); b.state('c'); return b
def chk_trans(r):
    t=[trans(r,l) for l in 'abc']; print('   trans',t)
    r.check('double-click loads the transition',t[1]!=t[0],t)
    r.check('as documented, Ctrl+Z does not undo a Library transition load (and nothing else changes)',t[2]==t[1],t)
CASES['undo_trans']=undo_trans; CHECKS['undo_trans']=chk_trans
def tw_undo_knob():
    # Loading B last puts an undoable step on top: Ctrl+Z must take that back and leave A's knob turn alone.
    b=T(); b.st('load_source',deck='A',target='mandala'); b.t+=.5; b.st('load_source',deck='B',target='kifs'); b.st('set_page',target='ab'); b.t+=1.2; b.wake(); b.state('a')
    b.go('perf_0_r0_c1'); b.t+=.2; b.st('drag',dx=0,dy=-80,durationSec=.4); b.t+=1; b.state('b')
    b.key('ctrl+z',1); b.state('c'); return b
def chk_knob(r):
    v=[(r.knobs(l)[1] or {}).get('v') for l in 'abc']; src=[(r.f(l,'A','src'),r.f(l,'B','src')) for l in 'abc']; print('   knob2',v,src)
    r.check('dragging the Perform knob moves it',None not in v and abs(v[1]-v[0])>.02,v)
    r.check('Ctrl+Z skips the knob turn (not undoable) and undoes the B load before it',None not in v and abs(v[2]-v[1])<.01 and src[2]==('Mandala','EMPTY'),(v,src))
CASES['tw_undo_knob']=tw_undo_knob; CHECKS['tw_undo_knob']=chk_knob

# ---- Super Knob switch
def tw_super_tap():
    b=T(); b.st('load_source',deck='A',target='mandala'); b.st('fx_chain',deck='A',target='library/fx_chains/crt.lsdfxchain'); b.st('set_page',target='ab'); b.t+=1.2; b.wake()
    b.st('super_knob',deck='A',value=.3); b.t+=.4; b.state('a')
    b.tap(4,.8); b.state('b'); b.stap(4,.8); b.state('c'); b.stap(4,.8); b.state('d'); return b
def chk_super(r):
    L=[links(r,l) for l in 'abcd']; sup=[r.f(l,'A_fx','super') for l in 'abcd']; on=[r.f(l,'A_chain','on') for l in 'abcd']; fx=[r.f(l,'A','fx') for l in 'abcd']
    print('   links',L,'super',sup,'on',on)
    r.check('tap on the Super Knob changes nothing',L[1]==L[0] and sup[1]==sup[0] and on[1]==on[0] and fx[1]==fx[0],(L,sup,on))
    r.check('Shift + tap links or unlinks all three slots',L[2] in ('true,true,true','false,false,false') and L[2]!=L[1],L)
    r.check('a second Shift + tap flips them back',L[3]!=L[2] and L[3] in ('true,true,true','false,false,false'),L)
CASES['tw_super_tap']=tw_super_tap; CHECKS['tw_super_tap']=chk_super

# ---- replace a focused effect with one with fewer parameters
def tw_fx_fewer():
    b=T(); b.st('load_source',deck='A',target='mandala'); b.st('fx_clear',deck='A'); b.st('fx_filter',deck='A',slot=0,target='gradient_map'); b.st('set_page',target='ab'); b.t+=1.2; b.wake()
    b.stap(5,.8); b.state('f1'); b.stap(6,.8); b.state('f2'); b.shot('page2')
    b.st('fx_filter',deck='A',slot=0,target='bloom'); b.t+=1.2; b.state('r'); b.shot('replaced'); return b
def chk_fewer(r):
    K={l:[(round(x['v'],2),x['lit']) if x else None for x in r.knobs(l)[4:8]] for l in ('f1','f2','r')}
    for l,k in K.items(): print('  ',l,k)
    fx=r.f('r','A','fx'); print('   fx',fx)
    lit=lambda l:[bool(x and x[1]) for x in K[l]]
    r.check('focused Gradient map shows its first page (knobs 2-4 lit)',all(lit('f1')[1:]),K['f1'])
    r.check('Shift + tap goes to its second page (fewer knobs lit)',lit('f2')[1:]!=lit('f1')[1:],K['f2'])
    # Bloom focused from the start (tw_fx_bloom) lights knobs 1-3: its Metaknob on 1, its two other parameters on 2-3.
    r.check('after replacing it with Bloom the row is Bloom\'s first page (as when focused fresh)',fx and fx.startswith('[Bloom') and lit('r')==[True,True,True,False],(fx,K['r']))
def tw_fx_bloom():
    b=T(); b.st('load_source',deck='A',target='mandala'); b.st('fx_clear',deck='A'); b.st('fx_filter',deck='A',slot=0,target='bloom'); b.st('set_page',target='ab'); b.t+=1.2; b.wake()
    b.stap(5,.8); b.state('f'); return b
def chk_bloom(r): print('   bloom focused from the start',[(round(x['v'],2),x['lit']) if x else None for x in r.knobs('f')[4:8]])
CASES['tw_fx_bloom']=tw_fx_bloom; CHECKS['tw_fx_bloom']=chk_bloom
CASES['tw_fx_fewer']=tw_fx_fewer; CHECKS['tw_fx_fewer']=chk_fewer

# ---- session restore across a restart
def sess_1():
    b=B(); b.st('load_source',deck='A',target='voronoi_cells'); b.st('load_source',deck='B',target='kifs')
    b.st('fx_chain',deck='B',target='library/fx_chains/crt.lsdfxchain'); b.t+=2; b.state('a'); return b
def chk_s1(r):
    r.check('the exit writes last_session.json',r.exists('last_session.json'))
    s=open(f'{r.lib}/last_session.json').read() if r.exists('last_session.json') else ''
    r.check('it names the loaded sources',('voronoi' in s.lower()) and ('kifs' in s.lower()),len(s))
CASES['sess_1']=sess_1; CHECKS['sess_1']=chk_s1; ENVS['sess_1']={'LSD_TOUR_PERSIST':'1'}
def sess_2():
    b=B(); b.t+=2; b.state('a'); return b
def chk_s2(r):
    s=(r.f('a','A','src'),r.f('a','B','src'),r.f('a','B_chain','name')); print('   restored',s)
    r.check('restart restores Deck A, Deck B and B\'s chain',s[0] and 'Voronoi' in s[0] and s[1] and 'KIFS' in s[1].upper() and s[2]=='crt',s)
CASES['sess_2']=sess_2; CHECKS['sess_2']=chk_s2; ENVS['sess_2']={'LSD_TOUR_PERSIST':'1','LSD_TOUR_STARTUP':'PREVIOUS_SESSION'}; KEEP_LIB.add('sess_2')

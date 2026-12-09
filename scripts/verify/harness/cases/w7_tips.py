"""Wave 7 (2026-12-09): tooltip sweep. In each main view (keys from the wave-1 1920x1080 dark run), hover every labelled
widget once (the first view it appears in) and log the tooltip shown (LSD_TOUR_TIPS). Writes results/tooltips_<case>.tsv
(key, tooltip or empty). Checks: buttons and knobs on the list below have a tooltip (checklist §16b/§16c tooltip items);
the full table is for reading the wording."""
import os,re
from dsl import B
H=os.path.dirname(os.path.abspath(__file__)); W=os.path.realpath(H+'/../../../../tests/web/.cache/harness/w')
LONG_P='library/presets/superformula-ambient.lsd'
SKIP=re.compile(r'^(m:|s:|browser_row_|cv_.*_(lfo|seq|midi|audio)$|perf_\w+_r\d_c\d$|b:\d|deck_fader|crossfader)')
SETUP={
 'perf_ab':[('set_page','ab')],'perf_mixer_rand':[('randomization',1),('set_page','mixer')],'perf_bgpv':[('set_page','bgpv')],
 'pair_MASTER':[('focus_pair','MASTER')],'pair_A':[('focus_pair','A')],
 'edit_deckA':[('open_params','deckA')],'edit_deckA_fx':[('open_params','deckA_fx')],'edit_master':[('open_params','master')],
 'lib_Sources':[('library_mode','FULL'),('click','b:Sources')],'lib_FX':[('library_mode','FULL'),('click','b:FX')],
 'lib_Transitions':[('library_mode','FULL'),('click','b:Transitions')],'lib_Queues':[('library_mode','FULL'),('click','b:Queues')],
 'lib_Macros':[('library_mode','FULL'),('click','b:Macros')],
}
for c in ('GENERAL','SHADER_LOCATIONS','VIDEO_DISPLAY','AUDIO_ENGINE','TEMPO_SYNC','MIDI_CONTROLLER','OSC_CONTROLLER','SHORTCUTS'): SETUP['prefs_'+c]=[('preferences',c)]
MUST=re.compile(r'(System Volume|BPM|Audio Response|Input Trim|Rate Limit|Length|Phase|Step Hold|Offset|Go Live|LIVE|Export|Record|Sources|Transitions|Queues|Macros)',re.I)
CASES={}; CHECKS={}; ENVS={}; ORDER=list(SETUP)
def keys_of(v):
    f=f'{W}/out/keys_c_v_1920_dark_{v}.txt'
    return [k for k in open(f).read().split('\n') if k and not SKIP.match(k)] if os.path.exists(f) else []
SEEN=set(); PLAN={}
for v in ORDER:
    ks=[k for k in keys_of(v) if k not in SEEN]; SEEN.update(ks); PLAN[v]=ks
def mk(v):
    def build():
        b=B(); b.tips=True; b.st('randomization',value=1)
        for d in ('A','B','BG','PV'): b.st('load_preset',deck=d,target=LONG_P)
        b.t+=1.2
        for a,t in SETUP[v]:
            if a=='click': b.click(t)
            elif a=='randomization': b.st(a,value=t)
            else: b.st(a,target=t)
            b.t+=.7
        for k in PLAN[v]: b.st('mark',target=k); b.go(k); b.t+=1.1
        b.st('mark',target='__end'); b.t+=.3; return b
    def chk(r):
        log=os.path.join(os.path.dirname(r.lib),'..','out',f'c_{r.n}.log'); cur=None; T={}
        for l in open(log,errors='replace'):
            if l.startswith('TOUR_MARK '): cur=l.split(' ',1)[1].strip(); T.setdefault(cur,[])
            elif 'TOUR_TIP ' in l and cur: t=l.split('TOUR_TIP ',1)[1].strip(); (t in T[cur]) or T[cur].append(t)
        T.pop('__end',None)
        res=os.path.join(os.path.dirname(r.lib),'..','..','results'); os.makedirs(res,exist_ok=True)
        with open(f'{res}/tooltips_{r.n}.tsv','w') as f:
            for k in PLAN[v]: f.write(k+'\t'+' || '.join(T.get(k,[]))+'\n')
        unmarked=[k for k in PLAN[v] if k not in T]
        missing=[k for k in PLAN[v] if k in T and not T[k] and MUST.search(k) and (k.startswith(('b:','btn','btnid')) or 'slider' in k)]
        r.extra=dict(hovered=len(T),with_tip=sum(1 for x in T.values() if x),missing_must=missing)
        r.check('every planned widget was hovered',not unmarked,unmarked[:8])
        r.check('the listed controls show a tooltip',not missing,missing[:12])
    n='tips_'+v; CASES[n]=build; CHECKS[n]=chk; ENVS[n]=dict(LSD_TOUR_W='1920',LSD_TOUR_H='1080')
for v in ORDER:
    if PLAN[v]: mk(v)

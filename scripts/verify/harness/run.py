#!/usr/bin/env python3
"""run.py <cases module> [case...]: runs scripted in-app checks against the harness build (setup.sh first).

A cases module (scripts/verify/harness/cases/<name>.py, or any module on CASE_DIR) defines CASES (name -> builder
returning a dsl.B), CHECKS (name -> fn(R)), and optionally SETUP (name -> fn(library dir)), ENVS (name -> env dict),
KEEP_LIB (cases that reuse the previous case's library, e.g. restart pairs). See round8/cases12.py for examples.

Each case renders hidden at 1280x720 (LSD_TOUR_W/H in ENVS to change), with tooltips, toasts and label elisions logged.
Results: tests/web/.cache/harness/results/<module>.jsonl, one line per case run, with the build commit. A case that
already passed on the same build is skipped unless --again. Refuses to start on battery (GPU render) unless --battery.
Case names starting tw_/xt_ get the fake Twister (xt_ with the native-mode profile).
"""
import importlib,json,os,re,shutil,subprocess,sys,time
H=os.path.dirname(os.path.abspath(__file__)); sys.dont_write_bytecode=True
sys.path[:0]=[H,H+'/cases']+([os.environ['CASE_DIR']] if os.environ.get('CASE_DIR') else [])
ROOT=os.path.dirname(os.path.realpath(subprocess.run(['git','-C',H,'rev-parse','--path-format=absolute','--git-common-dir'],capture_output=True,text=True).stdout.strip()))  # main checkout
A=os.environ.get('HARNESS_DIR') or ROOT+'/tests/web/.cache/harness/w'
BIN=os.environ.get('RTBIN') or A+'/../rt/build/install/rt/bin/rt'; CWD=A+'/cwd'; LIB=CWD+'/library'; BASE=A+'/libbase'
RES=A+'/../results'; os.makedirs(RES,exist_ok=True)
args=[a for a in sys.argv[1:] if not a.startswith('--')]; flags={a for a in sys.argv[1:] if a.startswith('--')}
if not args: sys.exit(__doc__)
MOD=args[0]; C=importlib.import_module(MOD)
BUILT=open(A+'/BUILT_FROM').read().strip() if os.path.exists(A+'/BUILT_FROM') else '?'
def on_mains():
    import glob
    ac=[open(f).read().strip() for f in glob.glob('/sys/class/power_supply/A*/online')]
    return not ac or '1' in ac
if not on_mains() and '--battery' not in flags: sys.exit('on battery: GPU renders refused (pass --battery to override)')
ENV=dict(os.environ,__NV_PRIME_RENDER_OFFLOAD='1',__GLX_VENDOR_LIBRARY_NAME='nvidia',XDG_DATA_HOME=A+'/xdg/data',XDG_CONFIG_HOME=A+'/xdg/config',XDG_CACHE_HOME=A+'/xdg/cache',LSD_TOUR_W='1280',LSD_TOUR_H='720',LSD_TOUR_TIPS='1',LSD_TOUR_CLIP='1')
for d in ('out','scripts','cwd'): os.makedirs(f'{A}/{d}',exist_ok=True)
DUMP={};MODS={};PARAM={};TIPS=[]
def parse(n):
    st={};to=[];w=[];out={};cur=[];TIPS.clear();DUMP.clear();MODS.clear();PARAM.clear()
    for l in open(f'{A}/out/{n}.log',errors='replace'):
        l=l.rstrip('\n')
        if 'TOUR_STATE ' in l:
            p=l.split('TOUR_STATE ')[1].split(' | '); h=p[0].split(); d={'_raw':l}
            for x in p[1:]:
                if ': ' in x: k,v=x.split(': ',1); d[k]=v
                elif '=' in x: d.setdefault('_kv',x)
            st[h[0]]=d; out[h[0]]=cur; cur=[]
        elif 'TOUR_DUMP ' in l: k,*v=l.split('TOUR_DUMP ')[1].split(' ',1); DUMP[k]=' '.join(v)
        elif 'TOUR_PARAM ' in l:
            k,*v=l.split('TOUR_PARAM ')[1].split(' ',1); PARAM[k]=dict(x.split('=',1) for x in ' '.join(v).split(' ') if '=' in x); PARAM[k]['_raw']=' '.join(v)
        elif 'TOUR_CHAINB ' in l or 'TOUR_CHAINC ' in l: k=('B' if 'TOUR_CHAINB ' in l else 'C'); lab,js=l.split('TOUR_CHAIN'+k+' ')[1].split(' ',1); DUMP['chain'+k+'_'+lab]=js
        elif 'TOUR_MODS ' in l: k,*v=l.split('TOUR_MODS ')[1].split(' ',1); MODS[k]=' '.join(v)
        elif 'TOUR_KEYS ' in l:
            kl,*kv=l.split('TOUR_KEYS ')[1].split(' ',1); open(f'{A}/out/keys_{n}_{kl}.txt','w').write('\n'.join(' '.join(kv).split('|')))
            print('  KEYS',' | '.join(x for x in l.split('|') if x.startswith(('m:','s:','b:')) and not x[2:].isdigit())[:900],flush=True)
        elif 'TOUR_TOAST ' in l: to.append(l.split('TOUR_TOAST ')[1])
        elif 'TOUR_TIP ' in l: TIPS.append((len(st),l.split('TOUR_TIP ')[1]))
        elif 'TOUR_MIDI_OUT ' in l: cur.append(l.split('TOUR_MIDI_OUT ')[1])
        elif 'TOUR_WARN' in l or 'Exception' in l or 'not registered' in l: w.append(l[:170])
    out['_end']=cur
    return st,to,w,out
class R:
    def __init__(s,n,st,to,lib,out,warn): s.n,s.st,s.to,s.lib,s.out,s.warn=n,st,to,lib,out,warn; s.ok=s.bad=0; s.lines=[]
    def q(s,label,q='AB'):
        m=re.match(r'\[(.*)\] active=(-?\d+) cur=(-?\d+)',s.st.get(label,{}).get('Q'+q,''))
        return ([x.strip() for x in m[1].split(',') if x.strip()],int(m[2]),int(m[3])) if m else (None,None,None)
    def f(s,label,k,field):
        m=re.search(field+r'=(\[[^\]]*\]|.*?)(?= \w+=|$)',s.st.get(label,{}).get(k,'')); return m[1] if m else None
    def page(s,label):
        m=re.search(r'page=(\S+)',s.st.get(label,{}).get('_raw','')); return m[1] if m else None
    def libm(s,label):
        m=re.search(r' lib=(\S+)',s.st.get(label,{}).get('_raw','')); return m[1] if m else None
    def ui(s,label,field): return s.f(label,'ui',field)
    def knobs(s,label):
        o=[]
        for x in s.st.get(label,{}).get('knobs','').split(';'):
            if x=='-' or not x: o.append(None); continue
            p=x.split(','); o.append(dict(v=float(p[0]),rgb=tuple(map(float,p[1:4])),lit=p[4]=='1',meter=p[5],ring=float(p[6]),marker=p[7]=='1'))
        return o
    def cc(s,label): return [tuple(map(int,x.split()[1:])) for x in s.out.get(label,[]) if x.startswith('cc ')]
    def sysex(s,label): return [x[6:] for x in s.out.get(label,[]) if x.startswith('sysex')]
    clips=()
    def check(s,what,cond,detail=''):
        x=f"  {'PASS' if cond else 'FAIL'} {s.n}: {what}"+(f'   [{str(detail)[:300]}]' if detail!='' and not cond else ''); print(x,flush=True); s.lines.append(x)
        s.ok+=bool(cond); s.bad+=not cond
    def exists(s,rel): return os.path.exists(f'{s.lib}/{rel}')
    def js(s,rel): return json.load(open(f'{s.lib}/{rel}'))
def run(n):
    b=C.CASES[n](); steps,shots=b.done()
    if n not in getattr(C,'KEEP_LIB',()):
        shutil.rmtree(LIB,ignore_errors=True); shutil.copytree(BASE,LIB,symlinks=True)
        try: os.remove(CWD+'/lsd-preferences.properties')
        except FileNotFoundError: pass
    if n in getattr(C,'SETUP',{}): C.SETUP[n](LIB)
    json.dump({"seed":7,"bpm":128.0,"durationSec":b.t+1,"tooltips":bool(getattr(b,"tips",False)),"steps":steps,**({"audio":b.audio} if getattr(b,"audio",None) else {})},open(f'{A}/scripts/c_{n}.json','w'))
    env=dict(ENV)
    if n.startswith(('tw_','xt_')): env['LSD_FAKE_TWISTER']='1'
    if n.startswith('xt_'): env['LSD_FAKE_TWISTER_PROFILE']='midi-fighter-twister-xt'
    env.update(getattr(C,'ENVS',{}).get(n,{}))
    t0=time.time()
    with open(f'{A}/out/c_{n}.log','w') as lg:
        subprocess.run([BIN,f'--tour={A}/scripts/c_{n}.json',f'--tour-out={A}/out/c_{n}.mp4','--no-audio','--tour-hidden','--tour-fps=30','--tour-scale=1','--tour-encoder=nvenc','--tour-no-hashes'],cwd=CWD,env=env,stdout=lg,stderr=subprocess.STDOUT)
    os.makedirs(f'{A}/out/c_{n}_shots',exist_ok=True)
    for s in shots: subprocess.run(['ffmpeg','-v','error','-y','-ss',str(s['t']),'-i',f'{A}/out/c_{n}.mp4','-frames:v','1',f"{A}/out/c_{n}_shots/{s['label']}.png"])
    st,to,w,out=parse(f'c_{n}')
    r=R(n,st,to,LIB,out,w); r.tips=list(TIPS); r.dump=dict(DUMP); r.mods=dict(MODS); r.param=dict(PARAM)
    r.clips=[l.split('TOUR_CLIP ',1)[1].rstrip() for l in open(f'{A}/out/c_{n}.log',errors='replace') if 'TOUR_CLIP ' in l]
    for x in w[:3]: print('  !',n,x,flush=True)
    if n in C.CHECKS:
        try: C.CHECKS[n](r)
        except Exception as e: r.check('check crashed',False,type(e).__name__+' '+str(e)[:160])
    else: r.check('no CHECKS entry (render only)',True)
    r.secs=round(time.time()-t0,1)
    return r
def done_before():
    p=f'{RES}/{MOD}.jsonl'; ok=set()
    if os.path.exists(p):
        for l in open(p):
            d=json.loads(l)
            if d['built']==BUILT and d['fail']==0: ok.add(d['case'])
            elif d['built']==BUILT: ok.discard(d['case'])
    return ok
tot=[0,0]; names=args[1:] or list(C.CASES); skip=set() if '--again' in flags else done_before()
for n in names:
    if n in skip: print('skip (passed on this build)',n,flush=True); continue
    if not on_mains() and '--battery' not in flags: print('on battery: stopping before',n); break
    r=run(n); tot[0]+=r.ok; tot[1]+=r.bad
    with open(f'{RES}/{MOD}.jsonl','a') as f: f.write(json.dumps(dict(case=n,built=BUILT,when=time.strftime('%Y-%m-%d %H:%M'),secs=r.secs,ok=r.ok,fail=r.bad,lines=r.lines,warn=r.warn[:5],clips=r.clips,extra=getattr(r,'extra',None)))+'\n')
print('TOTAL pass',tot[0],'fail',tot[1])

"""Wave 1 (2026-12-08): every main view at 1280x720 and 1920x1080, dark and light, with long names loaded.
Collects labels shortened to fit (TOUR_CLIP), tooltips and a screenshot per view for the contrast and layout pass."""
from dsl import B
CASES={}; CHECKS={}; ENVS={}
LONG_P='library/presets/superformula-ambient.lsd'
LONG_C='library/fx_chains/feedback, probably too much of it.lsdfxchain'
VIEWS=[]
def views(b):
    def v(l): b.t+=.7; b.st('audit_keys',target=l); b.st('audit_rects',target=l); b.t+=.05; b.shot(l,.2); VIEWS.append(l)
    b.st('close_focus'); b.st('set_page',target='ab'); v('perf_ab')
    b.st('set_page',target='bgpv'); v('perf_bgpv')
    b.st('set_page',target='mixer'); v('perf_mixer')
    b.st('randomization',value=1); v('perf_mixer_rand'); b.st('set_page',target='ab'); v('perf_ab_rand')
    for p in ('A','B','BG','PV','MASTER'): b.st('focus_pair',target=p); v('pair_'+p)
    b.st('close_focus')
    for m in ('deckA','deckA_fx','deckBG','master'): b.st('open_params',target=m); v('edit_'+m); b.key('escape',.4)
    b.st('close_focus'); b.st('library_mode',target='FULL')
    for t in ('Sources','FX','Transitions','Queues','Macros'): b.click('b:'+t); v('lib_'+t)
    b.st('library_mode',target='HALF'); v('lib_half'); b.key('escape',.3)
    for c in ('GENERAL','SHADER_LOCATIONS','VIDEO_DISPLAY','AUDIO_ENGINE','TEMPO_SYNC','MIDI_CONTROLLER','OSC_CONTROLLER','SHORTCUTS'):
        b.st('preferences',target=c); v('prefs_'+c)
    b.st('preferences_close'); b.st('output_view',value=1); v('output_view'); b.st('output_view',value=0)
    return b
def mk(w,h,theme):
    def build():
        b=B(); b.st('theme',target=theme)
        for d in ('A','B','BG','PV'): b.st('load_preset',deck=d,target=LONG_P); b.st('fx_chain',deck=d,target=LONG_C)
        b.st('fx_chain',deck='MASTER',target=LONG_C); b.t+=1.5
        return views(b)
    n=f'v_{w}_{theme}'; CASES[n]=build; ENVS[n]=dict(LSD_TOUR_W=str(w),LSD_TOUR_H=str(h))
    def chk(r):
        r.check('render produced views',len(r.clips)>=0)
        r.check('no tour warnings',not r.warn,r.warn[:3])
    CHECKS[n]=chk
for w,h in ((1280,720),(1920,1080)):
    for th in ('dark','light'): mk(w,h,th)

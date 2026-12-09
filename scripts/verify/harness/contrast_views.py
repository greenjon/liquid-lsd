#!/usr/bin/env python3
"""contrast_views.py: text/icon contrast per labelled widget in every wave-1 view (w1_views: 1280x720 and 1920x1080, dark
and light). Background = median luminance of the widget rectangle, foreground = its 1% of pixels furthest from that;
WCAG-style ratio. An estimate: a bevel or a neighbour inside the rectangle can raise a ratio, and text with no widget key
is not seen. Writes results/contrast_views.txt (every widget under 3:1, worst first) and results/contrast_views.json
(boxes per view, for the review pack). Port of round5/contrast.py onto the harness's own renders."""
import json,os,re
import numpy as np
from PIL import Image
H=os.path.dirname(os.path.abspath(__file__)); W=os.path.realpath(H+'/../../../tests/web/.cache/harness/w'); RES=W+'/../results'
SKIP=re.compile(r'(b:\d*$|btn_\W*\d*$|deck_fader|crossfader|seq_bars|slider_|wave_|fxpill|btnid_lobe|cv_.*_(lfo|seq|midi|audio)$|browser_row_|s:)')  # empty modulator cells are faint on purpose; list rows scrolled under the queues still register
def lum(a):
    c=a/255.; l=np.where(c<=.03928,c/12.92,((c+.055)/1.055)**2.4); return .2126*l[...,0]+.7152*l[...,1]+.0722*l[...,2]
def rects(log):
    R={}
    for line in open(log,errors='replace'):
        m=re.match(r'TOUR_RECTS (\S+) t=\S+ (.*)',line)
        if m: R[m[1]]=m[2].rstrip('\n')
    return R
out={}; txt=[]
for size in ('1280','1920'):
    for theme in ('dark','light'):
        n=f'v_{size}_{theme}'; log=f'{W}/out/c_{n}.log'
        if not os.path.exists(log): continue
        bad={}
        for view,rs in rects(log).items():
            png=f'{W}/out/c_{n}_shots/{view}.png'
            if not os.path.exists(png): continue
            im=np.asarray(Image.open(png).convert('RGB'),dtype=float); L=lum(im); h,w=L.shape; boxes=[]
            for it in rs.split('\t'):
                k,_,r=it.rpartition('=')
                if not k or k.startswith('b:') or SKIP.match(k): continue
                try: x0,y0,x1,y1=map(int,r.split(','))
                except ValueError: continue
                if x1-x0<6 or y1-y0<6 or x0<0 or y0<0 or x1>w or y1>h: continue
                reg=L[y0+1:y1-1,x0+1:x1-1].ravel()
                if reg.size<9: continue
                bg=np.median(reg); d=np.abs(reg-bg); fg=reg[np.argsort(d)[-max(3,reg.size//100):]].mean()
                ratio=(max(fg,bg)+.05)/(min(fg,bg)+.05)
                if ratio<3 and d.max()>.002:
                    boxes.append([x0,y0,x1,y1,round(float(ratio),2),k])
                    if k not in bad or ratio<bad[k][0]: bad[k]=(round(float(ratio),2),view)
            out[f'{n}/{view}']=boxes
        txt.append(f'== {size} {theme}: {len(bad)} widgets under 3:1')
        txt+= [f'{r:5} {v:22} {k}' for k,(r,v) in sorted(bad.items(),key=lambda x:x[1][0])]
open(f'{RES}/contrast_views.txt','w').write('\n'.join(txt)+'\n'); json.dump(out,open(f'{RES}/contrast_views.json','w'))
print('\n'.join(l for l in txt if l.startswith('==')))

#!/usr/bin/env python3
"""make_pack.py <pack>: builds a review pack in tests/web/.cache/harness/review/<pack>/ (manifest.json + media + review.html).
Packs: rolls (one contact sheet per source from wave 2), music (frame strip + a clip with sound around each drop, wave 3).
Serve with: cd tests/web/.cache/harness/review/<pack> && python3 -m http.server 8765, then open http://localhost:8765/review.html"""
import json,os,shutil,subprocess,sys
from PIL import Image, ImageDraw
H=os.path.dirname(os.path.abspath(__file__)); W=os.path.realpath(H+'/../../../tests/web/.cache/harness/w'); RES=W+'/../results'
pack=sys.argv[1]; D=os.path.realpath(f'{W}/../review/{pack}'); os.makedirs(D,exist_ok=True); shutil.copy(H+'/review.html',D)
def last(mod):
    L={}
    if os.path.exists(f'{RES}/{mod}.jsonl'):
        for l in open(f'{RES}/{mod}.jsonl'): d=json.loads(l); L[d['case']]=d
    return L
built=open(W+'/BUILT_FROM').read().strip()[:9]; items=[]
if pack=='rolls':
    for n,d in sorted(last('w2_rolls').items()):
        src=n[5:]; sd=f'{W}/out/c_{n}_shots'
        ims=[Image.open(f'{sd}/r{i}.png').convert('RGB').resize((426,240)) for i in range(9) if os.path.exists(f'{sd}/r{i}.png')]
        if not ims: continue
        s=Image.new('RGB',(426*3+8,240*3+8),(40,40,40))
        for i,im in enumerate(ims):
            x,y=(i%3)*428,(i//3)*248; s.paste(im,(x,y)); ImageDraw.Draw(s).text((x+6,y+4),'fresh' if i==0 else f'roll {i}',fill=(255,255,0))
        s.save(f'{D}/{src}.jpg',quality=85)
        fails=[l.split(':',1)[1].strip() for l in d['lines'] if 'FAIL' in l]; notes=[l.split(':',1)[1].strip() for l in d['lines'] if 'NOTE' in l]
        items.append(dict(id=src,checklist='§ Randomization ranges (sources)',section='Die rolls',title=src.replace('_',' '),
            ask='Top-left: picked fresh. Then 8 die rolls with music. Every roll pretty? Duds (blank, mush, too dark, broken)? Variety too timid or too wild? Note what to widen, narrow or drop.'+(' Automatic flags: '+'; '.join(fails+notes) if fails or notes else ''),
            media=[dict(src=f'{src}.jpg',caption=f'{src}: fresh + 8 rolls')]))
elif pack=='music':
    cuts={c['id']:c for c in json.load(open(W+'/music/cuts.json'))}
    for n,d in sorted(last('w3_music').items()):
        cid=n[6:]; c=cuts[cid]; ex=d.get('extra') or {}
        mp4=f'{W}/out/c_{n}.mp4'
        if not os.path.exists(mp4): continue
        a=max(0,c['bd_end']-12); subprocess.run(['ffmpeg','-v','error','-y','-ss',str(a),'-t','24','-i',mp4,'-vf','scale=960:-2','-c:v','libx264','-crf','26','-c:a','aac','-b:a','128k',f'{D}/{cid}.mp4'])
        items.append(dict(id=cid,checklist='Section modulators / Stock section responses / Downbeat',section='Real music',title=cid.replace('_',' '),
            ask=f"Mandala with its stock responses on a real track. The clip runs from 12 s before the bass returns to 12 s after. Does the drop hit land on the beat the bass comes back on (late? early?), is the breakdown look (receding) right, and is the hit big enough but not ugly? Numbers: {json.dumps(ex)}",
            media=[dict(src=f'{cid}.mp4',caption='12 s of breakdown, then the drop, with sound')]))
json.dump(dict(pack=pack,built=built,items=items),open(f'{D}/manifest.json','w'),indent=1)
print(D,len(items),'items')

#!/usr/bin/env python3
"""make_pack.py <pack>: builds a review pack in tests/web/.cache/harness/review/<pack>/ (manifest.json + media + review.html).
Packs: rolls (one contact sheet per source from wave 2), music (frame strip + a clip with sound around each drop, wave 3),
fxrolls (per effect and per transition, wave 4), views (every view dark | light per size, low-contrast widgets ringed; run contrast_views.py first), reels (one 40 s clip
with sound per source, wave 5), fxsheets (Wallpaper/Gasket, wave 6), responses (effect/transition clips + Metaknob sheet, wave 8), all (every pack above in one page, items prefixed by pack).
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
elif pack=='fxrolls':
    for n,d in sorted(last('w4_fxrolls').items()):
        kind,name=n.split('_',1); sd=f'{W}/out/c_{n}_shots'
        tiles=(['off'] if kind=='fx' else [])+[f'r{i}' for i in range(9)]
        tiles=[t for t in tiles if os.path.exists(f'{sd}/{t}.png')]
        if not tiles: continue
        cols=5 if kind=='fx' else 3; rows=(len(tiles)+cols-1)//cols
        s=Image.new('RGB',(428*cols,248*rows),(40,40,40))
        for i,t in enumerate(tiles):
            x,y=(i%cols)*428,(i//cols)*248; s.paste(Image.open(f'{sd}/{t}.png').convert('RGB').resize((426,240)),(x,y))
            lab={'off':'effect off','r0':'effect, defaults' if kind=='fx' else 'mid-fade, defaults'}.get(t,f'roll {t[1:]}')
            ImageDraw.Draw(s).text((x+6,y+4),lab,fill=(255,255,0))
        s.save(f'{D}/{n}.jpg',quality=85)
        fails=[l.split(':',1)[1].strip() for l in d['lines'] if 'FAIL' in l]; notes=[l.split(':',1)[1].strip() for l in d['lines'] if 'NOTE' in l and 'differs by' not in l and 'no very dim' not in l]
        if kind=='fx':
            ask=('Mandala on Deck A with only this effect in slot 1. First tile: effect off; second: effect at its defaults; then 8 deck-die rolls '
                 '(the die rolls the source and the effect together). Is the effect visible and pretty at its defaults? Do the rolls stay in a good range '
                 '(no mush, no blackout, not too timid)?')
        else:
            ask=('Mandala (A) into Voronoi Cells (B), crossfader parked mid-fade. First tile: the transition at its defaults; then 8 transition-die rolls. '
                 'Does each roll look like a good mid-fade (not a blackout or a hard cut, not just a plain crossfade)?')
        items.append(dict(id=n,checklist='§9c Random by default (effects / transitions)',section='Effect rolls' if kind=='fx' else 'Transition rolls',
            title=name.replace('_',' '),ask=ask+(' Automatic flags: '+'; '.join(fails+notes) if fails or notes else ''),media=[dict(src=f'{n}.jpg',caption=f'{name}: rolls')]))
elif pack=='views':
    boxes=json.load(open(f'{RES}/contrast_views.json')) if os.path.exists(f'{RES}/contrast_views.json') else {}
    for size in ('1920','1280'):
        dd=f'{W}/out/c_v_{size}_dark_shots'
        if not os.path.isdir(dd): continue
        for f in sorted(os.listdir(dd)):
            view=f[:-4]; pair=[]
            for theme in ('dark','light'):
                pth=f'{W}/out/c_v_{size}_{theme}_shots/{f}'
                if not os.path.exists(pth): continue
                im=Image.open(pth).convert('RGB'); dr=ImageDraw.Draw(im)
                for x0,y0,x1,y1,r,k in boxes.get(f'v_{size}_{theme}/{view}',[]): dr.ellipse((x0-6,y0-6,x1+6,y1+6),outline=(255,0,255),width=3)
                pair.append(im)
            if len(pair)<2: continue
            w,h=pair[0].size; s=Image.new('RGB',(w*2+8,h),(40,40,40)); s.paste(pair[0],(0,0)); s.paste(pair[1],(w+8,0))
            s.resize(((w*2+8)*2//3,h*2//3)).save(f'{D}/{size}_{view}.jpg',quality=85)
            nb=[len(boxes.get(f'v_{size}_{t}/{view}',[])) for t in ('dark','light')]
            items.append(dict(id=f'{size}_{view}',checklist='§15 Light theme / layout at each size',section=f'Views {size}',title=view.replace('_',' '),
                ask=f'Left dark, right light, at {size}. Magenta rings: widgets whose text/icon contrast estimate is under 3:1 ({nb[0]} dark, {nb[1]} light). Light theme readable? Anything clipped, overlapping or ugly? Note which rings matter.',
                media=[dict(src=f'{size}_{view}.jpg',caption=f'{view} at {size}: dark | light')]))
elif pack=='reels':
    sys.path.insert(0,H+'/cases'); import w5_reels as R5
    for n,d in sorted(last('w5_reels').items()):
        mp4=f'{W}/out/c_{n}.mp4'
        if not os.path.exists(mp4): continue
        subprocess.run(['ffmpeg','-v','error','-y','-i',mp4,'-vf','scale=960:-2','-c:v','libx264','-crf','26','-c:a','aac','-b:a','128k',f'{D}/{n}.mp4'])
        ex=d.get('extra') or {}; fails=[l.split(':',1)[1].strip() for l in d['lines'] if 'FAIL' in l]
        flick=ex.get('flicker_at') or []
        auto=('Automatic flags: '+'; '.join(fails)+'. ' if fails else '')+(f'Sudden jumps at {flick} s (check for flicker). ' if flick else '')
        items.append(dict(id=n,checklist='§13 Generators / §4 Cymatics',section='Source reels',title=n[5:].replace('_',' '),
            ask=f"{R5.ASK.get(n,'')} 40 s with sound: 20 s of breakdown, the drop at 0:20 (track {ex.get('track','?')}). Looks good? Flicker, freezes, too busy or too calm? {auto}",
            media=[dict(src=f'{n}.mp4',caption=f"{n[5:]}: breakdown, then the drop at 0:20")]))
elif pack=='responses':
    for n,d in sorted(last('w8_responses').items()):
        if n=='meta_sheet':
            sys.path.insert(0,H+'/cases'); from w4_fxrolls import FILTERS
            sd=f'{W}/out/c_{n}_shots'; ex=d.get('extra') or {}
            for bi in range(0,len(FILTERS),6):
                fs=FILTERS[bi:bi+6]; s_=Image.new('RGB',(3*428,248*len(fs)),(40,40,40))
                for ri,f in enumerate(fs):
                    for ci,v in enumerate((0,50,100)):
                        pth=f'{sd}/{f}_{v:03d}.png'
                        if os.path.exists(pth): s_.paste(Image.open(pth).convert('RGB').resize((426,240)),(ci*428,ri*248))
                        ImageDraw.Draw(s_).text((ci*428+6,ri*248+4),f'{f}  Metaknob {v}%',fill=(255,255,0))
                s_.save(f'{D}/meta_{bi//6}.jpg',quality=85)
                items.append(dict(id=f'meta_{bi//6}',checklist='§7 ISF auto-bind: Super Knob and Metaknob do something sensible',section='Metaknob sweep',
                    title='Metaknob 0 / 50 / 100 %: '+', '.join(fs),ask='Each row is one effect on Mandala with its Metaknob at 0, 50 and 100 %. Does the knob do something sensible (a clear, useful sweep; nothing at 0 that should be there)?'+
                    (f" Little change 0 to 100 %: {[x for x in ex.get('little_change_0_to_100',[]) if x in fs]}." if any(x in fs for x in ex.get('little_change_0_to_100',[])) else ''),
                    media=[dict(src=f'meta_{bi//6}.jpg',caption='left to right: 0, 50, 100 %')]))
            continue
        mp4=f'{W}/out/c_{n}.mp4'
        if not os.path.exists(mp4): continue
        subprocess.run(['ffmpeg','-v','error','-y','-i',mp4,'-vf','scale=960:-2','-c:v','libx264','-crf','26','-c:a','aac','-b:a','128k',f'{D}/{n}.mp4'])
        ex=d.get('extra') or {}; fx=n.startswith('resp_fx_'); name=n.split('_',2)[2]
        items.append(dict(id=n,checklist='§9b FX responses / effect drop hits' if fx else '§9b Transition responses',section='Effect responses' if fx else 'Transition responses',
            title=name.replace('_',' '),
            ask=('Mandala with only this effect, at its stock audio response. ' if fx else 'Mandala into Voronoi Cells, parked mid-fade, the transition at its stock response. ')+
                f"12 s of breakdown, then the drop at 0:12 (track {ex.get('track','?')}). Calm in the breakdown, a hit on the drop that lands on the beat, not ugly? "
                f"(picture change per second: breakdown {ex.get('change_breakdown')}, after the drop {ex.get('change_after_drop')})",
            media=[dict(src=f'{n}.mp4',caption='breakdown, drop at 0:12')]))
elif pack=='fxsheets':
    sys.path.insert(0,H+'/cases'); import w6_fxsheets as F6
    for n,d in sorted(last('w6_fxsheets').items()):
        sd=f'{W}/out/c_{n}_shots'
        if n=='fxs_wallpaper': labs=[(f'g{i:02d}',F6.GROUPS[i]) for i in range(17)]; cols=6
        else: labs=[(f'p{p}q{q}',f'Sides {p}, Per Vertex {q}') for p,q in F6.GRID]; cols=6
        rows=(len(labs)+cols-1)//cols; s_=Image.new('RGB',(cols*428,rows*248),(40,40,40))
        for i,(l,cap) in enumerate(labs):
            x,y=(i%cols)*428,(i//cols)*248
            if os.path.exists(f'{sd}/{l}.png'): s_.paste(Image.open(f'{sd}/{l}.png').convert('RGB').resize((426,240)),(x,y))
            ImageDraw.Draw(s_).text((x+6,y+4),cap,fill=(255,255,0))
        s_.save(f'{D}/{n}.jpg',quality=85)
        mp4=f'{W}/out/c_{n}.mp4'; media=[dict(src=f'{n}.jpg',caption='every setting')]
        if os.path.exists(mp4):
            dur=float(subprocess.run(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',mp4],capture_output=True,text=True).stdout or 0)
            subprocess.run(['ffmpeg','-v','error','-y','-ss',str(max(0,dur-20)),'-i',mp4,'-c:v','libx264','-crf','24','-c:a','aac',f'{D}/{n}_clip.mp4'])
            media.append(dict(src=f'{n}_clip.mp4',caption='20 s at the defaults with music'+(' (Bend and Twist rise halfway)' if 'gasket' in n else '')))
        fails=[l.split(':',1)[1].strip() for l in d['lines'] if 'FAIL' in l]
        ask=('All 17 wallpaper groups on Mandala. Each reads as its symmetry, no visible seams between tiles, the hex groups tile cleanly? Clip: flicker?' if n=='fxs_wallpaper'
             else 'Gasket over every Tile Sides x Tiles Per Vertex pair'+(' at 1920x1080' if '1080' in n else '')+'. Pleasing tilings, no seams, no broken pairs? Clip: does Bend/Twist look good, and does the rim shimmer?')
        items.append(dict(id=n,checklist='§6 Wallpaper FX' if 'wall' in n else '§6 Gasket FX',section='Effect sheets',title=n[4:].replace('_',' '),
            ask=ask+(' Automatic flags: '+'; '.join(fails) if fails else ''),media=media))
elif pack=='all':
    for sub in ('music','reels','responses','rolls','fxrolls','fxsheets','views'):
        mf=f'{W}/../review/{sub}/manifest.json'
        if not os.path.exists(mf): continue
        os.makedirs(f'{D}/{sub}',exist_ok=True)
        for it in json.load(open(mf))['items']:
            for m in it['media']:
                src=f'{W}/../review/{sub}/{m["src"]}'; dst=f'{D}/{sub}/{m["src"]}'
                if not os.path.exists(dst): os.link(src,dst) if os.stat(src).st_dev==os.stat(D).st_dev else shutil.copy(src,dst)
                m['src']=f'{sub}/{m["src"]}'
            it['id']=f'{sub}/{it["id"]}'; items.append(it)
json.dump(dict(pack=pack,built=built,items=items),open(f'{D}/manifest.json','w'),indent=1)
print(D,len(items),'items')

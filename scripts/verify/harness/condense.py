#!/usr/bin/env python3
"""condense.py [checklist] [out]: the short form of .planning/app-checklist.md, for doing the list.

Each open item becomes one line: its first sentence, then only what is left for you (the last "Left for you: ..." of its
auto notes), or "(no auto notes)" if nothing has been checked by a script. Ticked items and section prose are dropped;
item counts per section are kept. Default out: .planning/app-checklist-short.md. Rerun after each wave.
"""
import re,sys,os
src=sys.argv[1] if len(sys.argv)>1 else '.planning/app-checklist.md'
out=sys.argv[2] if len(sys.argv)>2 else os.path.join(os.path.dirname(src),'app-checklist-short.md')
lines=open(src).read().split('\n')
items=[];sec=None
for l in lines:
    if l.startswith('## '): sec=l[3:].strip(); items.append(('sec',sec,[])); continue
    m=re.match(r'^- \[( |x)\] (.*)',l)
    if m: items.append(('item',m.group(1)=='x',[m.group(2)])); continue
    if items and items[-1][0]=='item' and l.startswith('  ') and l.strip(): items[-1][2].append(l.strip())
def first_sentence(t):
    t=re.sub(r'\s+',' ',t)
    m=re.match(r'(.{20,260}?[.:!?])(\s|$)',t)
    return (m.group(1) if m else t[:260]).rstrip()
def left(parts):
    txt=' '.join(parts); ms=re.findall(r'Left for you:? (.*?)(?=\s+auto\b|\s+!!auto|$)',txt)
    return ms[-1].strip() if ms else None
o=['# In-app checklist, short form','',f'Generated from `{os.path.basename(src)}` by `scripts/verify/harness/condense.py`. Details and history are in the full file.','']
cnt=0;sec_lines=[];secname=None
def flush():
    global sec_lines
    if secname and sec_lines: o.append(f'## {secname} ({len(sec_lines)})'); o.append(''); o.extend(sec_lines); o.append('')
    sec_lines=[]
for kind,a,b in items:
    if kind=='sec': flush(); secname=a; continue
    if a: continue
    head=first_sentence(b[0]); lf=left(b); auto=any('auto' in p for p in b)
    tail=f' **Left for you:** {lf}' if lf else ('' if auto else ' _(no auto notes)_')
    sec_lines.append(f'- [ ] {head}{tail}'); cnt+=1
flush()
o.insert(4,f'{cnt} open items.'); o.insert(5,'')
open(out,'w').write('\n'.join(o)+'\n'); print(out,cnt)

#!/usr/bin/env python3
"""apply_verdicts.py <verdicts.json> [out.md]: turns an exported review (review.html › Export verdicts) into
.planning/review-verdicts-<pack>.md: Not OK items first with the notes, then OK items, then the ones not judged,
grouped by checklist section. Claude reads that file to tick the checklist and plan follow-up fixes."""
import json,sys,os,collections
v=json.load(open(sys.argv[1])); pack=v.get('pack','pack')
out=sys.argv[2] if len(sys.argv)>2 else f'.planning/review-verdicts-{pack}.md'
G=collections.OrderedDict((k,[]) for k in ('bad','ok',''))
for it in v['verdicts']: G[it.get('v','') or ''].append(it)
L=[f"# Review verdicts: {pack} (build {v.get('built','?')}, exported {v.get('exported','?')})",'']
for k,title in (('bad','Not OK'),('ok','OK'),('','Not judged')):
    L.append(f'## {title} ({len(G[k])})'); by=collections.defaultdict(list)
    for it in G[k]: by[it.get('checklist','')].append(it)
    for sec,its in by.items():
        L.append(f'### {sec}')
        for it in its: L.append(f"- {it['id']}" + (f": {it['note']}" if it.get('note') else ''))
    L.append('')
open(out,'w').write('\n'.join(L)); print(out, {k:len(x) for k,x in G.items()})

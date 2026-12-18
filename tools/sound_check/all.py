from check import *
B={d['id']:d for d in json.load(open('before-splits.json'))['duas']}
L=json.load(open(W+'/content/duas.json'))['duas']
c=[];T={};seen={}
for d in L:
    a=d['audio']
    if not a or not a.get('file'): continue
    t=d['arabic'];cut=[0]+d['phrase_breaks']+[len(t)];ph=[t[x:y].strip() for x,y in zip(cut,cut[1:])]
    sg=a['segments'] or [a.get('range') or [0,0]]
    if len(sg)!=len(ph): print('COUNT',d['id'],len(sg),len(ph));continue
    for n,(p,g) in enumerate(zip(ph,sg)):
        if not g: continue
        x,y=g
        if y<=x: y=9999
        k=f"{d['id']}#{n+1}";T[k]=(p,g,B[d['id']]!=d)
        key=(a['file'],x,y)
        if key in seen: T[k]+=(seen[key],);continue
        seen[key]=k;T[k]+=(k,);c.append((k,a['file'],x,y))
print(len(T),'phrases',len(c),'clips',flush=True)
o=hear(c);json.dump([T,o],open('all.json','w'),ensure_ascii=False)
bad=0
for k,(p,g,new,src) in T.items():
    s,cc,w,m,wt,ht=verdict(p,o[src])
    if s!='ok': bad+=1;print(k,'NEW' if new else 'old',f'{cc}/{w} heard {m}',g);print('   W',wt[:300]);print('   H',ht[:300])
print(bad,'flagged')

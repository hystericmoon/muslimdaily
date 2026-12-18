from check import *
import build_content as bc
ids='tasbih_10 istikharah_01 after_salah_07 after_salah_08 morning_16 travel_02 witr_04 witr_05 children_01 children_03 funeral_07 funeral_09 condolence_01 condolence_02'.split()
D={d['id']:d for d in json.load(open(W+'/content/duas.json'))['duas']}
clips=[];T={}
for i in ids:
    d=D[i];a=d['audio'];br=d['phrase_breaks'];t=d['arabic'];r=a['range']
    cut=[0]+br+[len(t)];ph=[t[x:y].strip() for x,y in zip(cut,cut[1:])]
    sg=a['segments'] or [r]
    assert len(ph)==len(sg),(i,len(ph),len(sg))
    for n,(p,s) in enumerate(zip(ph,sg)): k=f'{i}#{n+1}';T[k]=(p,s);clips.append((k,a['file'],*s))
    T[i+'#all']=(t,r);clips.append((i+'#all',a['file'],*r))
    for nm,x,y in(('before',r[0]-3,r[0]),('after',r[1],r[1]+3)):
        if y>0.3: clips.append((i+'#'+nm,a['file'],x,y))
o=hear(clips)
for k,h in o.items():
    if k in T:
        s,c,w,n,wt,ht=verdict(T[k][0],h);print(k,s,f'{c}/{w} heard {n}',T[k][1]);print('   W',wt);print('   H',ht)
    else: print(k,'|',h)

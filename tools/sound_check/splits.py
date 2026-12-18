from check import *
import csv,re
A=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','docs','dua-audit-2026-12')+'/'
rd=lambda f:list(csv.DictReader(open(A+f)))
D={d['id']:d for d in json.load(open(W+'/content/duas.json'))['duas']}
tim={r['id']:r['audio_segments_draft'] for r in rd('timing_draft.csv')}
P={}
done={'istikharah_01','after_salah_07','after_salah_08','tasbih_10','witr_04'}
for r in rd('proposals.csv'):
    if r['arabic_proposed'] and r['id'] not in done: P[r['id']+'/A']=(r['arabic_proposed'],tim.get(r['id'],''))
for r in rd('pauses.csv'):
    if r['strength']=='strong' and r['id'] not in done: P[r['id']+'/B']=(r['arabic_proposed'],r['draft_segments'])
clips=[];T={};
for k,(t,s) in P.items():
    i=k.split('/')[0];d=D[i];ph=[x.strip() for x in t.split('|')]
    norm=lambda x:re.sub(r'[\W_\d]','',x)
    if hn.words(t.replace('|',' '))!=hn.words(d['arabic']): print('TEXT DIFFERS',k)
    sg=[]
    for x in s.split(';'):
        m=re.fullmatch(r'\s*([\d.]+)-([\d.]+)\s*',x); sg.append((float(m[1]),float(m[2])) if m else None)
    if len(sg)!=len(ph) or None in sg: print('NO TIMES',k,len(ph),s, d['audio'],len(d['phrase_breaks'])+1);continue
    for n,(p,g) in enumerate(zip(ph,sg)):
        kk=k.replace('/','~')+f'#{n+1}';T[kk]=(p,g);clips.append((kk,d['audio']['file'],*g))
print(len(P),'splits',len(clips),'clips')
o=hear(clips);json.dump({k:(T[k],v) for k,v in o.items()},open('splits.json','w'),ensure_ascii=False)
n=0
for k,h in o.items():
    s,c,w,m,wt,ht=verdict(T[k][0],h)
    if s!='ok' or c<w-1 or m>w+0: n+=1;print(k,s,f'{c}/{w} heard {m}',T[k][1]);print('   W',wt);print('   H',ht)
print(n,'to look at of',len(o))

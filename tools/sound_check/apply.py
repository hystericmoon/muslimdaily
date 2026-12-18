import io,contextlib,re,csv,sys,unicodedata
sys.path.insert(0,'.')
from check import *
import segment_audio as sa
src=open('splits.py').read().split("print(len(P)")[0]
with contextlib.redirect_stdout(io.StringIO()): exec(src)
del P['quran_25/A']
CUT=float(sys.argv[1])
fields,rows,NL=sa.read_csv(sa.DUAS);R={r['id']:r for r in rows}
isl=lambda c:unicodedata.category(c)=='Lo'
for k,(t,s) in P.items():
    i=k.split('/')[0];r=R[i];cur=re.sub(r'\s*\|\s*',' ',r['arabic']).strip();bare=re.sub(r'\s*\|\s*',' ',t).strip()
    ct=cur.split();cnt=lambda x:sum(map(isl,x))
    marks=[]
    if len(ct)==len(bare.split()):
        n=0
        for p in t.split('|')[:-1]: n+=len(p.split());marks.append(n)
    else: out=None
    out=[p.split() for p in t.split('|')] if not marks else [ct[a:b] for a,b in zip([0]+marks,marks+[len(ct)])]
    assert all(out),k
    new=' | '.join(' '.join(x) for x in out)
    assert hn.words(new.replace('|',' '))==hn.words(r['arabic'].replace('|',' '))
    assert [cnt(' '.join(x)) for x in out]==[cnt(p) for p in t.split('|')],k
    assert re.sub(r'[\s|]','',new)==re.sub(r'[\s|]','',r['arabic'])
    if i in('morning_01','evening_01'):
        assert '; 17.18-' in s; s=s.replace('; 17.18-',f'; {CUT}-')
    if i=='tashahhud_14': s=s.replace('5.22','5.18')
    if s: assert len(s.split(';'))==len(out),k
    r['arabic']=new;r['audio_segments']=s
    if not r['audio_file']: r['audio_segments']=''
    if len(ct)!=len(bare.split()): print(k,new)
sa.write_csv(sa.DUAS,fields,rows,NL);print(len(P),'applied')

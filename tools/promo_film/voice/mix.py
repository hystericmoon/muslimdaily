import sys,json,subprocess,numpy as np,soundfile as sf,librosa
from scipy.signal import butter,sosfilt,sosfiltfilt,fftconvolve
SR=48000;D=99.5;N=int(SR*D);exec(open('script2.py').read())
mode=sys.argv[1];pick=json.load(open('pp/pick.json'))[mode]
v=np.zeros(N);end=0;log=[]
syl=lambda t:sum(c in 'aiueo' for c in t.lower())+1.5*sum(c in '.?' for c in t)+.8*t.count(',')
S=[]
for k,f in enumerate(pick):
    x,_=sf.read(f);h=480;e=np.array([np.sqrt((x[i:i+960]**2).mean()) for i in range(0,len(x)-960,h)]);th=.06*np.percentile(e,95)
    q=[];s=None
    for i,o in enumerate(list(e<th)+[False]):
        if o and s is None:s=i
        if not o and s is not None:
            if i-s>=7:q.append((s*h+480,i*h))
            s=None
    w=[syl(z[2]) for z in P[k]];ex=np.cumsum(w)[:-1]/sum(w)*len(x)/SR;m=len(ex)
    q=[z for z in q if z[0]>.5*SR and z[1]<len(x)-.4*SR];C=np.full((m+1,len(q)+1),1e9);C[0]=0;B={}
    for a in range(1,m+1):
        for b in range(1,len(q)+1):
            c=C[a-1][b-1]+((q[b-1][0]+q[b-1][1])/2/SR-ex[a-1])**2*1.2-2.2*min(.8,(q[b-1][1]-q[b-1][0])/SR)
            C[a][b],B[a,b]=(c,1) if c<C[a][b-1] else (C[a][b-1],0)
    cu=[];a,b=m,len(q)
    while a:
        if B[a,b]:cu.append(q[b-1]);a-=1
        b-=1
    cu=cu[::-1];st=[0]+[c[1]-int(.05*SR) for c in cu];en=[c[0]+int(.09*SR) for c in cu]+[len(x)]
    for i,(z,a0,b0) in enumerate(zip(P[k],st,en)):S.append((k,i,z,x[a0:b0].copy(),(cu[i-1][1]-cu[i-1][0])/SR if i else .45))
import os
if os.path.exists('ln/22-0.wav'):
    y,_=sf.read('ln/22-0.wav');S[-1]=(*S[-1][:3],y.copy(),S[-1][4])  # clearest closing line
allx=np.concatenate([s[3] for s in S])
for j,(k,i,(a,b,t),x,pz) in enumerate(S):
    x=sosfilt(butter(2,75,'high',fs=SR,output='sos'),x);f=int(.02*SR);x[:f]*=np.linspace(0,1,f);x[-f:]*=np.linspace(1,0,f)
    d=len(x)/SR;w=SR//10;e=np.array([(x[q:q+w]**2).mean() for q in range(0,len(x)-w,w)]);lv=np.sqrt(e[e>.05*e.max()].mean());x*=.105/lv
    slack=max(0,b-a-d);s=max(a+min(.45,slack*.22)*(j>0),end+min(pz,.35));q=int(s*SR);x=x[:N-q];v[q:q+len(x)]+=x;end=s+d
    sf.write(f'pp/seg-{mode}-{j:02d}.wav',x,SR);print(f"{j:2d} {s:5.1f}-{end:5.1f} (scene {a}-{b}) {'LATE' if end>b+.4 else ''} {t}")
g=np.random.default_rng(1);n=int(.5*SR);h=g.standard_normal((2,n))*np.exp(-np.arange(n)/SR*13);h/=np.sqrt((h**2).sum(1,keepdims=True))
V=np.stack([v+.055*fftconvolve(v,h[c])[:N] for c in(0,1)])
rt=sosfilt(butter(1,[90,900],'band',fs=SR,output='sos'),g.standard_normal((2,N)),axis=1);V+=rt/rt.std()*.0009
fx=sf.read('../film/s2.wav')[0].T[:,:N];F=np.zeros((2,N));F[:,:fx.shape[1]]=fx
k=np.convolve((np.abs(v[::480])>.004)*1.,np.ones(60),'same')>0;du=1-.5*np.interp(np.arange(N),np.arange(len(k))*480,sosfiltfilt(butter(1,2,fs=100,output='sos'),k*1.)).clip(0,1)
sf.write(f'vo2-{mode}.wav',(V+F*.8*du).T,SR,subtype='FLOAT')
subprocess.run(f"ffmpeg -y -v error -i vo2-{mode}.wav -af loudnorm=I=-16:TP=-1.5:LRA=11,aresample=48000 mix-{mode}.wav",shell=True,check=True)

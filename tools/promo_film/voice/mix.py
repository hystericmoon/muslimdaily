import sys,os,json,subprocess,numpy as np,soundfile as sf,librosa
from scipy.signal import butter,sosfilt,sosfiltfilt,fftconvolve
SR=48000;D=99.5;N=int(SR*D);EN='en' in sys.argv # python3 mix.py en: the English film
P=__import__('script_en' if EN else 'script').P
mode='final-en' if EN else 'final'
v=np.zeros(N);end=0;log=[]
# cuts.json: one recording of the whole script, and where each sentence starts and ends in it (seconds)
c=json.load(open('cuts-en.json' if EN else 'cuts.json'));y=librosa.load(c['file'],sr=SR)[0].astype(float);y=np.pad(y,(0,SR//5));C=c['cuts']
# patch [at, from, to, gain]: say a word again with a clearer take of it from the same recording, over silence
for at,fr,to,gn in c.get('patch',[]):
    w=y[int(fr*SR):int(to*SR)].copy()*gn;f=int(.006*SR);w[:f]*=np.linspace(0,1,f);w[-f:]*=np.linspace(1,0,f);q=int(at*SR);y[q:q+len(w)]=w
L=[(k,i,z) for k,p in enumerate(P) for i,z in enumerate(p)];assert len(C)==len(L)
S=[(*l,y[max(0,int((a-.05)*SR)):int((b+.12)*SR)].copy(),.45) for l,(a,b) in zip(L,C)]
for j,(k,i,(a,b,t),x,pz) in enumerate(S):
    x=sosfilt(butter(2,75,'high',fs=SR,output='sos'),x);f=int(.02*SR);x[:f]*=np.linspace(0,1,f);x[-f:]*=np.linspace(1,0,f)
    d=len(x)/SR;w=SR//10;e=np.array([(x[q:q+w]**2).mean() for q in range(0,len(x)-w,w)]);lv=np.sqrt(e[e>.05*e.max()].mean());x*=.105/lv
    slack=max(0,b-a-d);s=max(a+min(.45,slack*.22)*(j>0),end+min(pz,.35));q=int(s*SR);x=x[:N-q];v[q:q+len(x)]+=x;end=s+d
    os.makedirs('pp',exist_ok=True);sf.write(f'pp/seg-{mode}-{j:02d}.wav',x,SR);print(f"{j:2d} {s:5.1f}-{end:5.1f} (scene {a}-{b}) {'LATE' if end>b+.4 else ''} {t}")
g=np.random.default_rng(1);n=int(.5*SR);h=g.standard_normal((2,n))*np.exp(-np.arange(n)/SR*13);h/=np.sqrt((h**2).sum(1,keepdims=True))
V=np.stack([v+.055*fftconvolve(v,h[c])[:N] for c in(0,1)])
rt=sosfilt(butter(1,[90,900],'band',fs=SR,output='sos'),g.standard_normal((2,N)),axis=1);V+=rt/rt.std()*.0009
fx=sf.read('../s2.wav')[0].T[:,:N];F=np.zeros((2,N));F[:,:fx.shape[1]]=fx
k=np.convolve((np.abs(v[::480])>.004)*1.,np.ones(60),'same')>0;du=1-.5*np.interp(np.arange(N),np.arange(len(k))*480,sosfiltfilt(butter(1,2,fs=100,output='sos'),k*1.)).clip(0,1)
sf.write(f'vo2-{mode}.wav',(V+F*.8*du).T,SR,subtype='FLOAT')
subprocess.run(f"ffmpeg -y -v error -i vo2-{mode}.wav -af loudnorm=I=-16:TP=-1.5:LRA=11,aresample=48000 mix-{mode}.wav",shell=True,check=True)

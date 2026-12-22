import numpy as np,wave
sr=48000;D=99.5;N=int(sr*D);L=np.zeros(N+sr*3);R=np.zeros(N+sr*3);g=np.random.default_rng(7)
def band(x,lo,hi):
    F=np.fft.rfft(x);f=np.fft.rfftfreq(len(x),1/sr);m=1/(1+(lo/np.maximum(f,1))**4)/(1+(f/hi)**4);return np.fft.irfft(F*m,len(x))
def add(x,t,a=1,p=0,p2=None):
    i=int(t*sr);n=len(x);q=np.linspace(p,p if p2 is None else p2,n);
    if i<0:x=x[-i:];q=q[-i:];n=len(x);i=0
    L[i:i+n]+=x*a*np.cos((q+1)*np.pi/4);R[i:i+n]+=x*a*np.sin((q+1)*np.pi/4)
def whoosh(d,lo,hi,pk=.6):
    n=int(d*sr);u=np.linspace(0,1,n);x=g.standard_normal(n);a=band(x,lo,lo*2.5);b=band(x,lo*2,hi);a/=abs(a).max();b/=abs(b).max()
    e=np.where(u<pk,(u/pk)**2.2,((1-u)/(1-pk))**1.7);return (a*(1-.6*e)+b*.9*e)*e
def tap(f=1500,d=.07,low=170):
    n=int(d*4*sr);t=np.arange(n)/sr;x=g.standard_normal(n);k=band(x,f*.6,f*2.2);k/=abs(k).max();return k*np.exp(-t/.006)*.7+np.sin(2*np.pi*low*t*(1+.6*np.exp(-t/.02)))*np.exp(-t/.035)*(1-np.exp(-t/.001))
def thud(f=62,d=.5):
    n=int(d*2*sr);t=np.arange(n)/sr;ph=2*np.pi*np.cumsum(f*(1+1.1*np.exp(-t/.035)))/sr;x=band(g.standard_normal(n),80,500);x/=abs(x).max();return np.sin(ph)*np.exp(-t/(d*.32))*(1-np.exp(-t/.004))+x*np.exp(-t/.03)*.25
io=lambda x:np.where(x<.5,8*x**4,1-(-2*x+2)**4/2)
# room tone, a little airier in the dark scenes
n=N;x=band(g.standard_normal(n),90,900);y=band(g.standard_normal(n),90,900);L[:n]+=x/abs(x).max()*.022;R[:n]+=y/abs(y).max()*.022
import json
last={}
for t,k in sorted(json.load(open('snd.json'))):
    if k in('wh','whd','sw') and t-last.get('w',-9)<.12: continue
    if k in('wh','whd','sw'): last['w']=t
    p=g.uniform(-.35,.35)
    if k=='wh': add(whoosh(1.0,170,3000,.4),t-.1,.24,-p,p)
    if k=='whd': add(whoosh(1.1,110,2600,.45),t-.12,.30,p,-p)
    if k=='sw': add(whoosh(.6,350,3600,.5),t-.05,.13,.4,-.2)
    if k=='tick': add(tap(2000,.04,300),t,.13,p)
    if k=='tap': add(tap(1700,.07,190),t,.46,.15);add(thud(80,.16),t,.14,.15)
    if k=='tock': add(tap(2400,.03,420),t,.17,p)
    if k=='thud': add(thud(56,.6),t,.34)
    if k=='thud2': add(thud(64,.4),t,.42);add(tap(1000,.06,200),t,.18)
    if k=='lock': add(thud(70,.4),t,.36);add(tap(1100,.09,330),t,.24)
    if k=='dot': add(tap(900,.09,240),t+.05,.34,.25)
    if k=='click': add(tap(1200,.08,150),t+.08,.30)
    if k=='draw': add(whoosh(1.5,250,2600,.75),0,.10,-.5,.5)
    if k=='day': add(whoosh(3.6,150,1400,.5),t,.11,-.7,.7)
    if k=='end': add(tap(900,.09,240),t,.30,-.1);add(thud(55,.9),t,.28)
    if k=='qib':
        T=np.linspace(22.4,24.35,4000);dg=74*(1-io((T-22.4)/1.95));l=74//5
        for a,b in zip(T,dg):
            if b//5<l:l=b//5;add(tap(3200,.02,900),a,.13,.15*np.sin(a*9))
o=np.stack([L[:N],R[:N]],1)
# small shared room
ir=np.exp(-np.arange(int(.9*sr))/sr/.22)[:,None]*g.standard_normal((int(.9*sr),2));m=2**int(np.ceil(np.log2(N+len(ir))))
for c in(0,1):
    w=np.fft.irfft(np.fft.rfft(o[:,c],m)*np.fft.rfft(band(ir[:,c],200,3500),m),m)[:N];o[:,c]+=w/abs(w).max()*abs(o[:,c]).max()*.16
f=np.ones(N);f[:int(.05*sr)]=np.linspace(0,1,int(.05*sr));k=int(1.2*sr);f[-k:]=np.linspace(1,0,k);o*=f[:,None];o=np.tanh(o/abs(o).max()*1.5)*.78
w=wave.open('s2.wav','wb');w.setnchannels(2);w.setsampwidth(2);w.setframerate(sr);w.writeframes((o*32767).astype('<i2').tobytes());w.close()

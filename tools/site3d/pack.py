# Packs what bake.py wrote into one light picture per time of day: site3d/light/<time>.webp, 2560x1024.
# Eight 512x512 cells for the paper sheets (4 x 2), then the floor (512x1024). python pack.py <bake folder>
import sys,math,numpy as np
from PIL import Image
src=sys.argv[1].rstrip('/')+'/';N=512
def fill(a,hole):   # paint the open archway with the paper colour around it, so no edge pixel mixes with the hole
    lv=[(a*~hole[...,None],(~hole).astype(float))]
    while lv[-1][0].shape[0]>1:
        c,w=lv[-1];s=c.shape[0]//2
        lv.append((c.reshape(s,2,s,2,3).sum((1,3)),w.reshape(s,2,s,2).sum((1,3))))
    out=lv[-1][0]/np.maximum(lv[-1][1],1e-9)[...,None]
    for c,w in lv[-2::-1]:
        up=np.asarray(out).repeat(2,0).repeat(2,1);k=np.minimum(w,1)[...,None]
        out=np.where(w[...,None]>0,c/np.maximum(w,1e-9)[...,None],up)
    return out
for t in sys.argv[2:] or ('fajr','day','maghrib','isha'):
    im=np.zeros((2*N,5*N,3))
    for i in range(8):
        w=13.4-i*1.18;h=12.6-i*.98;X=44 if i==0 else w+5;Y=34 if i==0 else h+5
        a=np.asarray(Image.open(src+f'{t}-s{i}.png').convert('RGB').resize((N,N),Image.LANCZOS)).astype(float)
        x=np.abs((np.arange(N)+.5)/N*2*X-X)[None,:];y=(Y-(np.arange(N)+.5)/N*(Y+10))[:,None]
        px=2*X/N*1.6;r=w*1.28;cx=w-r;sp=h-math.sqrt(r*r-cx*cx)      # the arch, grown by 1.6 pixels
        hole=np.where(y<=sp,x<w+px,(x-cx)**2+(y-sp)**2<(r+px)**2)&np.ones((N,N),bool)
        im[(i>>2)*N:(i>>2)*N+N,(i%4)*N:(i%4)*N+N]=fill(a,hole)
    im[:,4*N:]=np.asarray(Image.open(src+f'{t}-floor.png').convert('RGB').resize((N,2*N),Image.LANCZOS))
    if t=='isha':   # blue paper under amber light comes out grass green: keep the brightness, turn the hue to lamp light on slate
        f=im[:,4*N:];l=f@(.3,.59,.11);k=np.clip((l-38)/90,0,1)[...,None]
        im[:,4*N:]=f*.25+.75*((1-k)*np.array((.42,1.08,1.5))*l[...,None]+k*np.array((1.5,.98,.6))*l[...,None])
    lift={'isha':(5,20,31),'fajr':(4,10,24)}.get(t)
    if lift: im[:,:4*N]+=np.array(lift)*(1-im[:,:4*N]/255)**3     # so the deepest paper stays blue, not black
    Image.fromarray(im.clip(0,255).round().astype('uint8')).save(f'site3d/light/{t}.webp',quality=90,method=6)
    print(t)

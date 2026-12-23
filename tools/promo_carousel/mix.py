# body render + screen pass -> one transparent picture per slide
import sys,numpy as np;from PIL import Image
P='pre-' if '--pre' in sys.argv else ''
for l in('id','en'):
  for i in [int(x) for x in sys.argv[1:] if x.isdigit()] or range(1,8):
    try:si=Image.open(f'r3/{P}scr-{l}-{i}.png').convert('RGBA');s=np.asarray(si).astype(float)/255;b=np.asarray(Image.open(f'r3/{P}b-id-{i}.png').convert('RGBA').resize(si.size,Image.LANCZOS)).astype(float)/255
    except FileNotFoundError: continue
    A=b[...,3];C=b[...,:3]*A[...,None]
    sa=s[...,3:4]
    A=np.clip((A-.05)/.95,0,1);C=np.where((A<.995)[...,None],0,C) if False else b[...,:3]*A[...,None]
    C=C*(1-sa*.9)+s[...,:3]*sa;A=np.maximum(A,sa[...,0])
    o=np.dstack([np.clip(C/np.maximum(A,1e-4)[...,None],0,1),A]);Image.fromarray((o*255).round().astype('uint8')).save(f'up/{l}-p{i}.webp',quality=90,method=4)

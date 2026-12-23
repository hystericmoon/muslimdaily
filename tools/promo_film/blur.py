# Started by blur.js: averages the moments of each frame in linear light and writes <folder>/<frame>.jpg
import io,os,sys,numpy as np
from PIL import Image
LIN=((np.arange(256)/255)**2.2*65535).astype(np.uint32)
SRGB=np.clip(np.round((np.arange(65536)/65535)**(1/2.2)*255),0,255).astype(np.uint8)
s,i=0,sys.stdin.buffer
while h:=i.readline():
    f,last,n=map(int,h.split());s=s+LIN[np.asarray(Image.open(io.BytesIO(i.read(n))).convert('RGB'))]
    if last:
        q=f'{sys.argv[1]}/{f:05d}'
        Image.fromarray(SRGB[np.minimum(65535,(s+last//2)//last)]).save(q+'.tmp','JPEG',quality=96,subsampling=2);os.rename(q+'.tmp',q+'.jpg');s=0

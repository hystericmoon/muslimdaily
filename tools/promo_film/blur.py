# python3 blur.py v|h: averages the moments blur.js captured (in linear light) into b<v|h>/out/<frame>.png
import glob,os,sys,numpy as np
from collections import defaultdict
from concurrent.futures import ProcessPoolExecutor as P
from PIL import Image
D='b'+sys.argv[1]
LIN=((np.arange(256)/255)**2.2*65535).astype(np.uint32)
SRGB=np.clip(np.round((np.arange(65536)/65535)**(1/2.2)*255),0,255).astype(np.uint8)
def one(a):
    f,ps=a;s=0
    for p in ps:s=s+LIN[np.asarray(Image.open(p).convert('RGB'))]
    Image.fromarray(SRGB[np.minimum(65535,(s+len(ps)//2)//len(ps))]).save(f'{D}/out/{f}.png',compress_level=1)
if __name__=='__main__':
    os.makedirs(D+'/out',exist_ok=True);g=defaultdict(list)
    for p in sorted(glob.glob(D+'/*_*.png')):g[os.path.basename(p)[:5]].append(p)
    with P(3) as x:list(x.map(one,g.items()))

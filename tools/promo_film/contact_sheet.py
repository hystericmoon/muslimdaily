import glob,sys
from PIL import Image,ImageDraw
v=sys.argv[1];f=sorted(glob.glob(f'st{v}/*.jpg'));w,h,c={'h':(480,270,5),'v':(216,384,11),'s':(360,360,6)}[v];W=Image.new('RGB',(c*(w+4),(len(f)+c-1)//c*(h+18)),'#f0f')
for i,x in enumerate(f):
    m=Image.open(x).resize((w,h),Image.LANCZOS);W.paste(m,(i%c*(w+4),i//c*(h+18)+16));ImageDraw.Draw(W).text((i%c*(w+4),i//c*(h+18)+2),x[4:-4],fill='white')
W.save(f'ck{v}.jpg',quality=88)

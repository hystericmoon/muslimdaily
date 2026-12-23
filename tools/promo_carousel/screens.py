import os
# phone screens: app capture + a plain Android status bar; home screen with the real widgets
from PIL import Image,ImageDraw,ImageFont
B=os.environ['CAROUSEL_DIR']+'/'
import glob
F=[p for p in glob.glob('**/res/font/*lus*akarta*.ttf',recursive=True)]+glob.glob('**/*akarta*.ttf',recursive=True)
def bar(im,t,c=(18,33,31,255)):
    k=4;W,H=960,96;o=Image.new('RGBA',(W*k,H*k),(0,0,0,0));d=ImageDraw.Draw(o)
    f=ImageFont.truetype(F[0],36*k)
    try:f.set_variation_by_axes([600])
    except Exception:pass
    d.text((56*k,54*k),t,font=f,fill=c,anchor='lm')
    x,y=W-60,54
    d.rounded_rectangle([(x-46)*k,(y-13)*k,x*k,(y+13)*k],7*k,outline=c,width=3*k);d.rounded_rectangle([(x-41)*k,(y-8)*k,(x-12)*k,(y+8)*k],3*k,fill=c);d.rectangle([(x+2)*k,(y-5)*k,(x+5)*k,(y+5)*k],fill=c)
    x-=78;R=26
    d.pieslice([(x-R)*k,(y+14-R)*k,(x+R)*k,(y+14+R)*k],225,315,fill=c)
    x-=68
    for i in range(4): d.rounded_rectangle([(x+i*9)*k,(y+13-7*(i+1))*k,(x+i*9+6)*k,(y+13)*k],2*k,fill=c)
    im.paste(o.resize((W,H),Image.LANCZOS),(0,0),o.resize((W,H),Image.LANCZOS));return im
T=dict(today='07.00',salat='11.40',library='09.00',mosque='11.51',qibla='11.52')
T['ram-dark']='17.40'
for k in('sand','purple','green','coral','blue'): T['c-'+k]='07.00'
for l in('id','en'):
    for n,t in T.items():
        s=Image.open(B+'out2/%s-%s.png'%(l,'today-l' if n=='today' else n)).convert('RGB').resize((960,2064),Image.LANCZOS);im=Image.new('RGB',(960,2160));im.paste(s.crop((0,0,960,14)).resize((960,1),Image.BOX).resize((40,1),Image.BOX).resize((960,96),Image.BICUBIC),(0,0));im.paste(s,(0,96))
        bar(im,t if l=='id' else t.replace('.',':'),(240,245,245,255) if sum(s.getpixel((480,2)))<380 else (18,33,31,255)).save(B+f'scr/{l}-{n}.png')
    g=Image.new('RGB',(1,2160))
    for y in range(2160):
        q=y/2160;g.putpixel((0,y),tuple(round(a+(b-a)*q) for a,b in zip((214,232,233),(247,250,250))))
    im=g.resize((960,2160));a=Image.open(B+'up/art-arch.webp').convert('RGBA');w=1180;a=a.resize((w,round(a.height*w/a.width)),Image.LANCZOS);im.paste(a,((960-w)//2,1080),a)
    y=170
    for k in('arch','cards'):
        s=Image.open(B+f'out/{l}-w-{k}.png').convert('RGBA');w=880;h=round(s.height*w/s.width);s=s.resize((w,h),Image.LANCZOS)
        m=Image.new('L',(w*2,h*2),0)
        im.paste(s,(40,y),s);y+=h+36
    ic=Image.open('docs/brand/adwam-app-icon-512.png').convert('RGBA').resize((150,150),Image.LANCZOS)
    q=Image.new('L',(600,600),0);ImageDraw.Draw(q).rounded_rectangle([0,0,599,599],150,fill=255);ic.putalpha(q.resize((150,150),Image.LANCZOS));im.paste(ic,(70,y+24),ic);d=ImageDraw.Draw(im);f=ImageFont.truetype(F[0],30)
    try:f.set_variation_by_axes([600])
    except Exception:pass
    d.text((145,y+204),'Adwam',font=f,fill=(18,33,31),anchor='mm')
    bar(im,'08.30' if l=='id' else '08:30').save(B+f'scr/{l}-home.png')
print(F[:2])

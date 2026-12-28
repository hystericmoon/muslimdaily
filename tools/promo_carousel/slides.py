import json,sys,os,datetime
S=os.environ['CAROUSEL_DIR']+'/'
urls=json.load(open(S+'urls.json')); LOCAL='--local' in sys.argv
U=(lambda n:'../../up/'+n+'.webp' if n not in('font','lockup') else {'font':'site/fonts/plus-jakarta-sans.woff2','lockup':'site/brand/adwam-lockup-latin.svg'}[n]) if LOCAL else (lambda n:urls[n])
INK='#12211f';TEAL='#1f5f5b';SUB='#3f4947'
def art(s,cx,top,w,op=1):
    r=1680/(1984 if s=='arcade' else 1600)
    return f'<img src="{U("art-"+s)}" alt="" style="position: absolute; left: {round(cx-w/2)}px; top: {top}px; width: {w}px; height: {round(w*r)}px; opacity: {op}">'
def phone(l,n,alt,x,y,w,crop=None):
    h=round(w*2064/960); r=round(w*.115); b=round(w*.022)
    H=f'height: {crop}px; ' if crop else f'height: {h}px; '
    return (f'<div style="position: absolute; left: {x}px; top: {y}px; width: {w}px; {H}box-sizing: content-box; border: {b}px solid #101816; border-radius: {r}px; overflow: hidden; background: #f5fafb; box-shadow: 0 40px 80px -24px rgba(16,44,42,0.45)">'
     f'<img src="{U(l+"-"+n)}" alt="{alt}" style="display: block; width: {w}px; height: {h}px"></div>')
def widget(l,n,alt,x,y,w):
    h=round(w*164/340)
    return f'<img src="{U(l+"-w-"+n)}" alt="{alt}" style="position: absolute; left: {x}px; top: {y}px; width: {w}px; height: {h}px; border-radius: {round(w*24/340)}px; box-shadow: 0 32px 64px -24px rgba(16,44,42,0.5)">'
def head(t,sub='',top=88,size=100,tag='h1',w=904):
    s=f'<p style="margin: 0; font-size: 42px; line-height: 1.32; font-weight: 500; color: {SUB}; text-wrap: balance">{sub}</p>' if sub else ''
    return f'<div style="position: absolute; left: 88px; top: {top}px; width: {w}px; display: flex; flex-direction: column; gap: 28px"><h1 style="margin: 0; font-size: {size}px; line-height: 1.05; letter-spacing: -0.035em; word-spacing: 0.05em; font-weight: 800; color: {INK}; text-wrap: balance">{t}</h1>{s}</div>'
def lock(x,y,w): return f'<img src="{U("lockup")}" alt="Adwam" style="position: absolute; left: {x}px; top: {y}px; width: {w}px; height: {round(w*174/705)}px">'
T={
'id':dict(h1='Shalat, dzikir, dan doa.',s1='Sedikit, tapi setiap hari.',
 h2='Jadwal shalat',s2='Dari Subuh sampai Isya, dengan iqamah yang bisa diatur.',
 h3='Lihat jadwal dari layar utama',s3='Pasang widget, tidak perlu buka aplikasi.',
 h4='250+ doa dan dzikir',s4='Setiap doa mencantumkan sumbernya.',
 h6='Masjid terdekat dan arah kiblat',s6='75.000 masjid dan mushalla di Indonesia, tersedia tanpa internet.',
 h7='Jadwal Ramadan',s7='Hitung mundur berbuka dan batas akhir sahur setiap hari.',
 h8='16 pilihan warna',s8='Dalam mode terang dan gelap.',
 h9='Gratis.<br>Tanpa iklan.<br>Tanpa akun.',s9='Bisa dipakai tanpa internet.',cta='Unduh untuk Android'),
'en':dict(h1='Prayer, adhkar and duas.',s1='A little, every day.',
 h2='Prayer times',s2='From Fajr to Isha, with iqamah times you can adjust.',
 h3='Prayer times on your home screen',s3='Add a widget. No need to open the app.',
 h4='250+ duas and adhkar',s4='Each one shows its source.',
 h6='Nearby mosques and qibla direction',s6='75,000 mosques and prayer rooms in Indonesia, available offline.',
 h7='Ramadan times',s7='An iftar countdown and the end of suhur, every day.',
 h8='16 colour themes',s8='In light and dark mode.',
 h9='Free.<br>No ads.<br>No account.',s9='Works offline.',cta='Download for Android')}
ALT={'id':['Layar Hari ini di Adwam','Jadwal shalat dengan iqamah','Widget Lengkung','Widget Dua kartu','Widget Cakrawala','Pustaka doa','Latihan menghafal dengan kata yang disembunyikan','Daftar masjid terdekat','Kompas kiblat','Layar Ramadan dengan hitung mundur berbuka','Lima ponsel dengan Adwam dalam warna pasir, ungu, hijau, biru, dan koral'],
'en':['The Today screen in Adwam','Prayer schedule with iqamah times','Arch widget','Two cards widget','Sky widget','Dua library','Memorizing practice with hidden words','List of nearby mosques','Qibla compass','Ramadan screen with a countdown to iftar','Five phones showing Adwam in sand, purple, green, blue and coral']}
colors=sorted(f[:-5] for f in os.listdir(S+'up') if f.startswith('c-') and 'wallpaper' not in f)
def card2(l,alt): return widget(l,'cards',alt,170,926,740).replace('box-shadow: 0 32px 64px -24px rgba(16,44,42,0.5)','box-shadow: none')
def slides(l):
    t=T[l];a=ALT[l]
    def c8():
        c='000000 1B8A4B 1F5FBF 6750A4 C62828 7A1F3D 00616E A47864 B8892B 2F2A6B 8A9A7B B5727E 9C8AC9 F2A07B A07AA0 FF6F4A'.split()
        return '<div style="position: absolute; left: 88px; top: 336px; width: 904px; display: flex; justify-content: space-between">'+''.join(f'<div style="width: 44px; height: 44px; border-radius: 22px; background: #{x}"></div>' for x in c)+'</div>'
    def p3(i,alt): return f'<img src="{U(l+"-p"+str(i))}" alt="{alt}" style="position: absolute; left: 0px; top: 0px; width: 1080px; height: 1350px">'
    return [
     ('Cover' if l=='en' else 'Sampul', art('arch',540,540,1080)+p3(1,a[0])+lock(88,88,232)+head(t['h1'],t['s1'],top=184,size=112)),
     (t['h2'], art('ogee',540,330,1080)+p3(2,a[1])+head(t['h2'],t['s2'])),
     (t['h3'], art('arcade',540,410,1080)+p3(3,a[2]+', '+a[3])+head(t['h3'],t['s3'])),
     (t['h4'], art('gate',540,410,1060)+p3(4,a[5])+head(t['h4'],t['s4'])),
     (t['h6'], art('arch',540,450,1080)+p3(5,a[7]+', '+a[8])+head(t['h6'],t['s6'],size=92)),
     (t['h7'], art('striped',540,330,1080)+p3(6,a[9])+head(t['h7'],t['s7'])),
     (t['h8'], p3(7,a[10])+head(t['h8'],t['s8'])+c8()),
     (t['cta'], lock(88,88,232)+head(t['h9'],t['s9'],top=184,size=100)
       +f'<div style="position: absolute; left: 88px; top: 650px; width: 904px; display: flex; flex-direction: column; gap: 10px"><p style="margin: 0; font-size: 44px; line-height: 1.25; font-weight: 800; letter-spacing: -0.02em; color: {INK}">{t["cta"]}</p><p style="margin: 0; font-size: 42px; line-height: 1.25; font-weight: 600; color: {TEAL}">adwam.hahostudio.id</p><p style="margin: 0; font-size: 42px; line-height: 1.25; font-weight: 500; color: {SUB}">mail@hahostudio.id</p></div>'+art('arcade',540,850,960)),
    ]
def doc(l,title,body):
    return f'''<!doctype html>
<html lang="{l}">
<head>
<meta charset="utf-8">
<title>{title.replace("<br>"," ")}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<style>
@font-face{{font-family:"Plus Jakarta Sans";src:url({U("font")}) format("woff2");font-weight:200 800}}
body{{margin:0}}
a{{color:#1f5f5b}}a:hover{{color:#12211f}}
</style>
</helmet>
<div style="position: relative; width: 1080px; height: 1350px; overflow: hidden; background: #ffffff; font-family: 'Plus Jakarta Sans', system-ui, sans-serif">
{body}
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":1080,"height":1350}}}}'>
class Component extends DCLogic {{ renderVals() {{ return {{}} }} }}
</script>
</body>
</html>
'''
out=S+('local/' if LOCAL else 'root/project/'); os.makedirs(out,exist_ok=True)
boards={};order=[]
for l in('id','en'):
    for i,(title,b) in enumerate(slides(l)):
        f='Main.dc.html' if l=='id' and i==0 else f'{l}-{i+1}.dc.html'
        f=f if f[0].isalpha() else 'S'+f
        open(out+f,'w').write(doc(l,title,b)); order.append(f)
        boards[f]=dict(x=i*1160,y=0,w=1080,h=1350,title=f'{i+1} · {title.replace("<br>"," ")}',page='instagram' if l=='id' else 'linkedin')
json.dump({"v":3,"createdOnFiles":{"v":1,"at":datetime.datetime.now(datetime.UTC).strftime('%Y-%m-%dT%H:%M:%SZ')},"title":"Adwam feature carousel","launch":{"view":"canvas","page":"instagram"},"pages":[{"id":"instagram","name":"Instagram (Indonesian)"},{"id":"linkedin","name":"LinkedIn (English)"}],"boards":boards,"order":order,"notes":{},"designSystems":[]},open(out+'canvas.json','w'),ensure_ascii=False)

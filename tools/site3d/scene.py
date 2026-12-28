import os,sys,math,re,time
os.environ['CAROUSEL_DIR']='/x'
ROOT=os.path.abspath(os.path.dirname(os.path.abspath(__file__))+'/../..')+'/'
src=open(ROOT+'tools/promo_carousel/phone.py').read()
exec(src.split('PX=68.')[0]); from mathutils import Vector
PX=68.; SCR=True
SC=os.environ['SCREENS'].rstrip('/')+'/'  # app screens: website-concept/screens in the private Drive folder "Adwam Promo"
name=sys.argv[1]; pct=int(sys.argv[2]); smp=int(sys.argv[3])
rnd=math.radians
def lin(h,k=1): return tuple((((int(h[i:i+2],16)/255)+.055)/1.055)**2.4*k for i in(1,3,5))
def paper(h,tr=.25,n='paper'):
    m=mat(n,lin(h),0,.92,0,.12);nt=m.node_tree;b=nt.nodes['Principled BSDF']
    tc=nt.nodes.new('ShaderNodeTexCoord');a=nt.nodes.new('ShaderNodeTexNoise');a.inputs['Scale'].default_value=9;a.inputs['Detail'].default_value=9;a.inputs['Roughness'].default_value=.72
    bp=nt.nodes.new('ShaderNodeBump');bp.inputs['Strength'].default_value=.5;bp.inputs['Distance'].default_value=.09
    nt.links.new(tc.outputs['Object'],a.inputs['Vector']);nt.links.new(a.outputs[0],bp.inputs['Height']);nt.links.new(bp.outputs[0],b.inputs['Normal'])
    t=nt.nodes.new('ShaderNodeBsdfTranslucent');t.inputs[0].default_value=(*lin(h),1);mx=nt.nodes.new('ShaderNodeMixShader');mx.inputs[0].default_value=tr
    o=[q for q in nt.nodes if q.type=='OUTPUT_MATERIAL'][0];nt.links.new(b.outputs[0],mx.inputs[1]);nt.links.new(t.outputs[0],mx.inputs[2]);nt.links.new(mx.outputs[0],o.inputs[0]);return m
def glass(h='#ffffff',r=.02,ior=1.45):
    m=mat('gl',lin(h),0,r,0,.5);b=m.node_tree.nodes['Principled BSDF'];b.inputs['Transmission Weight'].default_value=1;b.inputs['IOR'].default_value=ior
    nt=m.node_tree;lp=nt.nodes.new('ShaderNodeLightPath');tr=nt.nodes.new('ShaderNodeBsdfTransparent');tr.inputs[0].default_value=(*[.55+.45*c for c in lin(h)],1);mx=nt.nodes.new('ShaderNodeMixShader')
    o=[q for q in nt.nodes if q.type=='OUTPUT_MATERIAL'][0];nt.links.new(lp.outputs['Is Shadow Ray'],mx.inputs[0]);nt.links.new(b.outputs[0],mx.inputs[1]);nt.links.new(tr.outputs[0],mx.inputs[2]);nt.links.new(mx.outputs[0],o.inputs[0]);return m
def emit(h,p):
    m=mat('em',(0,0,0));b=m.node_tree.nodes['Principled BSDF'];b.inputs['Emission Color'].default_value=(*lin(h),1);b.inputs['Emission Strength'].default_value=p;return m
def cut(polys,z,mt,th=.12,bv=.03,par=None,closed=True):
    c=bpy.data.curves.new('c','CURVE');c.dimensions='2D';c.fill_mode='BOTH';c.extrude=th;c.bevel_depth=bv;c.bevel_resolution=3
    for p in polys:
        s=c.splines.new('POLY');s.points.add(len(p)-1)
        for q,(x,y) in zip(s.points,p): q.co=(x,y,0,1)
        s.use_cyclic_u=True
    o=bpy.data.objects.new('cut',c);bpy.context.collection.objects.link(o);o.location=(0,0,z);c.materials.append(mt);o.parent=par;return o
def arch(w,h,base=-14,n=40,k=1.28):   # pointed arch: two arcs meeting at the top
    r=w*k;cx=w-r;top=math.sqrt(r*r-cx*cx);sp=h-top;a1=math.acos(-cx/r);p=[(w,base)]
    p+=[(cx+r*math.cos(a1*i/n),sp+r*math.sin(a1*i/n)) for i in range(n+1)]
    p+=[(-x,y) for x,y in p[::-1][1:]];return p
def mark(z,mt,gold,s,x,y,rot=(0,0,0),th=.35):
    d=open(ROOT+'docs/brand/adwam-mark.svg').read();ps=re.findall(r'<path d="([^"]+)"',d)+[]
    e=bpy.data.objects.new('mk',None);bpy.context.collection.objects.link(e);e.location=(x,y,z);e.rotation_euler=Euler([rnd(q) for q in rot],'XYZ')
    polys=[]
    for q in ps:
        for sub in q.split('M')[1:]:
            n=[float(v) for v in re.findall(r'-?\d+\.?\d*',sub)];polys.append([((a-242)*s,(160-b)*s) for a,b in zip(n[::2],n[1::2])])
    big=[p for p in polys if len(p)>8]
    line=[p for p in big if min(q[0] for q in p)<150*s]; dot=[p for p in big if p not in line]
    cut(line,0,mt,th,.09,e)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=34*s,segments=64,ring_count=32,location=(0,0,0));o=bpy.context.object;o.parent=e;o.location=((484-32-242)*s,(160-288)*s,0);o.data.materials.append(gold)
    for p in o.data.polygons:p.use_smooth=True
    return e
def slab(w,h,x,y,z,rot,mt,r=.7,d=.22):
    e=bpy.data.objects.new('sl',None);bpy.context.collection.objects.link(e);e.location=(x,y,z);e.rotation_euler=Euler([rnd(q) for q in rot],'XYZ')
    a=[(.12*(1-math.sin(t)),-d+.12*(1-math.cos(t))) for t in[math.pi/2*i/8 for i in range(9)]]
    loft('slab',a+[(i,-zz) for i,zz in a[::-1]],mt,e,(1,1),w,h,r);return e
def ph(img,x,y,z,wpx,rot): phone(SC+img+'.png',540+x*PX,675-y*PX,z,wpx,rot)
def floor(h,y=-9.5,tr=0):
    bpy.ops.mesh.primitive_plane_add(size=260,location=(0,y,-20),rotation=(-math.pi/2,0,0));bpy.context.object.data.materials.append(paper(h,tr))
bpy.ops.wm.read_factory_settings(use_empty=True);sc=bpy.context.scene
sc.render.engine='CYCLES';sc.cycles.samples=smp;sc.cycles.use_denoising=True;sc.cycles.max_bounces=10;sc.cycles.transmission_bounces=8;sc.cycles.sample_clamp_indirect=4;sc.cycles.caustics_refractive=False;sc.cycles.caustics_reflective=False
sc.render.threads_mode='FIXED';sc.render.threads=2
sc.render.resolution_x,sc.render.resolution_y=1600,1000;sc.render.resolution_percentage=pct
sc.view_settings.view_transform='Khronos PBR Neutral'
w=bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;bg=w.node_tree.nodes['Background']
def world(h,p): bg.inputs[0].default_value=(*lin(h),1);bg.inputs[1].default_value=p
def look(l,t):
    from mathutils import Matrix
    z=(Vector(l)-Vector(t)).normalized();x=Vector((0,1,0)).cross(z).normalized();y=z.cross(x)
    return Matrix((x,y,z)).transposed().to_euler()
_area=area
def area(*a,**k):
    _area(*a,**k);bpy.context.collection.objects[-1].visible_camera=False;bpy.context.collection.objects[-1].visible_transmission=False
def cam(loc,tgt,lens,f=None,fs=2.2):
    c=bpy.data.cameras.new('c');co=bpy.data.objects.new('c',c);bpy.context.collection.objects.link(co);sc.camera=co;co.location=loc;co.rotation_euler=look(loc,tgt);c.lens=lens;c.clip_end=400
    if f: c.dof.use_dof=True;c.dof.focus_distance=f;c.dof.aperture_fstop=fs
gold=mat('gold',lin('#d9a520'),1,.18)
T={ # paper front -> back, sky glow, key light, world
 'fajr':(['#c9d6e6','#a9bdd6','#86a0c2','#6582ab','#476691','#2f4c76','#1f365c','#152748'],'#ffb98a',9,'#b9ccff',.5,'#8fa6d8',.35),
 'day':(['#f4f7f5','#dcebe8','#bcdad6','#95c3be','#6aa7a2','#438883','#266963','#134b47'],'#ffd08a',11,'#fffaf2',1.4,'#dff3f2',.75),
 'maghrib':(['#f6dcd6','#f0c0b9','#e3a09f','#cf7f8c','#ad607e','#83476f','#5b335d','#3a2347'],'#ffb861',12,'#ffdcc8',1.0,'#d9b3c4',.55),
 'isha':(['#3f6570','#365a66','#2d4e5b','#254350','#1e3946','#182f3c','#122632','#0d1e28'],'#ffc163',13,'#a9ccff',1.15,'#5f86b0',.75)}
def tunnel(t,ph_img):
    pal,glow,gp,key,kp,wc,wp=T[t]; world(wc,wp)
    for i,c in enumerate(pal):
        ww=13.4-i*1.18;hh=12.6-i*.98
        o=[(-60,-30),(60,-30),(60,45),(-60,45)]
        cut([o,arch(ww,hh,-29)],4-i*4.2,paper(c,.3))
    bpy.ops.mesh.primitive_plane_add(size=90,location=(0,0,-36));bpy.context.object.data.materials.append(emit(glow,gp*.32))
    area((0,3,-31),(7,14),gp*520,lin(glow),(0,-2,0));area((-22,26,34),(12,12),kp*16000,lin(key),(0,0,-4));area((26,8,30),(5,22),kp*3500,(1,1,1),(0,0,0))
    floor(pal[1],-9.6)
    ph(ph_img,3.1,-2.5,2,400,(-3,-17,1.5))
E_=name.split('-')
if E_[0]=='tunnel':
    tunnel(E_[1],{'fajr':'id-salat','day':'id-today','maghrib':'id-ram-dark','isha':'id-ram-dark'}[E_[1]])
    g=glass('#e9fbf8',.03); mark(5.2,g,gold,.0165,-5.6,-6.9,(2,20,0),.5)
    slab(4.6,2.9,-6.6,2.4,3.4,(4,24,-6),g);slab(3.4,3.4,8.9,2.6,3.6,(-6,-28,8),g,1.1);
    bpy.ops.mesh.primitive_uv_sphere_add(radius=1.25,segments=96,ring_count=48,location=(9.4,-8.3,5.5));o=bpy.context.object;o.data.materials.append(g);[setattr(p,'use_smooth',True) for p in o.data.polygons]
    cam((1.2,.2,45),(.2,-.6,-4),43,43)
elif name=='glass':
    world('#eaf4f3',.55);floor('#f6f4ee',-8);cut([[(-90,-30),(90,-30),(90,60),(-90,60)]],-34,paper('#eef3f0',.1))
    cols=['#bfeee6','#a5e3da','#ffe2a6','#a9d9e6','#8fd4c9']
    for i,c in enumerate(cols):
        a=arch(10.5-i*1.25,11.5-i*1.15,-8);b=arch(9.4-i*1.25,10.4-i*1.15,-8.0);cut([a[:]+[],b],-i*4.6,glass(c,.015),.55,.16)
    area((-26,30,8),(4,4),30000,lin('#fff0d2'),(0,-6,-6));area((25,12,30),(6,24),4500);area((0,4,-30),(16,16),2500,lin('#ffd79a'),(0,0,0))
    ph('id-today',0,-.6,3,440,(-2,-14,1));mark(7,glass('#d8fbf4',.02),gold,.0125,6.6,-6.0,(0,-22,0),.4)
    cam((6.5,3.5,34),(0,-.6,-3),42,33)
elif name=='book':
    world('#e8efee',.42);floor('#cfe0dd',-9.0)
    pg=paper('#fbf8f1',.15);cv=paper('#1f5f5b',0)
    def box2(loc,dim,mt,rot=(0,0,0)):
        bpy.ops.mesh.primitive_cube_add(size=1,location=loc,rotation=[rnd(q) for q in rot]);o=bpy.context.object;o.scale=dim;o.data.materials.append(mt)
        md=o.modifiers.new('b','BEVEL');md.width=.05;md.segments=3
    for s in(1,-1):
        box2((s*9.2,-8.6,1),(18.6,.35,18),cv,(0,0,s*2))
        for k in range(9): box2((s*(8.9-.05*k),-8.25+k*.11,1),(17.6-.12*k,.07,17-.1*k),pg,(0,0,s*(2+k*.35)))
    pal=['#1c6660','#2f827b','#549f98','#83bdb6','#b2d8d2','#dcedea']
    for i,c in enumerate(pal):
        ww=5.2+i*1.75;hh=1.6+i*2.1;m=paper(c,.25);z=1.5-i*1.7
        out=arch(ww+1.5,hh+1.9,-7.4);cut([out,arch(ww-.2,hh,-7.5)],z,m,.06,.02)
    for s in(1,-1):
        for i,(x,h) in enumerate(((13.6,8.5),(16.2,5.5))):
            t=[(-.62,-7.4),(.62,-7.4),(.62,h-3),(.95,h-3),(.95,h-2.6),(.5,h-2.6),(.5,h-.6),(0,h+1.6),(-.5,h-.6),(-.5,h-2.6),(-.95,h-2.6),(-.95,h-3),(-.62,h-3)]
            cut([[(x*s+a,b) for a,b in t]],-3+i*3.4,paper(['#549f98','#2f827b'][i],.2),.06,.02)
    bpy.ops.mesh.primitive_uv_sphere_add(radius=2.6,segments=96,ring_count=48,location=(0,9.8,-13));o=bpy.context.object;o.data.materials.append(emit('#ffc56b',5))
    area((0,-1,-9),(6,8),2600,lin('#ffb95e'),(0,0,10));area((-22,30,26),(9,9),17000,lin('#fff1dc'),(0,-3,0));area((26,10,24),(5,20),5000)
    ph('id-today',0,-1.2,4.2,360,(-4,-10,1));slab(4.2,2.6,-7.6,-3.4,6.4,(0,24,-4),glass('#e4fbf7',.02));mark(9.0,glass('#d8fbf4',.02),gold,.0115,7.6,-5.7,(0,-24,0),.36)
    cam((3,15,38),(0,-1.6,-1),40,40)
elif name=='fan':
    world('#eef3f2',.62);floor('#f3efe6',-9)
    cs=['#1f7a74','#2f7fb8','#4a5ec4','#7b5cc0','#a06bc9','#b79be0','#c65a8a','#d98aa0','#c8433f','#8f2f45','#e8705a','#f0a27e','#d9bd8a','#8b6a54','#8fae8a','#4c9a5f']
    for i,c in enumerate(cs):
        a=(i-7.5)*9.2;e=bpy.data.objects.new('f',None);bpy.context.collection.objects.link(e);e.location=(0,-9,-6+i*.28);e.rotation_euler=(0,0,-rnd(a))
        cut([[(x,y+9.4) for x,y in arch(2.5,6.8,-8)],[(x,y+9.4) for x,y in arch(1.5,5.4,-7.6)]],0,paper(c,.3),.05,.02,e)
    area((-20,26,28),(7,7),20000,lin('#fff1dc'),(0,0,0));area((24,8,26),(5,20),5000);area((0,3,-22),(20,14),9000,lin('#ffd9a0'),(0,0,0))
    ph('id-c-coral',0,-1.2,4,380,(-3,-14,1));cam((1.5,3,36),(0,.2,-2),42,32)
elif name=='qibla':
    world('#8fb3b8',.35);cut([[(-90,-60),(90,-60),(90,60),(-90,60)]],-9,paper('#123f3d',.1))
    for i in range(7):
        r=12.5-i*1.35;cut([[(20*math.cos(t/60*math.pi)*1.6,20*math.sin(t/60*math.pi)*1.6) for t in range(120)],[(r*(1+.09*abs(math.cos(4*t/160*math.pi)))*math.cos(t/160*math.pi),r*(1+.09*abs(math.cos(4*t/160*math.pi)))*math.sin(t/160*math.pi)) for t in range(320)]],-1-i*1.15,paper(['#e6f1ef','#c3dfdb','#97c6c0','#69a8a2','#438a84','#286b66','#17504c'][i],.25),.08,.02)
    cir=lambda r,n=160:[(r*math.cos(2*math.pi*t/n),r*math.sin(2*math.pi*t/n)) for t in range(n)]
    g=glass('#e4fbf7',.015);d=cut([cir(6.3)],2.2,g,.45,.2);d.rotation_euler=(rnd(-14),rnd(16),0)
    r=cut([cir(6.9),cir(6.45)],2.2,gold,.3,.08);r.rotation_euler=d.rotation_euler
    e=bpy.data.objects.new('n',None);bpy.context.collection.objects.link(e);e.location=(.2,.2,3.4);e.rotation_euler=(rnd(-14),rnd(16),rnd(64))
    cut([[(0,5.3),(.85,0),(0,-1.4),(-.85,0)]],0,gold,.1,.06,e)
    area((-18,24,24),(6,6),26000,lin('#fff0d8'),(0,0,0));area((24,2,20),(4,24),6000);area((0,0,-8.4),(3,3),700,lin('#ffc06a'),(0,0,10))
    cam((5,-4,30),(0,0,-1),40,27)
sc.render.image_settings.file_format='PNG';sc.render.filepath=os.getcwd()+'/out/'+name+'.png';t0=time.time();bpy.ops.render.render(write_still=True);print('DONE',name,round(time.time()-t0,1))

import os
import bpy,math,sys,json,time
from mathutils import Euler
B=os.environ['CAROUSEL_DIR']+'/'
a=sys.argv[1:];PRE='--pre' in a;SCR='--scr' in a;only=[x for x in a if x[0]!='-']
W,H,R=7.14,15.72,1.12
def rr(w,h,r,n=20):
    p=[]
    for cx,cy,s in((w/2-r,h/2-r,0),(-w/2+r,h/2-r,1),(-w/2+r,-h/2+r,2),(w/2-r,-h/2+r,3)):
        for i in range(n+1):
            t=math.pi/2*(s+i/n);p.append((cx+r*math.cos(t),cy+r*math.sin(t)))
    return p
def loft(name,prof,mat,par,cap=(1,1),w=W,h=H,r=R,uv=False,off=(0,0)):
    v=[];f=[];n=0
    for ins,z in prof:
        q=rr(w-2*ins,h-2*ins,max(r-ins,.01));n=len(q);v+=[(x+off[0],y+off[1],z) for x,y in q]
    for k in range(len(prof)-1):
        for i in range(n): f.append((k*n+i,k*n+(i+1)%n,(k+1)*n+(i+1)%n,(k+1)*n+i))
    if cap[0]:f.append(tuple(range(n-1,-1,-1)))
    if cap[1]:f.append(tuple((len(prof)-1)*n+i for i in range(n)))
    m=bpy.data.meshes.new(name);m.from_pydata(v,[],f);m.update()
    for p in m.polygons:p.use_smooth=len(p.vertices)==4
    if uv:
        u=m.uv_layers.new()
        for lp in m.loops:
            c=m.vertices[lp.vertex_index].co;u.data[lp.index].uv=(c.x/w+.5,c.y/h+.5)
    o=bpy.data.objects.new(name,m);bpy.context.collection.objects.link(o);m.materials.append(mat);o.parent=par;return o
def mat(n,base,metal=0,rough=.3,coat=0,spec=.5):
    m=bpy.data.materials.new(n);m.use_nodes=True;b=m.node_tree.nodes['Principled BSDF']
    b.inputs['Base Color'].default_value=(*base,1);b.inputs['Metallic'].default_value=metal;b.inputs['Roughness'].default_value=rough;b.inputs['Coat Weight'].default_value=coat;b.inputs['Specular IOR Level'].default_value=spec;return m
def phone(img,x,y,z,w,rot):
    e=bpy.data.objects.new('ph',None);bpy.context.collection.objects.link(e)
    s=w/PX/W;e.scale=(s,)*3;e.location=((x-540)/PX,(675-y)/PX,z);e.rotation_euler=Euler([math.radians(q) for q in rot],'XYZ')
    ti=mat('ti',(.36,.37,.37),1,.27)
    arc=[(.13*(1-math.sin(t)),-.41+.13*(1-math.cos(t))) for t in[math.pi/2*i/8 for i in range(9)]]
    loft('frame',arc+[(i,-z) for i,z in arc[::-1]],ti,e)
    gl=mat('bezel',(.003,.003,.004),0,.04,0,.5)
    g=[(.085,.40)]+[(.085+.07*(1-math.cos(t)),.40+.045*math.sin(t)) for t in[math.pi/2*i/8 for i in range(1,9)]]
    loft('glass',g,gl,e,(0,1))
    sc=mat('screen',(.0,.0,.0),0,.05,0,.35);nt=sc.node_tree;b=nt.nodes['Principled BSDF'];t=nt.nodes.new('ShaderNodeTexImage');t.image=bpy.data.images.load(img);t.interpolation='Cubic'
    nt.links.new(t.outputs[0],b.inputs['Emission Color']);b.inputs['Emission Strength'].default_value=1 if SCR else 0
    loft('screen',[(.2,.4462)],sc,e,(0,1),W,H,R,False)
    o=bpy.context.collection.objects[-1]
    m=o.data;u=m.uv_layers.new()
    sw,sh=W-.4,H-.4
    for lp in m.loops:
        c=m.vertices[lp.vertex_index].co;u.data[lp.index].uv=(c.x/sw+.5,c.y/sh+.5)
    hole=mat('hole',(.002,.002,.003),0,.08);lens=mat('lens',(.01,.012,.03),0,.02,1,1)
    loft('hole',[(0,.4475)],hole,e,(0,1),.36,.36,.18,off=(0,H/2-.17-.37));loft('lens',[(0,.4485)],lens,e,(0,1),.17,.17,.085,off=(0,H/2-.17-.37))
    # keys on the right edge, antenna lines on both
    def box(n,loc,dim,mt,bv):
        bpy.ops.mesh.primitive_cube_add(size=1);o=bpy.context.object;o.name=n;o.scale=dim;bpy.ops.object.transform_apply(location=False,rotation=False,scale=True);o.parent=e;o.location=loc;o.data.materials.append(mt)
        md=o.modifiers.new('b','BEVEL');md.width=bv;md.segments=4
        for p in o.data.polygons:p.use_smooth=True
    box('pw',(W/2+.02,1.7,0),(.12,1.25,.3),ti,.055);box('vol',(W/2+.02,4.1,0),(.12,2.3,.3),ti,.055)
    an=mat('ant',(.16,.17,.17),0,.5)
    for sx in(1,-1):
        for yy in(5.9,-5.9): box('an',(sx*(W/2-.02),yy,0),(.046,.07,.7),an,.004)
def area(loc,size,power,col=(1,1,1),target=(0,0,0),gl=True):
    d=bpy.data.lights.new('a','AREA');d.shape='RECTANGLE';d.size,d.size_y=size;d.energy=power;d.color=col;o=bpy.data.objects.new('a',d);bpy.context.collection.objects.link(o);o.location=loc;o.visible_glossy=gl
    from mathutils import Vector
    o.rotation_euler=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y').to_euler()
PX=68.;D=52
S=json.load(open(B+'shots.json'))
for name,phs in S.items():
    if only and name not in only: continue
    t0=time.time();bpy.ops.wm.read_factory_settings(use_empty=True);sc=bpy.context.scene
    sc.render.engine='CYCLES';sc.cycles.device='CPU';sc.cycles.samples=10 if SCR else 24 if PRE else 44;sc.cycles.use_denoising=not SCR;sc.cycles.max_bounces=0 if SCR else 4
    sc.render.threads_mode='FIXED';sc.render.threads=3
    sc.render.film_transparent=True;sc.view_settings.view_transform='Standard'
    sc.render.resolution_x,sc.render.resolution_y=1080,1350;sc.render.resolution_percentage=50 if PRE else 200 if SCR else 100
    sc.render.image_settings.file_format='PNG';sc.render.image_settings.color_mode='RGBA'
    c=bpy.data.cameras.new('c');co=bpy.data.objects.new('c',c);bpy.context.collection.objects.link(co);sc.camera=co;co.location=(0,0,D)
    c.sensor_fit='VERTICAL';c.sensor_height=24;c.lens=D*24/(1350/PX);c.clip_end=300
    w=bpy.data.worlds.new('w');sc.world=w;w.use_nodes=True;bg=w.node_tree.nodes['Background'];nt=w.node_tree
    tc=nt.nodes.new('ShaderNodeTexCoord');sp=nt.nodes.new('ShaderNodeSeparateXYZ');rp=nt.nodes.new('ShaderNodeValToRGB');mp=nt.nodes.new('ShaderNodeMapRange')
    mp.inputs['From Min'].default_value=-1
    nt.links.new(tc.outputs['Generated'],sp.inputs[0]);nt.links.new(sp.outputs['Y'],mp.inputs['Value']);nt.links.new(mp.outputs[0],rp.inputs[0]);nt.links.new(rp.outputs[0],bg.inputs[0])
    rp.color_ramp.elements[0].color=(.05,.06,.06,1);rp.color_ramp.elements[1].color=(.75,.78,.78,1);bg.inputs[1].default_value=.55
    area((-5,14,36),(26,26),10500,gl=False);area((26,2,3),(4,30),2600);area((-26,0,3),(4,30),2200);area((0,30,6),(26,4),1500)
    bpy.ops.mesh.primitive_plane_add(size=80,location=(0,0,-4.4));bpy.context.object.is_shadow_catcher=True;bpy.context.object.visible_glossy=False
    for q in phs: phone(B+'scr/'+q[0]+'.png',*q[1:5],q[5])
    if SCR:
        for o in list(bpy.data.objects):
            if o.type=='LIGHT' or o.is_shadow_catcher: bpy.data.objects.remove(o)
        bg.inputs[1].default_value=0
        for m in bpy.data.materials:
            if m.name.split('.')[0]!='screen' and m.use_nodes:
                h=m.node_tree.nodes.new('ShaderNodeHoldout');m.node_tree.links.new(h.outputs[0],[n for n in m.node_tree.nodes if n.type=='OUTPUT_MATERIAL'][0].inputs[0])
            elif m.name.startswith('screen'):
                m.node_tree.nodes['Principled BSDF'].inputs['Specular IOR Level'].default_value=0
    sc.render.filepath=B+'r3/'+('pre-' if PRE else '')+('scr-' if SCR else 'b-')+name+'.png';bpy.ops.render.render(write_still=True);print(name,round(time.time()-t0,1),flush=True)

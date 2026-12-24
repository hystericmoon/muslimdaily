# Bakes the corridor's light: one straight-on picture of every paper sheet and of the floor, per time of day.
# python bake.py <time> <samples>; writes out/<time>-s<0..7>.png and out/<time>-floor.png (display colours).
import sys,os,time as _t
t,smp=sys.argv[1],int(sys.argv[2]); OUT=sys.argv[3]+'/'
here=os.environ.get('SITE3D') or os.path.dirname(os.path.abspath(__file__))
os.environ.setdefault('SCREENS','/x')
sys.argv=['scene.py','none','100',str(smp)]
src=open(here+'/scene.py').read().split("E_=name.split('-')")[0].replace("os.path.dirname(os.path.abspath(__file__))","'"+here+"'")
exec(src)
_ph=ph
def ph(*a): pass
tunnel(t,'')
sc.render.threads=2; sc.render.resolution_percentage=100; sc.render.image_settings.compression=30
c=bpy.data.cameras.new('o');c.type='ORTHO';co=bpy.data.objects.new('o',c);bpy.context.collection.objects.link(co);sc.camera=co;c.clip_start=.01
c.sensor_fit='HORIZONTAL'
def shot(n,loc,rot,w,h,px,clip):
    co.location=loc;co.rotation_euler=rot;c.ortho_scale=w;c.clip_end=clip
    sc.render.resolution_x=px;sc.render.resolution_y=round(px*h/w);sc.render.filepath=OUT+t+'-'+n+'.png';bpy.ops.render.render(write_still=True)
t0=_t.time()
for i in range(8):
    ww=13.4-i*1.18;hh=12.6-i*.98
    # region: x +-X, y from -10 to Y
    X=44 if i==0 else ww+5;Y=34 if i==0 else hh+5
    shot('s%d'%i,(0,(Y-10)/2,4-i*4.2+.35),(0,0,0),2*X,Y+10,512,1.2)
# the floor from just above it: x +-22, z -36..44
shot('floor',(0,-9.45,4),(-math.pi/2,0,0),44,80,384,.5)
print('BAKED',t,round(_t.time()-t0,1))

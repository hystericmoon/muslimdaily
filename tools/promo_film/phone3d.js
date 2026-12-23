// The phone's body as a real 3D model, lit by a studio of soft lights. One WebGL renderer draws each body; the picture is
// copied to that phone's own canvas under the app screen, which stays a page element so its text is sharp.
// The camera is the page's own perspective (2600 px), so body and screen always line up.
import * as T from './lib/three.module.js';
const P=2600,SS=2;
const r=new T.WebGLRenderer({antialias:true,alpha:true,preserveDrawingBuffer:true});r.setPixelRatio(1);r.setClearColor(0,0);
r.toneMapping=T.ACESFilmicToneMapping;r.toneMappingExposure=1.05;
const W=900,H=2010;
const rr=(w,h,q)=>{const s=new T.Shape(),x=-w/2,y=-h/2;s.moveTo(x+q,y);s.lineTo(x+w-q,y);s.absarc(x+w-q,y+q,q,-Math.PI/2,0);s.lineTo(x+w,y+h-q);s.absarc(x+w-q,y+h-q,q,0,Math.PI/2);s.lineTo(x+q,y+h);s.absarc(x+q,y+h-q,q,Math.PI/2,Math.PI);s.lineTo(x,y+q);s.absarc(x+q,y+q,q,Math.PI,1.5*Math.PI);return s};
// rings of a rounded rectangle, inset i at height z: smooth metal edge without extrude seams
const loft=(prof,w,h,rad)=>{const N=26,pos=[],idx=[];let n=0;for(const[i,z]of prof){const a=[],q=Math.max(rad-i,1),ww=w-2*i,hh=h-2*i;for(const[cx,cy,s]of[[ww/2-q,hh/2-q,0],[-ww/2+q,hh/2-q,1],[-ww/2+q,-hh/2+q,2],[ww/2-q,-hh/2+q,3]])for(let k=0;k<=N;k++){const t=Math.PI/2*(s+k/N);a.push(cx+q*Math.cos(t),cy+q*Math.sin(t),z)}n=a.length/3;pos.push(...a)}
 for(let k=0;k<prof.length-1;k++)for(let i=0;i<n;i++){const j=(i+1)%n,a=k*n+i,b=k*n+j,c=(k+1)*n+j,d=(k+1)*n+i;idx.push(a,b,c,a,c,d)}const g=new T.BufferGeometry;g.setAttribute('position',new T.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();return g};
// studio: soft boxes as the only thing the metal reflects
const studio=()=>{const s=new T.Scene,box=(x,y,z,w,h,c,k)=>{const m=new T.Mesh(new T.PlaneGeometry(w,h),new T.MeshBasicMaterial({color:new T.Color(c).multiplyScalar(k),side:T.DoubleSide}));m.position.set(x,y,z);m.lookAt(0,0,0);s.add(m)};
 s.add(new T.Mesh(new T.SphereGeometry(60,32,16),new T.MeshBasicMaterial({color:'#6d7674',side:T.BackSide})));
 box(0,30,16,46,14,'#ffffff',6);box(32,4,6,8,46,'#ffffff',7);box(-32,2,4,9,46,'#eefaf8',6);box(-20,-6,-28,20,44,'#7f8a88',1.1);box(-40,0,-20,10,44,'#1a201f',1);box(20,-6,-28,20,44,'#7f8a88',1.5);box(40,0,-20,10,44,'#1a201f',1);box(0,-34,6,60,16,'#161c1b',1);box(9,8,40,10,36,'#ffffff',1.4);return s};
const pm=new T.PMREMGenerator(r),env=pm.fromScene(studio(),.012).texture;
const metal=new T.MeshStandardMaterial({color:'#a2a8a7',metalness:1,roughness:.24}),black=new T.MeshStandardMaterial({color:'#020303',roughness:.3,metalness:0,envMapIntensity:.3}),line=new T.MeshStandardMaterial({color:'#474d4c',metalness:.2,roughness:.6}),slot=new T.MeshStandardMaterial({color:'#1b1f1e',metalness:.6,roughness:.5});
const scene=new T.Scene;scene.environment=env;const key=new T.DirectionalLight('#fff',1.2);key.position.set(-.4,1,1.1);scene.add(key);
// a slab for a screen of w0 x h0 with corner r0, D deep; keys only on the phone
const make=(w0,h0,r0,D)=>{const body=new T.Group,ph=w0==W,m0=ph?25:20,w=w0+2*m0,h=h0+2*m0,R=r0+m0,b=Math.min(17,D/3),arc=[];for(let i=0;i<=9;i++){const t=Math.PI/2*i/9;arc.push([b*(1-Math.sin(t)),-b*(1-Math.cos(t))])}
 // front edge at z=-3, back edge at z=-D
 const prof=[...arc.map(([i,z])=>[i,-D+3-z-3]),...arc.slice().reverse().map(([i,z])=>[i,z-3])];
 body.add(new T.Mesh(loft(prof,w,h,R),metal));
 const g=[];for(let i=0;i<=8;i++){const t=Math.PI/2*i/8;g.push([14+5*(1-Math.cos(t)),-5+4.5*Math.sin(t)])}body.add(new T.Mesh(loft(g,w,h,R),black));
 const f=new T.Mesh(new T.ShapeGeometry(rr(w-38,h-38,R-19),26),black);f.position.z=-.5;body.add(f);
 const bk=new T.Mesh(new T.ShapeGeometry(rr(w-34,h-34,R-17),26),metal);bk.rotation.y=Math.PI;bk.position.z=-D-3;body.add(bk);
 if(ph){const kn=(y,l)=>{const m=new T.Mesh(new T.CapsuleGeometry(17,l-34,6,16),metal);m.scale.x=.62;m.position.set(w/2+1,y,-D/2-3);body.add(m);const e=new T.Mesh(new T.CapsuleGeometry(21,l-34,6,16),slot);e.scale.x=.12;e.position.set(w/2-.5,y,-D/2-3);body.add(e)};kn(250,170);kn(560,300);
 for(const s of[1,-1])for(const y of[785,-785]){const m=new T.Mesh(new T.BoxGeometry(6,9,D-30),line);m.position.set(s*(w/2-2.7),y,-D/2-3);body.add(m)}
 for(const y of[-1,1]){const m=new T.Mesh(new T.BoxGeometry(9,6,D-30),line);m.position.set(300*y,y*(h/2-2.7),-D/2-3);body.add(m)}
 const u=new T.Mesh(new T.CapsuleGeometry(15,56,6,16),slot);u.rotation.z=Math.PI/2;u.scale.y=1;u.position.set(0,-h/2+13,-D/2-3);body.add(u)}
 body.matrixAutoUpdate=false;body.visible=false;scene.add(body);return body};
const PH=[W,H,92,104],bodies={},get=k=>bodies[k.join()]??=make(...k);
let cam,CW,CH;
window.P3D={init(w,h){CW=w;CH=h;r.setSize(w*SS,h*SS,false);cam=new T.PerspectiveCamera(2*Math.atan(h/2/P)*180/Math.PI,w/h,40,9000);cam.position.z=P;cam.updateMatrixWorld()},
 // same transform as the page: translate3d, rotateX, rotateY, rotateZ, scale (y points down there)
 draw(cv,x,y,z,rx,ry,rz,s,kind=PH){const body=get(kind);body.visible=true;const d=Math.PI/180,M=new T.Matrix4,q=m=>M.multiply(m);q(new T.Matrix4().makeTranslation(x,-y,z));q(new T.Matrix4().makeRotationX(-rx*d));q(new T.Matrix4().makeRotationY(ry*d));q(new T.Matrix4().makeRotationZ(-rz*d));q(new T.Matrix4().makeScale(s,s,s));body.matrix.copy(M);
  r.render(scene,cam);body.visible=false;const c=cv.getContext('2d');c.clearRect(0,0,CW,CH);c.imageSmoothingQuality='high';c.drawImage(r.domElement,0,0,CW,CH)}};
window.P3Dready(1);

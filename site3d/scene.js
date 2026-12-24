// The paper corridor, live. Same coordinates as tools/site3d/scene.py: y is up, the floor is at -9.6,
// the camera looks down -z towards the lit doorway. The page is a row of stops: at the first the phone
// stands in the corridor, at every other it glides up close to the camera, beside that stop's text. All colours are display colours (no tone mapping):
// the light on the paper is baked in Blender (tools/site3d/bake.py) and only cross-fades here.
import * as T from './vendor/three.js';

export const TIMES = ['fajr', 'day', 'maghrib', 'isha'];
const FLOOR = -9.6, DIVE = .62;   // DIVE: the share of the way to the first feature spent going into the phone
const SHEETS = 8;
const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v));
const mix = (a, b, t) => a + (b - a) * t;
const smooth = (t) => t * t * (3 - 2 * t);
const rad = (d) => d * Math.PI / 180;

// What the glass and the metal see around them, per time of day.
const AIR = {
  fajr:    { door: '#ffcba8', key: '#dfe8ff', front: '#6f88b8', deep: '#0a1a3a', floor: '#5a6f9e', body: '#e6f0fb', rim: '#a98f98', shade: '#060d22' },
  day:     { door: '#ffdfb4', key: '#ffffff', front: '#eef6f3', deep: '#0d4a42', floor: '#dcebe6', body: '#ecfbf7', rim: '#e6d8a8', shade: '#0d3a34' },
  maghrib: { door: '#ffd3a0', key: '#ffeade', front: '#f0b3a8', deep: '#3a0a22', floor: '#e39a8c', body: '#fff0ea', rim: '#e2924f', shade: '#3a0a18' },
  isha:    { door: '#ffd8a3', key: '#bcd8ff', front: '#11506e', deep: '#030d18', floor: '#123c54', body: '#dff0f7', rim: '#8f7434', shade: '#010509' },
};

/* ---------- shaders ---------- */

const NOISE = /* glsl */`
float hash(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }`;

const AIR_GLSL = /* glsl */`
uniform vec3 uDoor, uKey, uFront, uDeep, uFloorC, uBody;
uniform vec3 uLamp;          // the key light; follows the pointer a little
// The room as a reflection or a stray refraction sees it.
vec3 air(vec3 d){
  vec3 wall = mix(uFront, uDeep, smoothstep(.15,-.75,d.z));
  vec3 c = mix(uFloorC*.72, wall, smoothstep(-.35,.12,d.y));
  if(d.z<0.){ vec2 p=d.xy/-d.z; c=mix(c,uDoor*1.12,smoothstep(.3,.2,abs(p.x))*smoothstep(.62,.3,abs(p.y+.02))); }
  c += uKey*1.15*smoothstep(.93,.965,dot(d,uLamp));
  c += uKey*.55*smoothstep(.12,.05,abs(d.x-.72))*smoothstep(.75,.3,abs(d.y-.1))*step(0.,d.z);
  return c;
}`;

const PAPER_V = /* glsl */`
varying vec2 vUv; varying vec3 vP;
void main(){ vUv=uv; vec4 w=modelMatrix*vec4(position,1.); vP=w.xyz; gl_Position=projectionMatrix*viewMatrix*w; }`;

const PAPER_F = /* glsl */`
uniform sampler2D uA,uB,uGrain; uniform float uF,uLit,uFace; uniform vec3 uRim; varying vec2 vUv; varying vec3 vP;${NOISE}
void main(){
  vec3 c=mix(texture2D(uA,vUv).rgb,texture2D(uB,vUv).rgb,uF);
  vec2 q=uFace>.5?vP.xz:vP.xy;
  float g=texture2D(uGrain,q*.21).r*.45+texture2D(uGrain,q*.83).r*.55-.5;
  c*=1.+g*.13;
  c*=uLit;
  c+=(hash(gl_FragCoord.xy)-.5)/170.;   // hides the steps in very dark paper
  gl_FragColor=vec4(c,1.);
}`;

// The arch sheets can open wide: they part to let another corridor in (worlds.js).
const SHEET_V = /* glsl */`
uniform float uWide; varying vec2 vUv; varying vec3 vP;
void main(){ vUv=uv; vec3 p=position; p.xy=(p.xy-vec2(0.,-2.))*uWide+vec2(0.,-2.); vec4 w=modelMatrix*vec4(p,1.); vP=w.xyz; gl_Position=projectionMatrix*viewMatrix*w; }`;

const EDGE_F = /* glsl */`
uniform sampler2D uA,uB; uniform float uF,uLit,uZ; uniform vec3 uRim; varying vec2 vUv; varying vec3 vP;
void main(){
  vec3 c=mix(texture2D(uA,vUv).rgb,texture2D(uB,vUv).rgb,uF);
  float k=smoothstep(-.12,.13,vP.z-uZ);          // bright where the paper is cut, soft into its thickness
  gl_FragColor=vec4(mix(c*1.25+uRim*.1,uRim,k*.7)*uLit,1.);
}`;

const SOLID_V = /* glsl */`
varying vec3 vN,vW,vL; varying vec2 vUv;
void main(){ vUv=uv; vL=position; vec4 w=modelMatrix*vec4(position,1.); vW=w.xyz; vN=normalize(mat3(modelMatrix)*normal); gl_Position=projectionMatrix*viewMatrix*w; }`;

// Glass: bend the view ray going in and coming out, land it on the corridor behind,
// and read that point from a picture of the scene without glass.
const GLASS_F = /* glsl */`
uniform sampler2D uScene; uniform mat4 uVP; uniform vec3 uAxis,uCentre; uniform float uBack,uRadius,uSplit;
varying vec3 vN,vW,vL; varying vec2 vUv;${AIR_GLSL}
const float IOR=1.45;
void main(){
  vec3 I=normalize(vW-cameraPosition), N=normalize(vN);
  float nv=clamp(-dot(I,N),0.,1.);
  float F=.04+.96*pow(1.-nv,5.);
  vec3 R=refract(I,N,1./IOR), X, out_; float t;
  if(uRadius>0.){                       // ball
    t=2.*uRadius*max(-dot(R,N),0.); X=vW+R*t;
    vec3 n=normalize(X-uCentre); out_=refract(R,-n,IOR);
  } else {                              // plate: leaves through the flat back
    float h=dot(vW-uCentre,uAxis)+uBack; float down=-dot(R,uAxis);
    t=down>.02?min(h/down,2.6):2.6; X=vW+R*t;
    out_=refract(R,uAxis,IOR);
    if(dot(out_,out_)<.01) out_=reflect(R,uAxis);
  }
  vec3 c=air(out_);
  if(out_.z<-.05){
    float D=(X.z-min(vW.z-15.,-27.))/-out_.z;
    if(out_.y<0.) D=min(D,(${FLOOR.toFixed(1)}-X.y)/out_.y);
    D=max(D,0.);
    vec4 p=uVP*vec4(X+out_*D,1.); vec2 uv=p.xy/p.w*.5+.5;
    vec4 p0=uVP*vec4(vW,1.); vec2 u0=p0.xy/p0.w*.5+.5;
    vec2 e=smoothstep(vec2(-.02),vec2(.03),uv)*smoothstep(vec2(1.02),vec2(.97),uv);
    vec3 s; vec2 k=(uv-u0)*uSplit;
    if(uSplit>0.) s=vec3(texture2D(uScene,uv-k).r,texture2D(uScene,uv).g,texture2D(uScene,uv+k).b);
    else s=texture2D(uScene,uv).rgb;
    c=mix(c,s,e.x*e.y*step(0.,p.w));
  }
  c*=mix(vec3(1.),uBody,clamp(t*.55,.35,1.))*mix(1.,.9,clamp(t*.5,0.,1.));
  vec3 r=air(reflect(I,N));
  c=mix(c,r,F);
  float g=pow(1.-nv,2.2);
  c+=uDoor*g*.34*smoothstep(-.9,.5,N.y+abs(N.x)*.6)+mix(uKey,uFront,.5)*(.022+g*.1);   // light caught in the edge
  gl_FragColor=vec4(c,1.);
}`;

const METAL_F = /* glsl */`
uniform vec3 uTint; uniform float uMirror,uGrey; varying vec3 vN,vW,vL; varying vec2 vUv;${AIR_GLSL}
void main(){
  vec3 I=normalize(vW-cameraPosition), N=normalize(vN);
  float f=pow(1.-clamp(-dot(I,N),0.,1.),5.);
  vec3 r=air(reflect(I,N)), d=air(N);
  vec3 m=mix(r,d,.25); m=mix(m,vec3(dot(m,vec3(.35,.45,.2))),uGrey);
  gl_FragColor=vec4(m*mix(uTint,vec3(1.),f)*uMirror+uTint*.09*uMirror,1.);
}`;

const SCREEN_F = /* glsl */`
uniform sampler2D uA,uB,uPic; uniform vec2 uRes; uniform float uF,uDir,uOpen; varying vec3 vN,vW,vL; varying vec2 vUv;${AIR_GLSL}
void main(){
  float k=mix(uDir>0.?vUv.x:1.-vUv.x,1.-vUv.y,.3), e=uF*1.16-.08;      // the next screen wipes across at a slant
  vec3 c=mix(texture2D(uA,vUv).rgb,texture2D(uB,vUv).rgb,smoothstep(k-.05,k+.05,e));
  c+=uDoor*.1*exp(-pow((e-k)/.045,2.))*step(.001,uF)*step(uF,.999);
  vec3 I=normalize(vW-cameraPosition);
  float f=.02+.98*pow(1.-clamp(-dot(I,normalize(vN)),0.,1.),5.);
  c=mix(c,air(reflect(I,normalize(vN))),f*.7);
  float h=length((vUv-vec2(.5,.9766))*vec2(6.74,15.32));   // the front camera
  c=mix(vec3(.012),c,smoothstep(.165,.185,h));
  if(uOpen>0.){                                            // an arch opens in the screen, onto the masjid behind the glass
    vec2 p=(vUv-vec2(.5,.60))*vec2(1.,2.273); float z=uOpen*2.6, r=1.28*z;
    float d=min(r-length(vec2(abs(p.x)+r-z,max(p.y,0.))),p.y+1.25*z), w=fwidth(d), t=.006+z*.03;
    vec3 in_=texture2D(uPic,gl_FragCoord.xy/uRes).rgb*mix(.7,1.,smoothstep(t,t+z*.25,d));
    c=mix(c*mix(1.,.55,exp(min(d,0.)/(z*.2+.01))),mix(uDoor*1.1,in_,smoothstep(t-w,t+w,d)),smoothstep(0.,w,d));
  }
  gl_FragColor=vec4(c,1.);
}`;

const SHADE_F = /* glsl */`
uniform vec3 uCol; uniform float uPow; varying vec2 vUv;
void main(){ float r=length(vUv-.5)*2.; float a=clamp(1.-r,0.,1.); gl_FragColor=vec4(uCol,a*a*(3.-2.*a)*uPow); }`;

/* ---------- shapes ---------- */

const norm2 = (x, y) => { const l = Math.hypot(x, y) || 1; return [x / l, y / l]; };
const area2 = (p) => p.reduce((s, a, i) => { const b = p[(i + 1) % p.length]; return s + a[0] * b[1] - b[0] * a[1]; }, 0);

// A flat shape with thickness and rounded edges. profile: [inset, z, normal out, normal z] from back to front.
function prism(outer, holes, profile, uvBox) {
  if (area2(outer) < 0) outer.reverse();
  holes.forEach((h) => { if (area2(h) > 0) h.reverse(); });
  const pos = [], nor = [], uv = [], idx = [];
  const put = (x, y, z, n) => { pos.push(x, y, z); nor.push(...n); uv.push(uvBox ? x / uvBox[0] + .5 : 0, uvBox ? y / uvBox[1] + .5 : 0); };
  const rings = [outer, ...holes].map((c) => c.map((p, i) => {
    const a = c[(i + c.length - 1) % c.length], b = c[(i + 1) % c.length];
    const [dx, dy] = norm2(b[0] - a[0], b[1] - a[1]);
    return [p[0], p[1], dy, -dx];
  }));
  for (const ring of rings) {
    const base = pos.length / 3, n = ring.length;
    for (const [ins, z, no, nz] of profile) for (const [x, y, nx, ny] of ring) put(x - nx * ins, y - ny * ins, z, [nx * no, ny * no, nz]);
    for (let k = 0; k < profile.length - 1; k++) for (let i = 0; i < n; i++) {
      const a = base + k * n + i, b = base + k * n + (i + 1) % n;
      idx.push(a, b, b + n, a, b + n, a + n);
    }
  }
  for (const front of [true, false]) {
    const [ins, z] = front ? profile[profile.length - 1] : profile[0];
    const flat = rings.map((r) => r.map(([x, y, nx, ny]) => new T.Vector2(x - nx * ins, y - ny * ins)));
    const base = pos.length / 3;
    flat.flat().forEach((p) => put(p.x, p.y, z, [0, 0, front ? 1 : -1]));
    for (const [a, b, c] of T.ShapeUtils.triangulateShape(flat[0], flat.slice(1))) front ? idx.push(base + a, base + b, base + c) : idx.push(base + a, base + c, base + b);
  }
  return geo(pos, nor, uv, idx);
}
function geo(pos, nor, uv, idx) {
  const g = new T.BufferGeometry();
  g.setAttribute('position', new T.Float32BufferAttribute(pos, 3));
  if (nor) g.setAttribute('normal', new T.Float32BufferAttribute(nor, 3));
  g.setAttribute('uv', new T.Float32BufferAttribute(uv, 2));
  g.setIndex(idx);
  return g;
}
// A rounded edge of radius r on a plate that spans z0..z1.
function rounded(r, z0, z1, n = 7) {
  const p = [];
  for (let i = 0; i <= n; i++) { const a = Math.PI / 2 * i / n; p.push([r * (1 - Math.sin(a)), z0 + r * (1 - Math.cos(a)), Math.sin(a), -Math.cos(a)]); }
  for (let i = n; i >= 0; i--) { const a = Math.PI / 2 * i / n; p.push([r * (1 - Math.sin(a)), z1 - r * (1 - Math.cos(a)), Math.sin(a), Math.cos(a)]); }
  return p;
}
function roundRect(w, h, r, n = 14) {
  const p = [];
  [[w / 2 - r, h / 2 - r], [-w / 2 + r, h / 2 - r], [-w / 2 + r, -h / 2 + r], [w / 2 - r, -h / 2 + r]].forEach(([x, y], s) => {
    for (let i = 0; i <= n; i++) { const a = Math.PI / 2 * (s + i / n); p.push([x + r * Math.cos(a), y + r * Math.sin(a)]); }
  });
  return p;
}
function archLine(w, h, base = -14, n = 40, k = 1.28) {   // two arcs meeting in a point, as in scene.py
  const r = w * k, cx = w - r, sp = h - Math.sqrt(r * r - cx * cx), a1 = Math.acos(-cx / r), p = [[w, base]];
  for (let i = 0; i <= n; i++) p.push([cx + r * Math.cos(a1 * i / n), sp + r * Math.sin(a1 * i / n)]);
  return p.concat(p.slice(0, -1).reverse().map(([x, y]) => [-x, y]));
}
const sheet = (i) => ({ w: 13.4 - i * 1.18, h: 12.6 - i * .98, z: 4 - i * 4.2, X: i ? 18.4 - i * 1.18 : 44, Y: i ? 17.6 - i * .98 : 34 });
// Where a point of sheet i sits in the light atlas (4 x 2 cells, then the floor in the last fifth).
const atlas = (i, x, y) => {
  const { X, Y } = sheet(i), e = 1.5 / 512;
  return [((i % 4) + clamp((x + X) / (2 * X), e, 1 - e)) / 5, 1 - ((i >> 2) + 1 - clamp((y + 10) / (Y + 10), e, 1 - e)) / 2];
};

/* ---------- the scene ---------- */

export async function createScene(canvas, { level, stops, paint, at }) {
  const renderer = new T.WebGLRenderer({ canvas, antialias: true, alpha: false, powerPreference: 'high-performance', stencil: false });
  renderer.outputColorSpace = T.LinearSRGBColorSpace;   // colours pass straight through
  renderer.autoClear = false;                           // a frame can be laid over another
  const world = new T.Scene(), stage = new T.Group(); world.add(stage);
  const camera = new T.PerspectiveCamera(28, 1, 1, 160);
  const loader = new T.TextureLoader();
  const load = async (url, mip) => {
    const t = await loader.loadAsync(url); t.colorSpace = T.NoColorSpace;
    t.generateMipmaps = !!mip; t.minFilter = mip ? T.LinearMipmapLinearFilter : T.LinearFilter;
    if (mip) t.anisotropy = 8;
    return t;
  };

  // shared uniforms
  const C = Object.fromEntries(['uDoor', 'uKey', 'uFront', 'uDeep', 'uFloorC', 'uBody', 'uRim', 'uShade'].map((k) => [k, { value: new T.Vector3() }]));
  const names = { uDoor: 'door', uKey: 'key', uFront: 'front', uDeep: 'deep', uFloorC: 'floor', uBody: 'body', uRim: 'rim', uShade: 'shade' };
  const hex = (h) => new T.Vector3(...[1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16) / 255));
  const airs = TIMES.map((t) => Object.fromEntries(Object.entries(AIR[t]).map(([k, v]) => [k, hex(v)])));
  const lamp = { value: new T.Vector3(-.5, .52, .69).normalize() };
  const airU = { uDoor: C.uDoor, uKey: C.uKey, uFront: C.uFront, uDeep: C.uDeep, uFloorC: C.uFloorC, uBody: C.uBody, uLamp: lamp };
  const light = { uA: { value: null }, uB: { value: null }, uF: { value: 0 } };
  const screenU = { uA: { value: null }, uB: { value: null }, uF: { value: 0 }, uDir: { value: 1 }, uPic: { value: null }, uRes: { value: new T.Vector2(1, 1) }, uOpen: { value: 0 } };
  const grain = { value: grainTexture() };

  /* paper */
  const lits = [], parts = [];
  for (let i = 0; i < SHEETS; i++) {
    const s = sheet(i), hole = archLine(s.w, s.h, -29), lit = { value: 0 }; lits.push(lit);
    const u = { ...light, uGrain: grain, uLit: lit, uFace: { value: 0 }, uRim: C.uRim, uWide: { value: 1 } };
    // front face: fan from the arch line out to the baked rectangle, so the light picture is never stretched
    const pts = [[-s.X, -10], [s.X, -10], [s.X, s.Y], [-s.X, s.Y]].map((p) => new T.Vector2(...p));
    const line = hole.map(([x, y]) => new T.Vector2(x, Math.max(y, -9.99)));
    const pos = [], uv = [], idx = [];
    [...pts, ...line].forEach((p) => { pos.push(p.x, p.y, s.z + .15); uv.push(...atlas(i, p.x, p.y)); });
    T.ShapeUtils.triangulateShape(pts, [line.slice().reverse()]).forEach((t) => {
      idx.push(...t.map((k) => (k < 4 ? k : 4 + (line.length - 1 - (k - 4)))));
    });
    const face = new T.Mesh(geo(pos, null, uv, idx), shader(SHEET_V, PAPER_F, u, T.DoubleSide)); face.frustumCulled = false;
    // the cut edge, which catches the light from the doorway
    const ep = [], eu = [], ei = [];
    line.forEach((p, k) => {
      const inn = 1 - .035 / Math.hypot(p.x, p.y + 4);
      const q = atlas(i, p.x * 1.02, p.y + .1);
      ep.push(p.x, p.y, s.z + .15, p.x * inn, (p.y + 4) * inn - 4, s.z + .11, p.x * inn, (p.y + 4) * inn - 4, s.z - .15);
      eu.push(...q, ...q, ...q);
      if (k) { const a = (k - 1) * 3; ei.push(a, a + 1, a + 4, a, a + 4, a + 3, a + 1, a + 2, a + 5, a + 1, a + 5, a + 4); }
    });
    const edge = new T.Mesh(geo(ep, null, eu, ei), shader(SHEET_V, EDGE_F, { ...u, uZ: { value: s.z } }, T.DoubleSide)); edge.frustumCulled = false;
    stage.add(face, edge); parts.push({ face, edge, wide: u.uWide });
  }
  { // floor, baked from above: x +-22, z -36..44 (then stretched to the sides)
    const pos = [], uv = [], idx = [], xs = [-60, -21.8, 21.8, 60], zs = [-36, 44];
    zs.forEach((z) => xs.forEach((x) => { pos.push(x, FLOOR + .1, z); uv.push((4 + clamp((x + 22) / 44, .004, .996)) / 5, 1 - clamp((z + 36) / 80, .002, .998)); }));
    for (let i = 0; i < 3; i++) idx.push(i, i + 4, i + 5, i, i + 5, i + 1);
    stage.add(new T.Mesh(geo(pos, null, uv, idx), shader(PAPER_V, PAPER_F, { ...light, uGrain: grain, uLit: { value: 1 }, uFace: { value: 1 }, uRim: C.uRim }, T.DoubleSide)));
  }
  // the lit doorway
  const door = new T.Mesh(new T.PlaneGeometry(90, 90), shader(PAPER_V, 'uniform vec3 uDoor; varying vec3 vP; void main(){ gl_FragColor=vec4(uDoor*(1.03-.0045*abs(vP.y)),1.); }', C));
  door.position.set(0, 0, -36); stage.add(door);

  /* shadows on the floor */
  const props = new T.Group(); world.add(props);
  const blob = (w, d, p, col = C.uShade, add) => {
    const m = shader(PAPER_V, SHADE_F, { uCol: col, uPow: { value: p } }); m.transparent = true; m.depthWrite = false; if (add) m.blending = T.AdditiveBlending;
    const o = new T.Mesh(new T.PlaneGeometry(w, d), m); o.rotation.x = -Math.PI / 2; o.position.y = FLOOR + .13; props.add(o); return o;
  };

  /* glass, metal, phone */
  const scenePic = new T.WebGLRenderTarget(4, 4, { samples: 4, generateMipmaps: true, minFilter: T.LinearMipmapLinearFilter });
  scenePic.depthTexture = new T.DepthTexture(4, 4);
  const copy = new T.Scene(), copyEye = new T.PerspectiveCamera();
  { const m = shader('varying vec2 vUv; void main(){ vUv=uv; gl_Position=vec4(position.xy,0.,1.); }', 'uniform sampler2D uPic, uDeepPic; varying vec2 vUv; void main(){ gl_FragColor=vec4(textureLod(uPic,vUv,0.).rgb,1.); gl_FragDepth=texture2D(uDeepPic,vUv).r; }', { uPic: { value: scenePic.texture }, uDeepPic: { value: scenePic.depthTexture } });
    m.depthFunc = T.AlwaysDepth; const q = new T.Mesh(new T.PlaneGeometry(2, 2), m); q.frustumCulled = false; copy.add(q); }
  const otherPic = new T.WebGLRenderTarget(4, 4, { samples: level ? 4 : 0 }); screenU.uPic.value = otherPic.texture;   // the place that is coming
  const vp = { value: new T.Matrix4() }, split = { value: .02 };
  const things = [];
  function thing(o, home, rot, reach) {   // something that leans towards the finger and springs back
    o.rotation.order = 'ZYX'; o.position.set(...home);
    const t = { o, home: new T.Vector3(...home), rot: rot.map(rad), reach, a: [0, 0, 0], v: [0, 0, 0], goal: [0, 0, 0], mats: [], back: 0 };
    things.push(t); props.add(o); return t;
  }
  function glass(g, back, radius) {
    const u = { ...airU, uScene: { value: scenePic.texture }, uVP: vp, uSplit: split, uAxis: { value: new T.Vector3(0, 0, 1) }, uCentre: { value: new T.Vector3() }, uBack: { value: back }, uRadius: { value: radius || 0 } };
    const m = new T.Mesh(g, shader(SOLID_V, GLASS_F, u)); m.material.transparent = true; m.material.depthWrite = true; m.layers.set(1);
    m.onBeforeRender = () => { u.uAxis.value.set(0, 0, 1).transformDirection(m.matrixWorld); u.uCentre.value.setFromMatrixPosition(m.matrixWorld); };
    return m;
  }
  const metal = (g, tint, mirror, grey = 0) => new T.Mesh(g, shader(SOLID_V, METAL_F, { ...airU, uTint: { value: hex(tint) }, uMirror: { value: mirror }, uGrey: { value: grey } }));

  // the mark, from the page's own copy of docs/brand/adwam-mark.svg
  const S = .0165;
  const polys = [...document.querySelectorAll('#mark path')].flatMap((m) => m.getAttribute('d').split('M').slice(1)).map((s) => {
    const n = s.match(/-?\d+\.?\d*/g).map(Number), p = [];
    for (let i = 0; i < n.length; i += 2) p.push([(n[i] - 242) * S, (160 - n[i + 1]) * S]);
    if (Math.hypot(p[0][0] - p[p.length - 1][0], p[0][1] - p[p.length - 1][1]) < .01) p.pop();
    return p;
  }).filter((p) => p.length > 8 && Math.min(...p.map((q) => q[0])) < (150 - 242) * S + 3);
  const line = polys.filter((p) => Math.min(...p.map((q) => q[0])) < 1.2).sort((a, b) => Math.abs(area2(b)) - Math.abs(area2(a)));
  const markG = new T.Group();
  const mark = thing(markG, [-5.6, -6.9, 5.2], [2, 20, 0], 1);
  markG.add(glass(prism(line[0], line.slice(1), rounded(.2, -.55, .55)), .55));
  const goldBall = metal(new T.SphereGeometry(34 * S, 48, 32), '#ffc13a', 1.15, .8); props.add(goldBall);
  const dotHome = new T.Vector3((484 - 32 - 242) * S, (160 - 288) * S, 0);   // its place on the mark's line

  const card1 = thing(glass(prism(roundRect(4.6, 2.9, .7), [], rounded(.2, -.24, .24)), .22), [-6.6, 2.4, 3.4], [4, 24, -6], 1.5);
  const card2 = thing(glass(prism(roundRect(3.4, 3.4, 1.1), [], rounded(.2, -.24, .24)), .22), [8.9, 2.6, 3.6], [-6, -28, 8], 1.5);
  const ball = thing(glass(new T.SphereGeometry(1.25, 64, 48), 0, 1.25), [9.4, -8.25, 5.5], [0, 0, 0], .4);

  const W = 7.14, H = 15.72, phoneG = new T.Group(), pk = 400 / 68 / W;
  const phone = thing(phoneG, [3.1, -2.5, 2], [-3, -17, 1.5], .45);
  const ph = new T.Group(); ph.scale.setScalar(pk); phoneG.add(ph);
  ph.add(metal(prism(roundRect(W, H, 1.12, 18), [], rounded(.13, -.41, .41)), '#aab2b2', .8));
  const bezel = metal(prism(roundRect(W - .17, H - .17, 1.035, 18), [], [[0, .38, 1, 0], [0, .42, .9, .4], [.07, .445, 0, 1]]), '#050506', .22); ph.add(bezel);
  const scr = prism(roundRect(W - .4, H - .4, .92, 18), [], [[0, .44, 1, 0], [0, .4475, 0, 1]], [W - .4, H - .4]);
  ph.add(new T.Mesh(scr, shader(SOLID_V, SCREEN_F, { ...airU, ...screenU })));
  for (const [y, h] of [[1.7, 1.25], [4.1, 2.3]]) { const k = metal(prism(roundRect(.12, h, .055, 5), [], rounded(.05, -.15, .15, 3)), '#aab2b2', .75); k.position.set(W / 2 + .02, y, 0); ph.add(k); }

  // The phone hides much of what stands behind it. In the corridor it is drawn first; before another place its outline
  // goes in at the nearest depth, without colour, so the graphics chip skips every hidden pixel.
  phoneG.traverse((o) => { o.renderOrder = -1; });
  const mask = new T.Scene(), body = ph.children[0], outline = new T.Mesh(body.geometry, shader('void main(){ gl_Position=projectionMatrix*viewMatrix*(modelMatrix*vec4(position,1.)); gl_Position.z=-.9999*gl_Position.w; }', 'void main(){ gl_FragColor=vec4(0.); }', {}));
  outline.material.colorWrite = false; outline.matrixAutoUpdate = false; outline.frustumCulled = false; mask.add(outline);
  const hide = () => { if (!props.visible) return; body.updateWorldMatrix(true, false); outline.matrix.copy(body.matrixWorld); outline.matrixWorldNeedsUpdate = true; renderer.render(mask, camera); };

  const shPhone = blob(9, 6, .5), shMark = blob(8.6, 3.4, .42), shDot = blob(2, 1.7, .55), shBall = blob(4.2, 3, .42);
  const glowMark = blob(5, 2.6, .12, C.uDoor, true), glowBall = blob(1.6, 2.4, .22, C.uDoor, true);

  /* light: Subuh first, the rest behind it */
  const lights = [await load('light/fajr.webp')];

  /* the phone's screens: five canvases, handed to whichever stops are near */
  const SW = level > 1 ? 960 : 640, SH = SW * 2.25, slots = [];
  for (let i = 0; i < 5; i++) {
    const c = document.createElement('canvas'); c.width = SW; c.height = SH;
    const t = new T.CanvasTexture(c); t.colorSpace = T.NoColorSpace; t.generateMipmaps = true; t.minFilter = T.LinearMipmapLinearFilter; t.anisotropy = 8;
    slots.push({ c: c.getContext('2d', { alpha: false }), t, stop: -1 });
  }
  let wipe = null;   // a change of screen at one stop: { stop, from, to, f }
  const slotOf = (k) => slots.find((x) => x.stop === k && x !== wipe?.from);
  const spare = (k) => slots.filter((x) => x !== wipe?.from && x !== wipe?.to).sort((a, b) => (b.stop < 0 ? 99 : Math.abs(b.stop - k)) - (a.stop < 0 ? 99 : Math.abs(a.stop - k)))[0];
  function screen(k, animate) {   // paint stop k's screen as the page has it now
    let x = slotOf(k); const old = x;
    if (!x || animate) { if (animate) wipe = null; x = spare(k); if (x === old) x = slots.find((y) => y !== old); }
    x.ok = paint(x.c, k, SW, SH); x.t.needsUpdate = true;
    if (animate && old && old.ok && x !== old) { old.stop = -1; wipe = { stop: k, from: old, to: x, f: 0 }; }
    x.stop = k; wake();
  }

  /* state */
  const N = stops.length - 1;
  const st = { s: 0, sGoal: 0, us: stops.map(() => 0), ug: stops.map(() => 0), beads: 27, beadsGoal: 27, ring: 0, ringGoal: 1, sun: .24, sunGoal: .24, spin: 0, turn: 0, twist: stops.map(() => 0), twistNow: 0, focus: stops.map(() => ({ y: .5, z: 1 })), fy: .5, fz: 1, box: null, px: 0, py: 0, gx: 0, gy: 0, reveal: 0, w: 1, h: 1, side: true, hold: 0 };
  let dirty = true, last = 0, raf = 0, dead = false, slow = [], lvl = level, onSlow = null;

  function shape() {   // composition for this window
    const { w, h, side } = st, a = w / h;
    const n = side ? 0 : 1;                                     // 1 = tall screen: slimmer arches, closer objects
    st.narrow = n; stage.scale.x = n ? mix(.62, .8, clamp((a - .5) / .4)) : 1; stage.position.x = n ? -1.5 : 0;
    const place = (t, x, y, z) => t.home.set(x, y, z);
    if (n) { place(mark, -3.1, -6.9, 7); place(phone, 2.15, -2.6, 2); place(card1, -4.5, 3.6, 3.4); place(card2, 5.3, 4.6, 4.4); place(ball, 5.7, -8.25, 7.2); }
    else { place(mark, -4.9, -6.9, 5.2); place(phone, 3.1, -2.5, 2); place(card1, -6.6, 2.4, 3.4); place(card2, 8.9, 2.6, 3.6); place(ball, 9.4, -8.25, 5.5); }
    camera.aspect = a;
    // how many scene units fit across at the phone's distance
    const wide = n ? Math.max(8.1, 21.5 * a * .82) : Math.max(17.8, 11.2 * a);
    camera.fov = 2 * Math.atan(wide / 43 / a) * 180 / Math.PI;
    st.unit = w / 2 / wide;
    st.tan = wide / 43 / a;
    camera.updateProjectionMatrix();
  }
  // free: for each stop, the part of the window (px) that its text leaves for the phone
  // open: an upright phone without cards, where each stop starts with the whole phone and then moves in
  function resize(w, h, side, free, open = false) {
    Object.assign(st, { w, h, side, open, free: free.map((f) => ({ ...f })), room: free });
    const dpr = Math.min(devicePixelRatio || 1, [1, 1.35, 2][lvl]);
    renderer.setPixelRatio(dpr); renderer.setSize(w, h, false);
    scenePic.setSize(canvas.width, canvas.height); const o = dpr * [.7, .8, 1][lvl]; otherPic.setSize(Math.round(w * o), Math.round(h * o));   // two places at once are the heaviest moments
    split.value = lvl ? .02 : 0;
    shape(); wake();
  }

  const room = (free) => { st.room = free; wake(); };   // only the room beside the text changed: glide there

  /* the places the corridor leads to; they arrive after the first view (worlds.js) */
  const places = {}, eyes = [0, 1].map(() => new T.PerspectiveCamera(45, 1, .1, 320)), plan = { a: null, b: null, k: 0, dive: 0 }, FAR = { corridor: [0, -4.4, -36], hall: [0, 3.1, -31], gallery: [0, 3.2, -32] };
  let ring = null, dressed = null, door2 = null, bareNow = false, empty = false; const wear = { f: 1, next: null, want: null };
  const placeAt = (k) => (bareNow ? null : k === at.hall ? places.hall : k === at.sun ? places.gallery : k === at.court ? places.court : null) || null;
  async function furnish() {
    const W3 = await import('./worlds.js'); if (dead) return;
    const gold = (g) => metal(g, '#ffc13a', 1.15, .8), pause = () => new Promise((r) => setTimeout(r, 30));
    door2 = W3.gate({ value: otherPic.texture }, C.uDoor); dressed = W3.leaves({ sheets: SHEETS, sheet, stage, grain, uDoor: C.uDoor, FLOOR }); dressed.dress = W3.dress;
    ring = W3.beads(airU, AIR_GLSL); props.add(ring.m); if (wear.want) dressed.set(W3.dress(wear.want[0], wear.want[1]), wear.want[2]);
    for (const k of ['hall', 'gallery', 'court']) { await pause(); if (dead) return; const p = W3[k]({ metal: gold, level }); await renderer.compileAsync(p.s, eyes[0]); if (dead) return; p.name = k; places[k] = p; if (k === 'gallery') p.sun(st.sun); wake(); }
  }
  // Which place is behind the phone, and how far the arch into the next one has opened.
  function route(i, q, shift) {
    const A = placeAt(i), B = placeAt(i + 1); plan.a = A; plan.b = null; plan.k = 0; plan.dive = 0; let ka = 0;
    if (i === 0 && B) { if (q < DIVE) { if (q > .02) { plan.dive = smooth(clamp((q - .04) / (DIVE - .1))); plan.b = B; } } else { plan.a = B; plan.b = null; } }
    else if ((A || B) && A !== B) { ka = clamp((q - .06) / .62); if (ka >= 1) plan.a = B; else if (ka > 0) { plan.k = ka; plan.b = B; } }
    plan.gate = !plan.dive && plan.k > 0; plan.out = ka;
    const see = (p, eye, on, stay, out) => { eye.aspect = st.w / st.h; eye.fov = st.narrow ? 60 : 44; eye.setViewOffset(st.w, st.h, p === places.court ? (st.open ? -st.w * .17 : st.narrow ? shift[0] : 0) : shift[0], shift[1], st.w, st.h); p.cam(eye, { on, stay, out, px: st.px, py: st.py }); eye.updateMatrixWorld(); };
    const came = i ? smooth(clamp((q - .06) / .94)) : smooth(q);
    if (A && plan.a === A) see(A, eyes[0], 1, st.us[i], smooth(ka)); if (B) see(B, eyes[1], came, st.us[i + 1], 0);
    plan.eyeA = plan.a === B ? eyes[1] : eyes[0];
    return [A, B, i === 0 ? (q < DIVE ? 0 : 1) : ka];
  }

  function setTime(u) {
    const i = Math.min(2, Math.floor(u)), f = u - i;
    const have = (arr, k) => arr[k] || arr.filter(Boolean).pop();
    light.uA.value = have(lights, i); light.uB.value = have(lights, i + 1); light.uF.value = f;
    for (const k in names) C[k].value.lerpVectors(airs[i][names[k]], airs[i + 1][names[k]], f);
  }

  const v3 = new T.Vector3(), eye = new T.Vector3(), fwd = new T.Vector3(), tmp = new T.Vector3(), dot = new T.Vector3();
  const NEAR = 11, TALL = H * pk, WIDE = W / H;
  // a point of the window (-1..1), d units in front of the camera
  const inView = (out, x, y, d) => { out.set(x, y, .5).unproject(camera).sub(eye); return out.multiplyScalar(d / out.dot(fwd)).add(eye); };
  // where the phone stands at stop k: beside the text, close enough to read, on the part that matters
  function pose(k, u) {
    const f = st.free[k], n = st.narrow, dir = f.cx < st.w / 2 ? 1 : -1, last = k === N;
    let px = n ? f.w * .9 / WIDE : Math.min(f.w * .74 / WIDE, Math.max(st.h * 1.3, 620));
    if (last) px = n ? f.h * .94 : Math.min(st.h * .8, px);
    if (k === at.beads && ring) px *= mix(1, n ? .74 : .86, st.ring);   // room for the beads around it
    if (n && k === at.sun && places.gallery) px *= .76;                // and for the light
    px *= (last ? 1 : st.fz) * mix(1, last ? 1 : 1.07, u);
    let x = f.cx, y = f.cy + (last ? 0 : (.5 - st.fy) * px);
    if (st.open && last) { px = f.h * .92; x = st.w * .26; }          // the masjid stands beside it
    else if (st.open) {
      const e = smooth(clamp(u * 2)), far = f.h - f.t; px *= .84; y = mix(64 + far / 2, f.cy + (.5 - st.fy) * px + 8, e); px = mix(far * .98, px, e); x = st.w / 2 + (k % 2 ? -1 : 1) * st.w * mix(.1, .045, e);
    }
    return { x: x / st.w * 2 - 1, y: 1 - y / st.h * 2, h: px / st.h, cy: 1 - f.cy / st.h * 2, ry: dir * rad(n ? mix(11, 5, u) : mix(21, 11, u)), rx: rad(-2.5), rz: -dir * rad(n ? 1 : 1.6) };
  }
  function step(dt) {
    let moving = false;
    const ease = (a, b, k) => { const d = b - a; if (Math.abs(d) < 2e-4) return b; moving = true; return a + d * (1 - Math.exp(-dt * k)); };
    st.s = ease(st.s, st.sGoal, 8); st.us.forEach((v, k) => { st.us[k] = ease(v, st.ug[k], 6); }); st.px = ease(st.px, st.gx, 6); st.py = ease(st.py, st.gy, 6);
    if (st.reveal < 1) { st.reveal = Math.min(1, st.reveal + dt / 1.5); moving = true; }
    lits.forEach((l, i) => { l.value = mix(.28, 1, smooth(clamp(st.reveal * 2 - (SHEETS - 1 - i) / SHEETS))); });

    st.free.forEach((f, k) => { const to = st.room[k]; for (const key in to) f[key] = Math.abs(to[key] - f[key]) < .3 ? to[key] : ease(f[key], to[key], 9); });
    const s = clamp(st.s, 0, N), n = st.narrow, i = Math.min(N - 1, Math.floor(s)), q = s - i, at0 = Math.round(s), away = smooth(clamp(s));
    st.fy = ease(st.fy, st.focus[at0].y, 5); st.fz = ease(st.fz, st.focus[at0].z, 5); st.twistNow = ease(st.twistNow, st.twist[at0], 9);
    // the camera walks the whole corridor, through the first arches
    const cz = s < 1 ? mix(45, 36, s) : mix(36, -6, (s - 1) / (N - 1));
    camera.position.set(mix(1.2, .3, away) * (n ? .5 : 1) + st.px * .9 * mix(1, .35, away), .2 + st.py * mix(.5, .2, away), cz);
    camera.lookAt(mix(.2, .1, away) + st.px * .15, -.6, cz - 49);
    const fa = st.free[i], fb = st.free[i + 1], g = smooth(q);
    if (n) camera.setViewOffset(st.w, st.h, 0, st.h / 2 + 1.9 * st.unit - mix(fa.cy, fb.cy, g), st.w, st.h);
    const off = (k) => (k ? (st.free[k].cx - st.w / 2) * .55 : st.w * .165), aside = -mix(off(i), off(i + 1), g); if (!n) camera.setViewOffset(st.w, st.h, aside, 0, st.w, st.h);
    camera.updateMatrixWorld(); eye.copy(camera.position); camera.getWorldDirection(fwd);

    const [plA, plB, here] = route(i, q, n ? [0, (st.h / 2 - mix(fa.cy, fb.cy, g)) * .8] : [aside, 0]);

    /* the phone glides: a step back, a turn and a bank on the way, then in close again */
    const A = pose(Math.max(1, i), i ? st.us[i] : 0), B = pose(i + 1, st.us[i + 1]), bump = Math.sin(Math.PI * q), swing = Math.sign(B.x - A.x) * (Math.abs(B.x - A.x) > .1 ? 1 : 0) || (i % 2 ? 1 : -1);
    const m = (k) => mix(A[k], B[k], g), first = i === 0, dive = first && !!plB, thru = dive ? smooth(clamp((q - DIVE) / (1 - DIVE))) : g;
    const P = first ? B : { x: m('x') + (n ? swing * .42 * bump : 0), y: m('y'), h: m('h') * (1 - .3 * bump), cy: m('cy'), ry: m('ry'), rx: m('rx'), rz: m('rz') };
    const k = P.h * 2 * st.tan * NEAR / TALL, po = phone.o;
    inView(po.position, P.x, P.y + .05 * bump, NEAR);
    let size = k;
    if (first) { po.position.lerpVectors(phone.home, tmp.copy(po.position), g); size = mix(1, k, g); }
    po.scale.setScalar(size);
    phone.rot[0] = first ? mix(rad(-3), P.rx, g) : P.rx; phone.rot[2] = (first ? mix(rad(1.5), P.rz, g) : P.rz) - swing * rad(8) * bump + st.twistNow;
    if (dive && q < DIVE) {   // straight at the glass, until the screen is all there is
      const e = smooth(q / DIVE), full = Math.max(1.42, st.w / st.h / WIDE * 1.2); inView(tmp, 0, 0, NEAR); po.position.lerpVectors(phone.home, tmp, e); v3.copy(phone.home).sub(eye);
      const near0 = NEAR / v3.dot(fwd), s1 = full * 2 * st.tan * NEAR / TALL, d = tmp.copy(po.position).sub(eye).dot(fwd); size = Math.exp(mix(Math.log(near0), Math.log(s1), e)) * d / NEAR; po.scale.setScalar(size);
      phone.rot[0] = mix(rad(-3), 0, e); phone.rot[1] = mix(rad(-17), 0, e); phone.rot[2] = mix(rad(1.5), 0, e);
    } else if (dive) {        // inside, it comes back from the light at the far end
      P.h = Math.exp(mix(Math.log(.035), Math.log(B.h), thru)); P.x = mix(n ? 0 : -aside / st.w * 2, B.x, thru); P.y = mix(n ? B.cy : .02, B.y, thru); P.cy = mix(P.y, B.cy, thru);
      inView(po.position, P.x, P.y, NEAR); po.scale.setScalar(P.h * 2 * st.tan * NEAR / TALL); phone.rot[0] = P.rx; phone.rot[2] = P.rz; phone.rot[1] = P.ry - 2 * Math.PI * (1 - thru);
    } else phone.rot[1] = (first ? mix(rad(-17), P.ry, g) : P.ry) + swing * rad(first ? 26 : 44) * bump;
    if (st.spin > 0) { st.spin = Math.max(0, st.spin - dt / 1.25); moving = true; phone.rot[1] -= 2 * Math.PI * smooth(st.spin); }

    /* the two cards and the gold dot travel with it; the mark and the ball stay behind until the end */
    const hw = P.h * WIDE * st.h / st.w, out = hw + (n ? .22 : .17), lag = smooth(clamp(q * 1.3 - .3)) - g;
    const follow = (t, x, y, d, sc) => {
      inView(tmp, P.x + x + lag * (A.x - B.x) * -.6, P.y * 0 + P.cy + y, d);
      if (dive) { if (q < DIVE) { t.o.position.copy(t.home); t.o.position.x += Math.sign(x) * 5 * q; t.o.scale.setScalar(1); } else { t.o.position.copy(tmp); t.o.scale.setScalar(sc * Math.max(.001, thru)); } }
      else if (first) { t.o.position.lerpVectors(t.home, tmp, g); t.o.scale.setScalar(mix(1, sc, g)); } else { t.o.position.copy(tmp); t.o.scale.setScalar(sc); }
    };
    const cs = .3 * (n ? .62 : 1) * st.tan / .26;
    follow(card1, -out, n ? .3 : .52, 9.7, cs); follow(card2, out, n ? -.22 : -.46, 9.4, cs);
    mark.o.position.copy(mark.home); mark.o.position.x -= 5 * smooth(clamp(s - .6)); mark.o.scale.setScalar(1);
    ball.o.position.copy(ball.home); ball.o.position.x += 4 * smooth(clamp(s - .6));
    const end = smooth(clamp(s - (N - 1)));
    if (s > N - 1) { const sc = st.tan / .26 * (n ? .105 : .26); inView(mark.o.position, P.x - hw - (n ? .27 : .24), P.cy - mix(1.9, n ? .3 : .52, end), 9.6); mark.o.scale.setScalar(sc); }
    mark.o.visible = s > N - 1 || !dressed && cz > mark.home.z + 2 || dive && q < DIVE; ball.o.visible = dive ? q < DIVE : !dressed && cz > ball.home.z + 2;

    for (const t of things) {
      v3.copy(t.o.position).project(camera);
      const dx = st.px - v3.x, dy = st.py - v3.y, near = Math.exp(-(dx * dx + dy * dy) * 1.6);
      const on = st.hold ? 1 : 0;
      t.goal[0] = -clamp(dy, -1, 1) * .34 * t.reach * on * (.35 + near);
      t.goal[1] = clamp(dx, -1, 1) * .5 * t.reach * on * (.35 + near) + (t === phone ? st.turn : 0);
      t.goal[2] = near * .5 * on * t.reach * mix(1, .2, away);
      for (let k = 0; k < 3; k++) {
        const acc = (t.goal[k] - t.a[k]) * 46 - t.v[k] * 6.2;
        t.v[k] += acc * dt; t.a[k] += t.v[k] * dt;
        if (Math.abs(t.v[k]) > 6e-4 || Math.abs(t.goal[k] - t.a[k]) > 6e-4) moving = true;
      }
      if (dive && t === phone) { const calm = q < DIVE ? 1 - smooth(q / DIVE) : thru; t.a[0] *= calm; t.a[1] *= calm; t.a[2] *= calm; }
      t.o.rotation.set(t.rot[0] + t.a[0], t.rot[1] + t.a[1], t.rot[2]);
      t.o.position.z += t.a[2];
    }
    lamp.value.set(-.5 + st.px * .22, .52 + st.py * .18, .69).normalize();

    /* the gold dot: on the mark's line at the start and the end; between them it keeps to the
       phone's edge, off the text, and climbs and sinks like the day */
    markG.updateMatrixWorld(); dot.copy(dotHome).applyMatrix4(markG.matrixWorld);
    const day = Math.PI * clamp((s - .6) / (N - 1.2)), onMark = first || s > N - 1;
    inView(tmp, P.x + (n ? -Math.min(hw + .06, .98) : -Math.sign(P.x) * (hw + .07) * Math.min(1, Math.abs(P.x) * 5)), P.cy + (n ? .36 : .5) * Math.sin(day) * 1.3 - (n ? .1 : .2), 9.2);
    const ds = st.tan / .26 * (n ? .17 : .3), ms = markG.scale.x;
    if (onMark) { const w = dive ? thru : first ? g : 1 - end; goldBall.position.lerpVectors(dot, tmp, w); goldBall.scale.setScalar(mix(ms, ds, w)); if (dive && q >= DIVE) { goldBall.position.copy(tmp); goldBall.scale.setScalar(ds * Math.max(.001, thru)); } } else { goldBall.position.copy(tmp); goldBall.scale.setScalar(ds); }

    const lay = (o, x, z) => { o.position.x = x; o.position.z = z; };
    const mp = mark.o.position, b = ball.o.position, f = phone.o.position;
    lay(shPhone, f.x + .3, f.z - .3); lay(shMark, mp.x + .5, mp.z - .4); lay(shDot, mp.x + 3.6, mp.z - 1.2); lay(shBall, b.x + .3, b.z - .4);
    lay(glowMark, mp.x + .2, mp.z + 1); lay(glowBall, b.x, b.z + 1.3);
    shPhone.material.uniforms.uPow.value = .5 * (1 - away); shDot.material.uniforms.uPow.value = .55 * (1 - away);
    for (const o of [shMark, glowMark]) o.visible = s < N - 1 && mark.o.visible; shBall.visible = glowBall.visible = ball.o.visible;

    /* screens and light */
    if (wipe) { wipe.f = Math.min(1, wipe.f + dt / .55); moving = true; if (wipe.f === 1 || Math.abs(s - wipe.stop) > .3) wipe = null; }
    const any = slotOf(at0) || slots.find((x) => x.stop >= 0) || slots[0];
    if (first && !wipe) { screenU.uB.value = screenU.uA.value = (slotOf(1) || any).t; screenU.uF.value = 0; }   // the opening already shows the next stop's screen
    else if (wipe) { screenU.uA.value = wipe.from.t; screenU.uB.value = wipe.to.t; screenU.uF.value = smooth(wipe.f); screenU.uDir.value = 1; }
    else { screenU.uA.value = (slotOf(i) || any).t; screenU.uB.value = (slotOf(i + 1) || any).t; screenU.uF.value = smooth(clamp((q - .28) / .44)); screenU.uDir.value = -swing; }
    setTime(mix(stops[i], stops[i + 1], smooth(clamp((q - .15) / .7))));
    screenU.uOpen.value = plan.dive; if (plan.dive) screenU.uF.value = 0;

    /* the visitor's colours, the sun, the beads */
    if (dressed) {
      if (wear.f < 1) { wear.f = Math.min(1, wear.f + dt / (wear.next ? .5 : 1.35)); moving = true; if (wear.f === 1 && wear.next) { dressed.set(...wear.next, true); wear.next = null; wear.f = 0; } }
      const come = bareNow ? 0 : clamp((s - at.theme + .85) / .75);
      dressed.show(come, wear.f, (j, w, on) => { parts[j].face.visible = parts[j].edge.visible = on; parts[j].wide.value = w; });
      if (come > 0) { const k = smooth(come), d = dressed.air; C.uFront.value.lerp(d.front, k); C.uDeep.value.lerp(d.deep, k); C.uFloorC.value.lerp(d.floor, k); }
    }
    st.sun = ease(st.sun, st.sunGoal, 5); if (plB === places.gallery || plA === places.gallery) places.gallery?.sun(st.sun);
    for (const [p, k] of [[plA, 1 - here], [plB, here]]) if (p && k > 0) for (const key in p.air) C[key].value.lerp(p.air[key], k);
    if (ring) {
      st.beads = ease(st.beads, st.beadsGoal, 7); st.ring = ease(st.ring, st.ringGoal, 6); const k = smooth(clamp(1.15 - Math.abs(s - at.beads) * 2.3)) * st.ring; ring.m.visible = k > .002;
      if (ring.m.visible) {
        const sc = size * TALL / 2;                       // half the phone's height, in scene units
        inView(tmp, P.x, P.cy - (n ? .34 * st.free[at.beads].h / st.h : .28), NEAR); ring.m.position.copy(tmp); ring.m.rotation.set(rad(n ? 17 : 15), 0, rad(-7)); ring.m.scale.setScalar(sc * (n ? .07 : .078)); ring.set(st.beads, st.beads - 27 - (1 - k) * 9, (n ? 8.6 : 9.4) * mix(1.9, 1, k));
      }
    }
    st.box = [P.x, P.y, hw, P.h];
    return moving;
  }
  const behind = (p, eye) => { if (p) renderer.render(p.s, eye); else { props.visible = false; renderer.render(world, camera); props.visible = !empty; } };
  function draw() {
    vp.value.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse); camera.layers.set(0);
    const { a, b, k } = plan, apart = a || plan.gate;       // the phone stands in front of another place
    if (b || plan.gate) { renderer.setRenderTarget(otherPic); renderer.clear(); behind(b, eyes[1]); }
    let mx = .5, my = .5; if (plan.gate) { const e = a ? eyes[0] : camera; v3.set(...FAR[a ? a.name : 'corridor']); if (!a) v3.x = stage.position.x; v3.project(e); mx = v3.x / 2 + .5; my = v3.y / 2 + .5; }
    renderer.setRenderTarget(scenePic); renderer.clear(); screenU.uRes.value.set(scenePic.width, scenePic.height);
    if (apart) { hide(); behind(a, plan.eyeA); if (plan.gate) door2.draw(renderer, k, mx, my, st.w / st.h); renderer.clearDepth(); stage.visible = false; renderer.render(world, camera); stage.visible = true; }
    else renderer.render(world, camera);
    // everything is drawn once: that picture goes on the page, and the glass, which looks through it, on top
    renderer.setRenderTarget(null); renderer.clear(); renderer.render(copy, copyEye); camera.layers.set(1); renderer.render(world, camera); camera.layers.set(0);
  }
  function frame(now) {
    raf = 0; if (dead) return;
    const gap = now - last, dt = clamp(gap / 1000, .001, .05); last = now;
    let moving = false; for (let k = 0; k < 2; k++) moving = step(dt / 2) || moving;
    draw();
    if (gap < 1000) judge(gap);
    if (moving || dirty) { dirty = false; raf = requestAnimationFrame(frame); }
  }
  // Steps down when frames take too long: sharpness first, then a word to the page, which can show stills.
  // Loading makes any phone stutter, so frames only count once everything has arrived, and one slow stretch is not enough.
  let calmed = false, bad = 0;
  function judge(gap) {
    if (!calmed) return; slow.push(gap); if (slow.length < 40) return;
    const mid = slow.slice(8).sort((a, b) => a - b)[16]; slow = [];
    if (mid > 25 && lvl > 0) { lvl--; resize(st.w, st.h, st.side, st.room, st.open); canvas.dataset.level = lvl; }
    else if (mid > 62 && onSlow) { if (++bad > 1) onSlow(); } else bad = 0;
  }
  function wake() { dirty = true; if (!raf && !dead) { last = performance.now() - 16; raf = requestAnimationFrame(frame); } }

  canvas.dataset.level = lvl;
  const rest = (async () => {
    for (let i = 1; i < 4; i++) { lights[i] = await load(`light/${TIMES[i]}.webp`); renderer.initTexture(lights[i]); }
    wake(); await furnish().catch((e) => console.warn('The corridor alone:', e)); wake(); setTimeout(() => { calmed = true; }, 1500);
  })();

  return {
    resize, room, fits: (w, h) => st.w === w && st.h === h,
    state: () => ({ s: st.s, z: camera.position.z, running: !!raf, place: plan.a?.name || 'corridor', dive: plan.dive, beads: st.beads, sun: st.sun, dressed: wear.want, changing: wear.f < 1, level: lvl, tilt: things.flatMap((t) => t.a.slice(0, 2)), box: st.box }),
    rest, screen,
    // s: which stop, with the way to the next as a fraction; u: how long the page has stayed at it (0..1)
    scroll(s, u) { st.sGoal = clamp(s, 0, N); const k = Math.floor(st.sGoal); st.ug = st.ug.map((_, j) => (j < k ? 1 : j > k ? 0 : clamp(u))); wake(); },
    // the dhikr ring: how many beads are gold; the sun: share of the day; the corridor's own colours and masjid shape
    beads(n, on = true) { st.beadsGoal = n; st.ringGoal = +on; wake(); },
    sun(v) { st.sunGoal = clamp(v); wake(); },
    world(hex, mode, kind, turn) {
      wear.want = [hex, mode, kind]; if (!dressed) return; const d = [dressed.dress(hex, mode), kind];
      if (!turn) dressed.set(...d); else { if (wear.f < 1) wear.next = d; else { dressed.set(...d, true); wear.f = 0; } if (st.spin < .05) st.spin = 1; } wake();
    },
    // the part of the screen to look at (0 top, 1 bottom) and how close; a twist for the compass
    focus(k, y, z) { st.focus[k] = { y, z }; wake(); },
    twist(k, a) { st.twist[k] = a; wake(); },
    turn(a) { st.turn = a; wake(); },
    onPhone(x, y) { const b = st.box; return !!b && Math.abs(x - b[0]) < b[2] && Math.abs(y - b[1]) < b[3]; },
    pointer(x, y, on) { st.gx = x; st.gy = y; st.hold = on; wake(); },
    // a tap or click: the nearest glass takes a small push
    push(x, y) {
      let best, d = .35;
      for (const t of things) { v3.copy(t.o.position).project(camera); const k = Math.hypot((v3.x - x) * camera.aspect, v3.y - y) / Math.max(1, camera.aspect); if (k < d) { d = k; best = t; } }
      if (best) { best.v[1] += (x > v3.x ? 1 : -1) * 5 * best.reach; best.v[0] += 2 * best.reach; }
      wake();
    },
    onSlow(fn) { onSlow = fn; },
    // for the still pictures: jump to a moment and draw it once, with the phone and its glass or without
    snap(s, u = 0, bare = false, f = 1) {   // bare: true the empty paper corridor, 'place' the empty place of that stop; f: how far a change of colour has come
      st.s = st.sGoal = s; if (u != null) st.ug = st.us.map((_, j) => (j < Math.floor(s) ? 1 : j > Math.floor(s) ? 0 : u)); st.us = [...st.ug]; st.reveal = 1; st.sun = st.sunGoal; st.beads = st.beadsGoal; st.ring = st.ringGoal; st.spin = f < 1 ? 1 - f : 0; wear.f = f; empty = !!bare; bareNow = bare === true; st.px = st.py = st.gx = st.gy = 0; wipe = null; const k = Math.round(s);
      st.fy = st.focus[k].y; st.fz = st.focus[k].z; st.twistNow = st.twist[k]; things.forEach((t) => { t.a.fill(0); t.v.fill(0); });
      props.visible = !bare; step(.001); draw();
    },
    destroy() { dead = true; cancelAnimationFrame(raf); renderer.dispose(); },
  };
}

function shader(v, f, uniforms, side = T.FrontSide) {
  return new T.ShaderMaterial({ vertexShader: v, fragmentShader: f, uniforms, side, toneMapped: false });
}
// Paper fibre: a few layers of soft noise, tiled.
function grainTexture() {
  const n = 256, d = new Uint8Array(n * n * 4), acc = new Float32Array(n * n);
  let seed = 7; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  for (const [cells, amp] of [[16, .22], [32, .22], [64, .26], [128, .3]]) {
    const g = Float32Array.from({ length: cells * cells }, rnd), s = cells / n;
    for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
      const fx = x * s, fy = y * s, x0 = Math.floor(fx), y0 = Math.floor(fy), tx = smooth(fx - x0), ty = smooth(fy - y0), x1 = (x0 + 1) % cells, y1 = (y0 + 1) % cells;
      acc[y * n + x] += amp * mix(mix(g[y0 * cells + x0], g[y0 * cells + x1], tx), mix(g[y1 * cells + x0], g[y1 * cells + x1], tx), ty);
    }
  }
  acc.forEach((v, i) => { d[i * 4] = d[i * 4 + 1] = d[i * 4 + 2] = v * 255; d[i * 4 + 3] = 255; });
  const t = new T.DataTexture(d, n, n, T.RGBAFormat); t.wrapS = t.wrapT = T.RepeatWrapping; t.magFilter = T.LinearFilter; t.minFilter = T.LinearMipmapLinearFilter; t.generateMipmaps = true; t.needsUpdate = true; return t;
}

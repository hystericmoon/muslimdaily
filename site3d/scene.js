// The paper corridor, live. Same coordinates as tools/site3d/scene.py: y is up, the floor is at -9.6,
// the camera looks down -z towards the lit doorway. All colours are display colours (no tone mapping):
// the light on the paper is baked in Blender (tools/site3d/bake.py) and only cross-fades here.
import * as T from './vendor/three.js';

export const TIMES = ['fajr', 'day', 'maghrib', 'isha'];
const FLOOR = -9.6;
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
uniform sampler2D uA,uB; uniform float uF; varying vec3 vN,vW,vL; varying vec2 vUv;${AIR_GLSL}
void main(){
  vec3 c=mix(texture2D(uA,vUv).rgb,texture2D(uB,vUv).rgb,uF);
  vec3 I=normalize(vW-cameraPosition);
  float f=.02+.98*pow(1.-clamp(-dot(I,normalize(vN)),0.,1.),5.);
  c=mix(c,air(reflect(I,normalize(vN))),f*.7);
  float h=length((vUv-vec2(.5,.9766))*vec2(6.74,15.32));   // the front camera
  c=mix(vec3(.012),c,smoothstep(.165,.185,h));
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

export async function createScene(canvas, { lang, level, onReady }) {
  const renderer = new T.WebGLRenderer({ canvas, antialias: true, alpha: false, powerPreference: 'high-performance', stencil: false });
  renderer.outputColorSpace = T.LinearSRGBColorSpace;   // colours pass straight through
  renderer.autoClear = true;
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
  const screenU = { uA: { value: null }, uB: { value: null }, uF: { value: 0 } };
  const grain = { value: grainTexture() };

  /* paper */
  const lits = [];
  for (let i = 0; i < SHEETS; i++) {
    const s = sheet(i), hole = archLine(s.w, s.h, -29), lit = { value: 0 }; lits.push(lit);
    const u = { ...light, uGrain: grain, uLit: lit, uFace: { value: 0 }, uRim: C.uRim };
    // front face: fan from the arch line out to the baked rectangle, so the light picture is never stretched
    const pts = [[-s.X, -10], [s.X, -10], [s.X, s.Y], [-s.X, s.Y]].map((p) => new T.Vector2(...p));
    const line = hole.map(([x, y]) => new T.Vector2(x, Math.max(y, -9.99)));
    const pos = [], uv = [], idx = [];
    [...pts, ...line].forEach((p) => { pos.push(p.x, p.y, s.z + .15); uv.push(...atlas(i, p.x, p.y)); });
    T.ShapeUtils.triangulateShape(pts, [line.slice().reverse()]).forEach((t) => {
      idx.push(...t.map((k) => (k < 4 ? k : 4 + (line.length - 1 - (k - 4)))));
    });
    stage.add(new T.Mesh(geo(pos, null, uv, idx), shader(PAPER_V, PAPER_F, u, T.DoubleSide)));
    // the cut edge, which catches the light from the doorway
    const ep = [], eu = [], ei = [];
    line.forEach((p, k) => {
      const inn = 1 - .035 / Math.hypot(p.x, p.y + 4);
      const q = atlas(i, p.x * 1.02, p.y + .1);
      ep.push(p.x, p.y, s.z + .15, p.x * inn, (p.y + 4) * inn - 4, s.z + .11, p.x * inn, (p.y + 4) * inn - 4, s.z - .15);
      eu.push(...q, ...q, ...q);
      if (k) { const a = (k - 1) * 3; ei.push(a, a + 1, a + 4, a, a + 4, a + 3, a + 1, a + 2, a + 5, a + 1, a + 5, a + 4); }
    });
    stage.add(new T.Mesh(geo(ep, null, eu, ei), shader(PAPER_V, EDGE_F, { ...u, uZ: { value: s.z } }, T.DoubleSide)));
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
  const goldBall = metal(new T.SphereGeometry(34 * S, 48, 32), '#ffc13a', 1.15, .8); goldBall.position.set((484 - 32 - 242) * S, (160 - 288) * S, 0); markG.add(goldBall);

  const card1 = thing(glass(prism(roundRect(4.6, 2.9, .7), [], rounded(.2, -.24, .24)), .22), [-6.6, 2.4, 3.4], [4, 24, -6], 1.5);
  const card2 = thing(glass(prism(roundRect(3.4, 3.4, 1.1), [], rounded(.2, -.24, .24)), .22), [8.9, 2.6, 3.6], [-6, -28, 8], 1.5);
  const ball = thing(glass(new T.SphereGeometry(1.25, 64, 48), 0, 1.25), [9.4, -8.25, 5.5], [0, 0, 0], .4);

  const W = 7.14, H = 15.72, phoneG = new T.Group(), pk = 400 / 68 / W;
  const phone = thing(phoneG, [3.1, -2.5, 2], [-3, -17, 1.5], .35);
  const ph = new T.Group(); ph.scale.setScalar(pk); phoneG.add(ph);
  ph.add(metal(prism(roundRect(W, H, 1.12, 18), [], rounded(.13, -.41, .41)), '#aab2b2', .8));
  const bezel = metal(prism(roundRect(W - .17, H - .17, 1.035, 18), [], [[0, .38, 1, 0], [0, .42, .9, .4], [.07, .445, 0, 1]]), '#050506', .22); ph.add(bezel);
  const scr = prism(roundRect(W - .4, H - .4, .92, 18), [], [[0, .44, 1, 0], [0, .4475, 0, 1]], [W - .4, H - .4]);
  ph.add(new T.Mesh(scr, shader(SOLID_V, SCREEN_F, { ...airU, ...screenU })));
  for (const [y, h] of [[1.7, 1.25], [4.1, 2.3]]) { const k = metal(prism(roundRect(.12, h, .055, 5), [], rounded(.05, -.15, .15, 3)), '#aab2b2', .75); k.position.set(W / 2 + .02, y, 0); ph.add(k); }

  const shPhone = blob(9, 6, .5), shMark = blob(8.6, 3.4, .42), shDot = blob(2, 1.7, .55), shBall = blob(4.2, 3, .42);
  const glowMark = blob(5, 2.6, .12, C.uDoor, true), glowBall = blob(1.6, 2.4, .22, C.uDoor, true);

  /* textures: Subuh first, the rest behind it */
  const lights = [], screens = {}; let L = lang;
  const getScreens = async (l) => { screens[l] ||= []; await Promise.all(TIMES.map(async (_, i) => { screens[l][i] ||= await load(`screens/${l}-${i + 1}.webp`, true); })); };
  screens[L] = [];
  [lights[0], screens[L][0]] = await Promise.all([load('light/fajr.webp'), load(`screens/${L}-1.webp`, true)]);

  /* state */
  const st = { p: 0, pGoal: 0, px: 0, py: 0, gx: 0, gy: 0, reveal: 0, w: 1, h: 1, side: true, hold: 0 };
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
    if (!n) camera.setViewOffset(w, h, -Math.round(w * .165), 0, w, h);
    camera.updateProjectionMatrix();
  }
  // mid: on a tall screen, the height (px) the objects should be centred on at each stop, clear of the text
  function resize(w, h, side, mid) {
    Object.assign(st, { w, h, side, mid });
    const dpr = Math.min(devicePixelRatio || 1, [1, 1.35, 2][lvl]);
    renderer.setPixelRatio(dpr); renderer.setSize(w, h, false);
    const k = dpr * [.6, .75, 1][lvl]; scenePic.setSize(Math.round(w * k), Math.round(h * k));
    split.value = lvl ? .02 : 0;
    shape(); wake();
  }

  function setTime(u) {
    const i = Math.min(2, Math.floor(u)), f = u - i;
    const have = (arr, k) => arr[k] || arr.filter(Boolean).pop();
    light.uA.value = have(lights, i); light.uB.value = have(lights, i + 1); light.uF.value = f;
    const s = screens[L];
    screenU.uA.value = have(s, i); screenU.uB.value = have(s, i + 1); screenU.uF.value = smooth(clamp((f - .25) / .5));
    for (const k in names) C[k].value.lerpVectors(airs[i][names[k]], airs[i + 1][names[k]], f);
  }

  const v3 = new T.Vector3();
  function step(dt) {
    let moving = false;
    const ease = (a, b, k) => { const d = b - a; if (Math.abs(d) < 2e-4) return b; moving = true; return a + d * (1 - Math.exp(-dt * k)); };
    st.p = ease(st.p, st.pGoal, 9); st.px = ease(st.px, st.gx, 6); st.py = ease(st.py, st.gy, 6);
    if (st.reveal < 1) { st.reveal = Math.min(1, st.reveal + dt / 1.5); moving = true; }
    lits.forEach((l, i) => { l.value = mix(.28, 1, smooth(clamp(st.reveal * 2 - (SHEETS - 1 - i) / SHEETS))); });

    const p = st.p, n = st.narrow;
    camera.position.set(mix(1.2, .4, p) * (n ? .5 : 1) + st.px * .9, .2 + st.py * .5, mix(45, n ? 22 : 18.5, p));
    camera.lookAt(mix(.2, .1, p) + st.px * .15, -.6, mix(-4, -22, p));
    if (n) {   // rise as the panel of the next stop is taller
      const s = p * 3, i = Math.min(2, Math.floor(s)), mid = mix(st.mid[i], st.mid[i + 1], smooth(clamp(s - i)));
      camera.setViewOffset(st.w, st.h, 0, st.h / 2 + 1.9 * st.unit - mid, st.w, st.h);
    }
    camera.updateMatrixWorld();
    // the phone and the cards walk ahead of you; the mark and the ball stay and are passed
    const ahead = { phone: n ? -15 : -16.5, card1: -9, card2: -11 };
    for (const [t, dz, dx, dy] of [[phone, ahead.phone, n ? -1 : -.6, 0], [card1, ahead.card1, n ? 1.2 : 1.9, .6], [card2, ahead.card2, n ? -1.4 : -2.4, 0], [mark, 0, 0, 0], [ball, 0, 0, 0]]) {
      t.o.position.set(t.home.x + dx * p, t.home.y + dy * p, t.home.z + dz * p);
    }
    for (const t of things) {
      v3.copy(t.o.position).project(camera);
      const dx = st.px - v3.x, dy = st.py - v3.y, near = Math.exp(-(dx * dx + dy * dy) * 1.6);
      const on = st.hold ? 1 : 0;
      t.goal[0] = -clamp(dy, -1, 1) * .34 * t.reach * on * (.35 + near);
      t.goal[1] = clamp(dx, -1, 1) * .5 * t.reach * on * (.35 + near);
      t.goal[2] = near * .5 * on * t.reach;
      for (let k = 0; k < 3; k++) {
        const acc = (t.goal[k] - t.a[k]) * 46 - t.v[k] * 6.2;
        t.v[k] += acc * dt; t.a[k] += t.v[k] * dt;
        if (Math.abs(t.v[k]) > 6e-4 || Math.abs(t.goal[k] - t.a[k]) > 6e-4) moving = true;
      }
      t.o.rotation.set(t.rot[0] + t.a[0], t.rot[1] + t.a[1], t.rot[2]);
      t.o.position.z += t.a[2];
    }
    lamp.value.set(-.5 + st.px * .22, .52 + st.py * .18, .69).normalize();

    const at = (s, x, z) => { s.position.x = x; s.position.z = z; };
    const m = mark.o.position, b = ball.o.position, f = phone.o.position;
    at(shPhone, f.x + .3, f.z - .3); at(shMark, m.x + .5, m.z - .4); at(shDot, m.x + 3.6, m.z - 1.2); at(shBall, b.x + .3, b.z - .4);
    at(glowMark, m.x + .2, m.z + 1); at(glowBall, b.x, b.z + 1.3);

    const s3 = clamp(p) * 3, i = Math.min(2, Math.floor(s3)), q = s3 - i;
    setTime(i + smooth(clamp((q - .18) / .64)));
    return moving;
  }
  function draw() {
    vp.value.multiplyMatrices(camera.projectionMatrix, camera.matrixWorldInverse);
    camera.layers.set(0); renderer.setRenderTarget(scenePic); renderer.render(world, camera);
    camera.layers.enable(1); renderer.setRenderTarget(null); renderer.render(world, camera);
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
  function judge(gap) {
    slow.push(gap); if (slow.length < 40) return;
    const mid = slow.slice(8).sort((a, b) => a - b)[16]; slow = [];
    if (mid > 25 && lvl > 0) { lvl--; resize(st.w, st.h, st.side, st.mid); canvas.dataset.level = lvl; }
    else if (mid > 62 && onSlow) onSlow();
  }
  function wake() { dirty = true; if (!raf && !dead) { last = performance.now() - 16; raf = requestAnimationFrame(frame); } }

  canvas.dataset.level = lvl;
  const rest = (async () => {
    for (let i = 1; i < 4; i++) { lights[i] = await load(`light/${TIMES[i]}.webp`); renderer.initTexture(lights[i]); }
    await getScreens(L); screens[L].forEach((t) => renderer.initTexture(t)); wake();
  })();
  onReady?.();

  return {
    resize,
    state: () => ({ p: st.p, z: camera.position.z, running: !!raf, level: lvl, screen: L, tilt: things.flatMap((t) => t.a.slice(0, 2)) }),
    rest,
    scroll(p) { st.pGoal = clamp(p); wake(); },
    pointer(x, y, on) { st.gx = x; st.gy = y; st.hold = on; wake(); },
    // a tap or click: the nearest glass takes a small push
    push(x, y) {
      let best, d = .35;
      for (const t of things) { v3.copy(t.o.position).project(camera); const k = Math.hypot((v3.x - x) * camera.aspect, v3.y - y) / Math.max(1, camera.aspect); if (k < d) { d = k; best = t; } }
      if (best) { best.v[1] += (x > v3.x ? 1 : -1) * 5 * best.reach; best.v[0] += 2 * best.reach; }
      wake();
    },
    async lang(l) { await getScreens(l); L = l; wake(); },
    onSlow(fn) { onSlow = fn; },
    // for the still pictures: jump to a moment and draw it once
    snap(p) { st.p = st.pGoal = p; st.reveal = 1; st.px = st.py = st.gx = st.gy = 0; things.forEach((t) => { t.a.fill(0); t.v.fill(0); }); step(.001); draw(); },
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

// The places the paper corridor leads to: a masjid of ribbed glass (inside the phone), a gallery where the sun moves,
// a courtyard at night, the corridor in the visitor's own colour and masjid shape, and the ring of 33 beads.
// Everything is drawn from code, in display colours like scene.js. Light and shadow are worked out in the shaders.
import * as T from './vendor/three.js';
const clamp = (v, a = 0, b = 1) => Math.min(b, Math.max(a, v)), mix = (a, b, t) => a + (b - a) * t, smooth = (t) => t * t * (3 - 2 * t), PI = Math.PI;
const rgb = (h) => new T.Vector3(...[1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16) / 255));
const mat = (v, f, uniforms, o = {}) => new T.ShaderMaterial({ vertexShader: v, fragmentShader: f, uniforms, side: T.DoubleSide, toneMapped: false, ...o });

const air = (door, key, front, deep, floor, body) => ({ uDoor: rgb(door), uKey: rgb(key), uFront: rgb(front), uDeep: rgb(deep), uFloorC: rgb(floor), uBody: rgb(body) });   // what glass and metal see there

/* ---------- outlines, one unit half wide, standing on y = 0 ---------- */
const mirror = (half) => half.concat(half.slice(0, -1).reverse().map(([x, y]) => [-x, y]));
const LINE = {
  round() { const p = [[1, 0]]; for (let i = 0; i <= 28; i++) { const a = PI / 2 * i / 28; p.push([Math.cos(a), 1.35 + Math.sin(a)]); } return mirror(p); },
  ogee() { const p = [[1, 0]]; for (let i = 0; i <= 28; i++) { const t = i / 28, m = 1 - t; p.push([m ** 3 + 3 * m * m * t * 1.02 + 3 * m * t * t * .22, 1.3 * m ** 3 + 6.6 * m * m * t + 6.3 * m * t * t + 2.85 * t ** 3]); } return mirror(p); },
  star() { const p = []; for (let i = 0; i <= 8; i++) { const a = -PI / 2 + PI / 8 * i, r = i % 2 ? .98 : 1.28; p.push([Math.max(0, r * Math.cos(a)), 1.28 + r * Math.sin(a)]); } return p.concat(p.slice(1, -1).reverse().map(([x, y]) => [-x, y])); },
};

/* a bag of triangles; uv = rib, height */
class Bag {
  constructor() { this.p = []; this.n = []; this.u = []; this.i = []; }
  strip(rows, uv, nor) {   // rows of the same length, joined
    const b = this.p.length / 3, w = rows[0].length;
    rows.forEach((r, j) => r.forEach((q, k) => { this.p.push(...q); this.u.push(...uv(q, j, k)); this.n.push(...nor(q, j, k)); }));
    for (let j = 0; j < rows.length - 1; j++) for (let k = 0; k < w - 1; k++) { const a = b + j * w + k; this.i.push(a, a + 1, a + w + 1, a, a + w + 1, a + w); }
  }
  arch(kind, x, z, s0, s1, depth, ribs, high) {   // an arch-shaped band with its inner side
    const l = LINE[kind](), at = (s, zz) => l.map(([a, b]) => [x + a * s, b * s, zz]), uv = (q) => [(q[0] - x) * ribs, q[1] / high];
    this.strip([at(s0, z), at(s1, z)], uv, () => [0, 0, 1]);
    this.strip([at(s1, z), at(s1, z - depth)], (q, j) => [j * depth * ribs, q[1] / high], (q) => { const h = Math.hypot(q[0] - x, .4); return [-(q[0] - x) / h, -.4 / h, 0]; });
  }
  turn(prof, x, y, z, ribs, high, base = 0, seg = 48) {   // a turned body: dome, column, tower
    const rows = prof.map(([r, h]) => Array.from({ length: seg + 1 }, (_, k) => { const a = PI * 2 * k / seg; return [x + r * Math.cos(a), y + h, z + r * Math.sin(a)]; }));
    this.strip(rows, (q, j, k) => [k / seg * ribs, base + prof[j][1] / high], (q, j, k) => { const a = PI * 2 * k / seg; return [Math.cos(a), 0, Math.sin(a)]; });
  }
  mesh(m) {
    const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(this.p, 3)); g.setAttribute('normal', new T.Float32BufferAttribute(this.n, 3)); g.setAttribute('uv', new T.Float32BufferAttribute(this.u, 2)); g.setIndex(this.i);
    const o = new T.Mesh(g, m); o.frustumCulled = false; return o;
  }
}

const V = /* glsl */`varying vec3 vW,vN; varying vec2 vUv;
void main(){ vUv=uv; vN=normalize(mat3(modelMatrix)*normal); vec4 w=modelMatrix*vec4(position,1.); vW=w.xyz; gl_Position=projectionMatrix*viewMatrix*w; }`;
const HASH = 'float hash(vec2 p){ p=fract(p*vec2(123.34,456.21)); p+=dot(p,p+45.32); return fract(p.x*p.y); }';
// Ribbed glass with a lamp behind it, low down.
const RIB_F = /* glsl */`uniform vec3 uC,uLamp,uFog; uniform float uGlow,uFar; varying vec3 vW,vN; varying vec2 vUv;
void main(){
  float s=fract(vUv.x), w=fwidth(vUv.x), far=smoothstep(.25,.8,w);
  float b=mix(pow(abs(sin(s*3.14159)),.6),.75,far), line=smoothstep(.1,0.,abs(s-.24))*(1.-far), y=clamp(vUv.y,0.,1.);
  vec3 c=mix(uC*.42,uC*1.15,b)+(uC+.12)*line*.75;
  c+=uLamp*uGlow*pow(1.-y,2.2)*(.25+.7*b);
  float f=pow(1.-abs(dot(normalize(cameraPosition-vW),normalize(vN))),2.); c+=uC*f*.8;
  c=mix(c,uFog,smoothstep(8.,uFar,distance(cameraPosition,vW))*.62);
  gl_FragColor=vec4(min(c,vec3(1.)),1.);
}`;
const rib = (c, lamp, fog, glow, far) => mat(V, RIB_F, { uC: { value: rgb(c) }, uLamp: { value: rgb(lamp) }, uFog: { value: rgb(fog) }, uGlow: { value: glow }, uFar: { value: far } });
const FLAT_F = 'uniform vec3 uC; uniform float uA; void main(){ gl_FragColor=vec4(uC,uA); }';
const flat = (c, a = 1) => mat(V, FLAT_F, { uC: { value: rgb(c) }, uA: { value: a } }, a < 1 ? { transparent: true, depthWrite: false } : {});
const HALO_F = 'uniform vec3 uC; uniform float uA; varying vec2 vUv; void main(){ float r=clamp(1.-length(vUv-.5)*2.,0.,1.); gl_FragColor=vec4(uC,uA*r*r); }';
const halo = (c, a, size, x, y, z) => { const o = new T.Mesh(new T.PlaneGeometry(size, size), mat(V, HALO_F, { uC: { value: rgb(c) }, uA: { value: a } }, { transparent: true, depthWrite: false, blending: T.AdditiveBlending })); o.position.set(x, y, z); return o; };
const door = (kind, s, x, z, m) => { const g = new T.BufferGeometry(), l = LINE[kind](), p = [x, s * .9, z], u = [.5, .5], i = []; l.forEach(([a, b]) => { p.push(x + a * s, b * s, z); u.push(.5, .5); }); for (let k = 1; k <= l.length; k++) i.push(0, k, k === l.length ? 1 : k + 1); g.setAttribute('position', new T.Float32BufferAttribute(p, 3)); g.setAttribute('uv', new T.Float32BufferAttribute(u, 2)); g.setAttribute('normal', new T.Float32BufferAttribute(p.map((_, k) => +(k % 3 === 2)), 3)); g.setIndex(i); return new T.Mesh(g, m); };
// Still water, or a polished floor: the world once more upside down, under a see-through sheet.
function water(scene, things, tint, a, level) {
  if (level) { const up = new T.Group(); things.forEach((o) => { const c = o.clone(); c.renderOrder = -3; up.add(c); }); up.scale.y = -1; scene.add(up); }
  const f = new T.Mesh(new T.PlaneGeometry(200, 200), flat(tint, level ? a : .999)); f.rotation.x = -PI / 2; f.position.y = .003; f.renderOrder = -2; scene.add(f);
  things.forEach((o) => { if (!o.material.transparent) o.renderOrder = -1; });
}

/* ---------- 1: the masjid inside the phone ---------- */
export function hall({ metal, level }) {
  const s = new T.Scene(), bag = new Bag(), cols = new Bag(), n = level ? 9 : 6, gap = level ? 3.4 : 5.1;
  for (let i = 0; i < n; i++) {
    const z = -i * gap, w = 4.7 - i * gap * .045; bag.arch('round', 0, z, w, w - .8, .55, 4.2, 9);
    for (const d of [-1, 1]) cols.turn([[.5, 0], [.5, .25], [.34, .4], [.34, 6.6], [.5, 6.9], [.5, 7.2]], d * 5.7, 0, z - gap / 2, 14, 7.2, 0, 28);
  }
  const c = '#5b61d8', lamp = '#ffbd78', fog = '#8f86e6', set = [bag.mesh(rib(c, lamp, fog, .5, 46)), cols.mesh(rib('#4a50c4', lamp, fog, .45, 46)), door('round', 2.5, 0, -31, flat('#ffe3b4')), halo('#ffc890', .75, 26, 0, 3.4, -29)];
  const back = new T.Mesh(new T.SphereGeometry(90, 24, 16), mat(V, 'varying vec3 vW; void main(){ float y=normalize(vW-vec3(0.,3.,0.)).y; gl_FragColor=vec4(mix(vec3(.30,.31,.74),vec3(.05,.06,.23),smoothstep(0.,.55,abs(y))),1.); }', {}));
  const ball = metal(new T.SphereGeometry(.42, 40, 28)); ball.position.set(1.7, .42, -11);
  set.push(ball); s.add(back, ...set); water(s, set, '#1a1c5c', .62, level); back.renderOrder = -4;
  // in: how far the visitor has come in, 0..1; stay: time spent at the stop; out: towards the light
  return { s, air: air('#ffdca8', '#ffffff', '#8f86e6', '#1a1c5c', '#3a3ea8', '#eceaff'), cam(c, { on, stay, out, px, py }) { c.position.set(px * .7, mix(3.4, 2.7, on) + py * .3, mix(17, 4, on) - 3 * stay - 15 * out); c.lookAt(px * .2, 3.1, c.position.z - 24); } };
}

/* ---------- 2: the gallery where the light moves ---------- */
const STAR = /* glsl */`
float star(vec2 p){ p=abs(p); return min(max(p.x,p.y),(p.x+p.y)*.7071)-.78; }                     // two squares, one turned
float holes(vec2 zy){ if(zy.y<.2||zy.y>8.4) return 1.; vec2 q=vec2(mod(zy.x,2.7)-1.35,mod(zy.y-.35,2.7)-1.35); return star(q); }`;
const ROOM_F = /* glsl */`uniform vec3 uSun,uDir,uAmb,uLow,uSky; uniform float uKind; varying vec3 vW,vN; varying vec2 vUv;${HASH}${STAR}
void main(){
  vec3 N=normalize(vN), I=normalize(vW-cameraPosition);
  if(uKind>.5){                                                     // the lattice itself
    float d=holes(vW.zy), aa=clamp(fwidth(d),.002,.12); vec3 deep=vW+I*(.38/max(-I.x,.08));
    float e=holes(deep.zy); float open=smoothstep(aa,-aa,d), thru=smoothstep(aa*1.5,-aa*1.5,e);
    vec3 wall=mix(uLow,uAmb,smoothstep(0.,8.,vW.y)*.6+.4)*.86; wall+=uSun*.12*smoothstep(.22,0.,d);
    vec3 side=mix(uAmb,uSun,.62)*.95;
    vec3 c=mix(wall,mix(side,uSky,thru),open);
    gl_FragColor=vec4(min(c,vec3(1.)),1.); return;
  }
  float t=(vW.x+5.)/max(uDir.x,.05); vec3 h=vW-uDir*t;               // back along the ray to the lattice
  float soft=.03+t*.014, lit=smoothstep(soft,-soft,holes(h.zy))*step(.02,t);
  float face=clamp(dot(N,-uDir)*sign(dot(N,-I)),0.,1.);
  float corner=smoothstep(0.,2.4,5.-abs(vW.x))*.16+smoothstep(0.,3.,vW.y)*.14+.7;
  vec3 c=mix(uLow,uAmb,clamp(vW.y/8.+.25+N.y*.2,0.,1.))*corner;
  c+=uSun*lit*(.25+.75*face)*.62;
  c+=(hash(gl_FragCoord.xy)-.5)/170.;
  gl_FragColor=vec4(min(c,vec3(1.)),1.);
}`;
const BEAM_V = /* glsl */`uniform vec3 uDir; attribute float aEnd; varying float vE; varying float vZ;
void main(){ vec3 p=position; float l=min(9.8/uDir.x,p.y/max(-uDir.y,.02)); vE=aEnd; p+=uDir*l*aEnd; vec4 v=viewMatrix*vec4(p,1.); vZ=-v.z; gl_Position=projectionMatrix*v; }`;
const BEAM_F = 'uniform vec3 uSun; uniform float uPow; varying float vE,vZ; void main(){ gl_FragColor=vec4(uSun,uPow*(1.-vE)*smoothstep(1.,5.,vZ)); }';
const DAY = [   // share of the day, sun, room, low in the room, sky, strength of the shafts
  [0, '#7f93dd', '#6877b4', '#2c3768', '#a9b8f0', .05], [.07, '#ffb38c', '#a08fb8', '#5b5380', '#ffd0b0', .085], [.25, '#ffdca6', '#8fa79f', '#4d6b63', '#fff0d6', .06], [.5, '#ffefcf', '#9db3aa', '#587a70', '#fffaf0', .045],
  [.75, '#ffce88', '#ad957f', '#6b5548', '#ffe4b8', .065], [.9, '#ff9148', '#b86f62', '#5e2f3e', '#ffb872', .1], [1, '#7ea6ff', '#25425e', '#0b1b2c', '#a8c6ff', .085]].map(([a, ...r]) => [a, ...r.slice(0, 4).map(rgb), r[4]]);
export function gallery({ metal, level }) {
  const s = new T.Scene(), sun = { uSun: { value: new T.Vector3() }, uDir: { value: new T.Vector3(1, -1, 0) }, uAmb: { value: new T.Vector3() }, uLow: { value: new T.Vector3() }, uSky: { value: new T.Vector3() } };
  const room = mat(V, ROOM_F, { ...sun, uKind: { value: 0 } }), lat = mat(V, ROOM_F, { ...sun, uKind: { value: 1 } });
  const wall = (w, h, m, x, y, z, rx, ry) => { const o = new T.Mesh(new T.PlaneGeometry(w, h), m); o.position.set(x, y, z); o.rotation.set(rx, ry, 0); s.add(o); };
  wall(64, 9, lat, -5, 4.5, -8, 0, PI / 2); wall(64, 9, room, 5, 4.5, -8, 0, -PI / 2); wall(10, 64, room, 0, 0, -8, -PI / 2, 0); wall(10, 64, room, 0, 9, -8, PI / 2, 0);
  const bag = new Bag(); for (let i = 0; i < 4; i++) { const z = -10 - i * 5.4, k = 2.72 - i * .05, l = LINE.ogee(), out = l.map(([x, y]) => { const f = Math.max(Math.abs(x) / 1.02, .001), a = y / 2.85; return a > .52 ? [x * 5 / 1.02 * Math.min(1, .2 + a), 9, z] : [Math.sign(x) * 5 * Math.min(1, f + .3), y ? 9 * a / .52 : 0, z]; }); bag.strip([out, l.map(([x, y]) => [x * k, y * k, z])], () => [0, 0], () => [0, 0, 1]); bag.strip([l.map(([x, y]) => [x * k, y * k, z]), l.map(([x, y]) => [x * k, y * k, z - .5])], () => [0, 0], (q) => { const h = Math.hypot(q[0], 1); return [-q[0] / h, -1 / h, 0]; }); }
  s.add(bag.mesh(room)); const sky = mat(V, 'uniform vec3 uSky; void main(){ gl_FragColor=vec4(uSky,1.); }', sun); wall(10, 9, sky, 0, 4.5, -32, 0, 0);
  const p = [], e = [], ix = []; for (let a = -4; a < 5; a++) for (let b = 0; b < 3; b++) { const z0 = a * 2.7 + 1.35 - 5.4, y0 = 1.7 + b * 2.7, base = p.length / 3; for (let k = 0; k <= 16; k++) { const g = PI / 8 * k, r = k % 2 ? .845 : 1.103, z = z0 + r * Math.cos(g), y = y0 + r * Math.sin(g); p.push(-4.98, y, z, -4.98, y, z); e.push(0, 1); if (k) { const q = base + k * 2; ix.push(q - 2, q - 1, q + 1, q - 2, q + 1, q); } } }
  const bg = new T.BufferGeometry(); bg.setAttribute('position', new T.Float32BufferAttribute(p, 3)); bg.setAttribute('aEnd', new T.Float32BufferAttribute(e, 1)); bg.setIndex(ix);
  const beam = { value: .08 }, beams = new T.Mesh(bg, mat(BEAM_V, BEAM_F, { ...sun, uPow: beam }, { transparent: true, depthWrite: false, blending: T.AdditiveBlending })); beams.frustumCulled = false; beams.visible = level > 0; s.add(beams);
  const ball = metal(new T.SphereGeometry(.5, 40, 28)); ball.position.set(-.6, .5, -4.5); s.add(ball);
  return { s, air: { uDoor: sun.uSun.value, uFront: sun.uAmb.value, uDeep: sun.uLow.value, uFloorC: sun.uAmb.value }, sun(v) {
    let i = 0; while (i < DAY.length - 2 && v > DAY[i + 1][0]) i++; const A = DAY[i], B = DAY[i + 1], f = clamp((v - A[0]) / (B[0] - A[0]));
    ['uSun', 'uAmb', 'uLow', 'uSky'].forEach((k, j) => sun[k].value.lerpVectors(A[j + 1], B[j + 1], f)); beam.value = mix(A[5], B[5], f);
    sun.uDir.value.set(1, -(.26 + .62 * Math.sin(PI * clamp(v))), mix(-.85, .85, v)).normalize();
  }, cam(c, { on, stay, out, px, py }) { c.position.set(.5 + px * .5, 3 + py * .3, mix(15, 9, on) - 2 * stay - 9 * out); c.lookAt(-.2 + px * .2, 3.2, c.position.z - 14); } };
}

/* ---------- 3: the courtyard at night ---------- */
const SKY_F = /* glsl */`varying vec3 vW;${HASH}
void main(){ vec3 d=normalize(vW-vec3(0.,3.,9.)); float y=d.y;
  vec3 c=mix(vec3(.86,.62,.45),vec3(.10,.30,.43),smoothstep(-.01,.10,y)); c=mix(c,vec3(.012,.035,.10),smoothstep(.06,.55,y)); c=mix(vec3(.05,.17,.25),c,smoothstep(-.06,.0,y));
  vec2 g=d.xy/max(-d.z,.05)*34., id=floor(g); float h=hash(id); vec2 o=vec2(hash(id+7.1),hash(id+3.7))*.7+.15; float r=length(fract(g)-o);
  c+=step(.86,h)*smoothstep(.10*h,.0,r)*vec3(.8,.9,1.)*smoothstep(.08,.3,y)*(h-.6)*2.2;
  vec2 m=d.xy/max(-d.z,.05)-vec2(.19,.355); float a=length(m), b=length(m-vec2(.024,.012)), w=fwidth(a);
  c+=vec3(1.,.86,.62)*.20*exp(-a*7.); c=mix(c,vec3(1.,.93,.78),smoothstep(.046+w,.046,a)*smoothstep(.039,.039+w,b));
  c+=(hash(gl_FragCoord.xy)-.5)/170.; gl_FragColor=vec4(c,1.); }`;
export function court({ metal, level }) {
  const s = new T.Scene(), g = new Bag(), lit = new Bag(), C = '#2f93a8', LAMP = '#ffb866', set = [], seg = level ? 64 : 40;
  const gold = (r, x, y, z) => { const o = metal(new T.SphereGeometry(r, 24, 16)); o.position.set(x, y, z); set.push(o); };
  const dome = (r, x, y, z, ribs) => { const p = []; for (let i = 0; i <= 26; i++) { const t = i / 26; p.push([Math.max(.001, r * (t < .25 ? 1 + .1 * Math.sin(t * 2 * PI) : 1.1 * Math.max(0, Math.cos((t - .25) / .75 * PI / 2)) ** .8)), t * r * 1.5]); } g.turn(p, x, y, z, ribs, r * 1.5, .22, seg); gold(r * .075, x, y + r * 1.57, z); };
  const tower = (x, z, h) => { g.turn([[.72, 0], [.56, h]], x, 0, z, 16, h, 0, 32); g.turn([[.56, 0], [.98, .22], [.98, .5], [.44, .5]], x, h, z, 16, 1, .5, 32); lit.turn([[.42, 0], [.42, 1.7]], x, h + .5, z, 12, 1.7, .1, 32); dome(.52, x, h + 2.2, z, 14); };
  dome(4.2, 0, 7.4, -24, 34); lit.turn([[4.3, 0], [4.3, 1.7]], 0, 5.8, -24, 34, 1.7, .15, seg); dome(1.9, -7.7, 5.7, -21.5, 20); dome(1.9, 7.7, 5.7, -21.5, 20); tower(-13.2, -21, 13); tower(13.2, -21, 13);
  const glow = flat('#ffbd70');
  for (let i = -5; i <= 5; i++) { const x = i * 2.45 + Math.sign(i) * .8, w = i ? 1.16 : 1.92; g.arch('ogee', x, -17, w, w - (i ? .24 : .34), .6, 5, i ? 3.6 : 5.8); set.push(door('ogee', w - .1, x, -18.6, glow)); }
  g.strip([[[-14.6, 4.1, -17.7], [14.6, 4.1, -17.7]], [[-14.6, 5.6, -17.7], [14.6, 5.6, -17.7]]], (q) => [q[0] * 2.2, .55 + (q[1] - 4) * .2], () => [0, 0, 1]);
  g.strip([[[-14.6, 0, -18.7], [14.6, 0, -18.7]], [[-14.6, 4.3, -18.7], [14.6, 4.3, -18.7]]], (q) => [q[0] * 2.2, .15 + q[1] * .13], () => [0, 0, 1]);
  set.push(g.mesh(rib(C, LAMP, '#123a50', .5, 70)), lit.mesh(rib('#e0a860', LAMP, '#123a50', .9, 90)), halo(LAMP, .42, 34, 0, 3, -16.5), halo('#9fe3ee', .16, 26, 0, 11, -26));
  const sky = new T.Mesh(new T.SphereGeometry(120, 32, 20), mat(V, SKY_F, {})); sky.position.z = 0; sky.renderOrder = -4; s.add(sky, ...set); water(s, set, '#06202f', .56, level);
  return { s, air: air('#ffc07a', '#bcd8ff', '#2f93a8', '#04121f', '#123c50', '#dff0f7'), cam(c, { on, stay, px, py }) { c.position.set(px * .8, mix(2.4, 3.2, on) + 2.4 * stay + py * .3, mix(18, 9.5, on) - 1.5 * stay); c.lookAt(px * .2, mix(3.4, 4.6, on) + 1.6 * stay, -20); } };
}

/* ---------- 4: the corridor in the visitor's colour and masjid shape ---------- */
const LEAF_V = /* glsl */`attribute vec2 aK; uniform float uScale; varying vec2 vK; varying vec3 vP;
void main(){ vK=aK; vec3 p=position; p.xy=(p.xy-vec2(0.,-2.))*uScale+vec2(0.,-2.); vec4 w=modelMatrix*vec4(p,1.); vP=w.xyz; gl_Position=projectionMatrix*viewMatrix*w; }`;
const LEAF_F = /* glsl */`uniform vec3 uFront,uDeep,uDoor; uniform float uI,uStripe; uniform sampler2D uGrain; varying vec2 vK; varying vec3 vP;${HASH}
void main(){                                                       // vK.x: 0 at the opening, 1 a band away, 2 its cut edge; vK.y along the opening
  vec3 c=mix(uFront,uDeep,pow(uI,.85)); float t=clamp(vK.x,0.,1.);
  c*=mix(1.07,.70,smoothstep(.1,1.,t))*mix(.86,1.06,smoothstep(-10.,9.,vP.y));
  c+=uDoor*.10*(1.-t)*(1.-t);
  if(uStripe>.5){ float s=fract(vK.y*17.), a=fwidth(vK.y*17.); float k=smoothstep(.5-a,.5+a,s)*step(.18,vK.y)*step(vK.y,.82)*smoothstep(.98,.94,t); c=mix(c,mix(c*.5,uDeep,.35),k*.8); }
  float g=texture2D(uGrain,vP.xy*.21).r*.45+texture2D(uGrain,vP.xy*.83).r*.55-.5; c*=1.+g*.13;
  if(vK.x>1.5) c=mix(uDoor,uFront,.25+.45*uI);
  c+=(hash(gl_FragCoord.xy)-.5)/170.;
  gl_FragColor=vec4(min(c,vec3(1.)),1.);
}`;
const openings = [   // the app's six masjid shapes: [outline, half width, height, middle]
  () => [['round', 1, 1, 0]], () => [['ogee', 1, 1.04, 0]], () => [['star', .96, 1.02, 0]],
  () => [['round', .62, 1.02, 0], ['round', .3, .62, -1.02], ['round', .3, .62, 1.02]], () => [['round', 1.02, 1, 0]],
  () => [['ogee', .74, .84, 0], ['ogee', .1, 1.06, -1], ['ogee', .1, 1.06, 1]]];
function leafGeo(kind, sh) {
  const p = [], k = [], ix = [], holes = [], b = [[-60, -12], [60, -12], [60, 48], [-60, 48]].map((q) => new T.Vector2(...q)), put = (x, y, z, a, c) => { p.push(x, y, z); k.push(a, c); };
  for (const [name, w, h, x0] of openings[kind]()) {
    const l = LINE[name](), top = Math.max(...l.map((q) => q[1])), hw = Math.max(...l.map((q) => q[0])), W = sh.w * w, H = (sh.h + 9.6) * h, q = l.map(([x, y]) => [x0 * sh.w + x / hw * W, -9.62 + y / top * H]); holes.push(q);
    const cx = x0 * sh.w, cy = -9.6 + H * .45, closed = name === 'star', n = q.length, base = p.length / 3, wide = kind === 4 ? 2.3 : w < .5 ? .5 : 1.7;
    for (let i = 0; i < n; i++) {
      const [x, y] = q[i], a = q[closed ? (i + n - 1) % n : Math.max(0, i - 1)], c = q[closed ? (i + 1) % n : Math.min(n - 1, i + 1)]; let nx = c[1] - a[1], ny = a[0] - c[0]; const d = Math.hypot(nx, ny) || 1; nx /= d; ny /= d; if (nx * (x - cx) + ny * (y - cy) < 0) { nx = -nx; ny = -ny; }
      const f = i / (n - 1), z = sh.z + .16; put(x, y, z + .01, 0, f); put(x + nx * wide, y + ny * wide, z + .01, 1, f); put(x, y, z + .02, 2, f); put(x + nx * .075, y + ny * .075, z + .02, 2, f); put(x, y, z - .16, 2, f);
      if (i || closed) { const A = base + (i ? i - 1 : n - 1) * 5, B = base + i * 5; ix.push(A, A + 1, B + 1, A, B + 1, B, A + 2, A + 3, B + 3, A + 2, B + 3, B + 2, A + 2, B + 2, B + 4, A + 2, B + 4, A + 4); }
    }
  }
  const base = p.length / 3, all = [...b, ...holes.flat().map((q) => new T.Vector2(...q))]; all.forEach((q) => put(q.x, q.y, sh.z + .15, 1, 0));
  T.ShapeUtils.triangulateShape(b, holes.map((h) => h.map((q) => new T.Vector2(...q)))).forEach((t) => ix.push(...t.map((i) => base + i)));
  const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(p, 3)); g.setAttribute('aK', new T.Float32BufferAttribute(k, 2)); g.setIndex(ix); return g;
}
export function dress(hex, mode) {   // paper colours for one of the app's 16 colours
  const c = rgb(hex), w = new T.Vector3(1, 1, 1), k = new T.Vector3(.01, .015, .025), grey = c.length() < .05; if (grey) c.set(.42, .43, .45);
  return mode === 'dark' ? { front: c.clone().lerp(k, .52), deep: c.clone().lerp(k, .9), floor: c.clone().lerp(k, .45) } : { front: c.clone().lerp(w, .26), deep: c.clone().lerp(k, .52), floor: c.clone().lerp(w, .42) };
}
export function leaves({ sheets, sheet, stage, grain, uDoor, FLOOR }) {
  const geos = {}, sets = [0, 1].map(() => { const u = { uFront: { value: new T.Vector3() }, uDeep: { value: new T.Vector3() }, uDoor, uGrain: grain, uStripe: { value: 0 } }; return { u, kind: -1, m: Array.from({ length: sheets }, (_, i) => { const m = new T.Mesh(new T.BufferGeometry(), mat(LEAF_V, LEAF_F, { ...u, uI: { value: i / (sheets - 1) }, uScale: { value: 1 } })); m.visible = false; m.frustumCulled = false; stage.add(m); return m; }) }; });
  const ground = new T.Mesh(new T.PlaneGeometry(120, 80), flat('#ffffff', .5)); ground.rotation.x = -PI / 2; ground.position.set(0, FLOOR + .11, 4); ground.visible = false; stage.add(ground);
  let now = 0;
  const geo = (kind) => (geos[kind] ||= Array.from({ length: sheets }, (_, i) => leafGeo(kind, sheet(i))));
  const put = (s, d, kind) => { s.u.uFront.value.copy(d.front); s.u.uDeep.value.copy(d.deep); s.u.uStripe.value = +(kind === 4); s.floor = d.floor; s.air = d; if (s.kind !== kind) { s.kind = kind; geo(kind).forEach((g, i) => { s.m[i].geometry = g; }); } };
  return {
    set(d, kind, swap) { if (swap) now = 1 - now; put(sets[now], d, kind); },
    get air() { return sets[now].air; },
    // come: 0 the plain corridor, 1 the dressed one; f: 0..1 from the last dress to this one
    show(come, f, plain) {
      const open = (k, i) => smooth(clamp((k * 1.9 - i / sheets * .9) * 1)), wide = (o) => 1 + 2.7 * o * o, last = sets[1 - now], cur = sets[now];
      for (let i = 0; i < sheets; i++) {
        const a = open(come, i), gone = smooth(clamp(a * 1.5)), here = smooth(clamp(a * 1.5 - .5)), b = f < 1 ? open(f, i) : 1, off = smooth(clamp(b * 1.5)), on = smooth(clamp(b * 1.5 - .5));
        plain(i, wide(gone), gone < 1);
        const x = cur.m[i], y = last.m[i]; x.visible = here > 0 && on > 0; x.material.uniforms.uScale.value = wide(1 - Math.min(here, on)); y.visible = f < 1 && here > 0 && off < 1; if (y.visible) y.material.uniforms.uScale.value = wide(Math.max(1 - here, off));
      }
      ground.visible = come > 0; if (come > 0) { ground.material.uniforms.uA.value = .78 * smooth(come); ground.material.uniforms.uC.value.copy(last.floor && f < 1 ? last.floor : cur.floor).lerp(cur.floor, smooth(f)); }
    },
  };
}

/* ---------- 5: the ring of 33 beads ---------- */
const BEAD_V = /* glsl */`attribute float aGold; varying vec3 vN,vW; varying float vG;
void main(){ vG=aGold; mat4 m=modelMatrix*instanceMatrix; vec4 w=m*vec4(position,1.); vW=w.xyz; vN=normalize(mat3(m)*normal); gl_Position=projectionMatrix*viewMatrix*w; }`;
export function beads(air, AIR_GLSL) {
  const f = /* glsl */`varying vec3 vN,vW; varying float vG;${AIR_GLSL}
void main(){ vec3 I=normalize(vW-cameraPosition), N=normalize(vN); float n=clamp(-dot(I,N),0.,1.), f=pow(1.-n,5.); vec3 r=air(reflect(I,N)), d=air(N);
  float l=dot(mix(r,d,.25),vec3(.35,.45,.2)); vec3 gold=vec3(1.,.757,.227), g=l*mix(gold,vec3(1.),f)*1.15+gold*.14;
  vec3 c=mix(uKey,uFront,.35)*(.35+.65*pow(1.-n,1.6))+r*.35; float a=mix(.30+.65*pow(1.-n,1.8),1.,vG);
  gl_FragColor=vec4(mix(c,g,vG),a); }`;
  const g = new T.SphereGeometry(.4, 28, 20), gold = new T.InstancedBufferAttribute(new Float32Array(33), 1); g.setAttribute('aGold', gold);
  const m = new T.InstancedMesh(g, mat(BEAD_V, f, air, { side: T.FrontSide, transparent: true }), 33); m.frustumCulled = false; m.renderOrder = 2; const M = new T.Matrix4();
  return { m, set(n, spin, r) {   // n gold beads (27.4: the 28th is on its way)
    for (let i = 0; i < 33; i++) { const a = PI / 2 + .5 + (32 - i) * PI * 2 / 33 - spin * PI * 2 / 33, k = clamp(n - i), s = 1 + .3 * Math.sin(PI * k) * (k < 1 ? 1 : 0); gold.array[i] = k; M.makeScale(s, s, s).setPosition(Math.cos(a) * r, 0, Math.sin(a) * r); m.setMatrixAt(i, M); }
    gold.needsUpdate = m.instanceMatrix.needsUpdate = true;
  } };
}

/* ---------- walking from one place into the next: an arch that grows ---------- */
export function gate(tex, uRim) {
  const u = { uB: tex, uSize: { value: 0 }, uMid: { value: new T.Vector2(.5, .5) }, uAspect: { value: 1 }, uRim }, s = new T.Scene(), c = new T.Camera();
  const m = new T.Mesh(new T.PlaneGeometry(2, 2), mat('varying vec2 vUv; void main(){ vUv=uv; gl_Position=vec4(position.xy,0.,1.); }', /* glsl */`uniform sampler2D uB; uniform float uSize,uAspect; uniform vec2 uMid; uniform vec3 uRim; varying vec2 vUv;
void main(){ vec2 p=(vUv-uMid)*vec2(uAspect,1.); float r=1.28*uSize; float d=min(r-length(vec2(abs(p.x)+r-uSize,max(p.y,0.))),p.y+1.25*uSize), w=fwidth(d);
  float in_=smoothstep(0.,w,d), t=uSize*.035+.002; vec3 c=texture2D(uB,vUv).rgb*mix(.72,1.,smoothstep(t,t+uSize*.22,d)); c=mix(uRim*1.15,c,smoothstep(t-w,t+w,d));
  float sh=exp(min(d,0.)/(uSize*.16+.01))*.5; gl_FragColor=vec4(c*in_,max(in_,sh)); }`, u, { transparent: true, depthTest: false, depthWrite: false, premultipliedAlpha: true, blending: T.CustomBlending, blendSrc: T.OneFactor, blendDst: T.OneMinusSrcAlphaFactor }));
  m.frustumCulled = false; s.add(m);
  return { draw(r, k, x, y, aspect) { u.uMid.value.set(x, y); u.uAspect.value = aspect; const far = Math.hypot(Math.max(x, 1 - x) * aspect, Math.max(y, 1 - y)); u.uSize.value = .02 * clamp(k * 14) + far * 2.1 * k ** 2.4; r.render(s, c); } };
}

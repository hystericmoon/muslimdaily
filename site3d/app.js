// The page around the scene: language, stills or live 3D, what the phone shows at each stop, the day line,
// and where scroll and pointer go. three.js (scene.js) is only fetched when the live scene will really be shown.
import { paint, ready, fill, steps } from './phone.js';
const root = document.documentElement, $ = (s) => document.querySelector(s), $$ = (s) => [...document.querySelectorAll(s)];
const view = $('#view'), langBtn = $('#lang');
const store = { get(k) { try { return localStorage.getItem(k); } catch { return null; } }, set(k, v) { try { localStorage.setItem(k, v); } catch { /* private mode */ } } };
const calm = matchMedia('(prefers-reduced-motion: reduce)');
const sideMq = matchMedia('(min-width: 768px) and (min-aspect-ratio: 1/1)');
const openMq = matchMedia('(max-width: 767px) and (max-aspect-ratio: 1/1)');
const tallMq = '(max-width: 767px), (max-aspect-ratio: 1/1)';
let lang = 'id', scene = null, starting = false, now = 0;

// Upright phones have no cards (.open): there each stop's texts are repeated on the plain page below the walk.
$$('main > section').slice(1, -1).forEach((x) => {
  const d = document.createElement('div'), t = document.createElement('dt'), h = x.querySelector('h2'); t.dataset.en = h.dataset.en; t.innerHTML = h.innerHTML; d.append(t);
  x.querySelectorAll('.say > p, .panel > p').forEach((p) => { const e = document.createElement('dd'); e.dataset.en = p.dataset.en; e.innerHTML = p.innerHTML; d.append(e); });
  $('#each dl').append(d);
});

// a screen button's label moves into a span, so changing the language leaves its progress ring alone
$$('.opt[data-key]').forEach((b) => {
  const s = document.createElement('span'); s.dataset.en = b.dataset.en; b.removeAttribute('data-en'); s.append(...b.childNodes);
  b.append(s); b.insertAdjacentHTML('beforeend', '<svg class="ring" aria-hidden="true"><rect pathLength="1"/></svg>');
});

/* ---------- language: Indonesian is in the page, English in data-en ---------- */
const texts = $$('[data-en]').map((el) => [el, el.innerHTML, el.dataset.en]);
const labels = $$('[data-en-label]').map((el) => [el, el.getAttribute('aria-label'), el.dataset.enLabel]);
const TITLE = { id: document.title, en: 'Adwam: prayer times, adhkar and daily duas' };
function setLang(l) {
  lang = root.lang = l; const en = l === 'en';
  texts.forEach(([el, a, b]) => { el.innerHTML = en ? b.replace(/&nbsp;/g, '\u00a0') : a; });
  labels.forEach(([el, a, b]) => el.setAttribute('aria-label', en ? b : a));
  document.title = TITLE[l];
  langBtn.textContent = en ? 'ID' : 'EN'; langBtn.lang = en ? 'id' : 'en';
  langBtn.setAttribute('aria-label', en ? 'Ganti ke bahasa Indonesia' : 'Switch to English');
  sayAll(); fit(); size(); onScroll(); news(); caption(now);
  prep(now, true);
}

/* ---------- the stops, and what the phone shows at each ---------- */
const stops = $$('main > section'), panels = $$('.panel'), times = stops.map((x) => +x.dataset.t), LAST = stops.length - 1, heads = panels.map((p) => p.querySelector('h1, h2'));
const near = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const sel = stops.map((x) => { const o = x.querySelector('.opt[data-key]'); return { key: o?.dataset.key || 'salat', i: 0, y: +(o?.dataset.y || .5), z: +(o?.dataset.z || 1) }; });
const at = (id) => stops.findIndex((x) => x.id === id);
const COUNT = at('dzikir'), THEME = at('tema'), SUN = at('widget'), LONG = 25;
sel[0] = sel[1];   // the opening shows the first feature's screen
let colour = 'indigo', mode = 'light', shape = 0;
Object.assign(sel[SUN], { key: 'home', i: 0, y: .28, z: 1.04 });
Object.assign(sel[THEME], { key: 'c-indigo-light', y: .3, z: 1.02 }); Object.assign(sel[LAST], { key: 'c-teal-light' });
const flat = $('#flat'), fc = flat.firstElementChild.getContext('2d', { alpha: false });
const show = (c, k, w, h) => paint(c, w, h, lang, sel[k].key, sel[k].i);
const run = {};
// load the screens of this stop and its neighbours, and hand them over
async function prep(k, all) {
  for (const j of [k, k + 1, k - 1]) {
    if (j < 0 || j > LAST) continue;
    const key = lang + sel[j].key; if (!all && run[j] === key) continue;
    await ready(lang, sel[j].key, sel[j].i); if (key !== lang + sel[j].key) continue;
    run[j] = key; put(j); fill(lang, sel[j].key).then(() => put(j));
  }
  acts[k]?.forEach((a) => ready(lang, a.key, 0));   // scrolling will ask for these next
}
function put(k, animate) {
  if (scene) { if (Math.abs(k - now) < 3) scene.screen(k, animate); scene.focus(k, sel[k].y, sel[k].z); if (k === SUN) scene.sun(sel[k].i / LONG); if (k === COUNT) scene.beads(27 + tally, sel[k].key === 'count'); if (sel[k].key === 'qibla') scene.twist(k, -(37 - sel[k].i) / 37 * .22); else scene.twist(k, 0); }
  if (k === now) { show(fc, k, 960, 2160); flat.style.setProperty('--y', sel[k].y); }
}
let ticket = 0;
async function choose(k, to) {   // another screen at the same stop
  const mine = ++ticket; Object.assign(sel[k], to); if (k === now) setStill();
  await ready(lang, sel[k].key, sel[k].i); if (mine !== ticket) return;
  run[k] = lang + sel[k].key; put(k, true); fill(lang, sel[k].key).then(() => put(k)); play(k);
}
// "Listen" where scrolling cannot play a stop (very large text): the highlight runs through the phrases once
let playing = 0;
function play(k) {
  clearInterval(playing); if (sel[k].key !== 'listen' || calm.matches || !root.classList.contains('tall')) return;
  sel[k].i = 0; playing = setInterval(() => { if (k !== now || sel[k].key !== 'listen' || sel[k].i >= steps(lang, 'listen') - 1) { clearInterval(playing); return; } sel[k].i++; put(k); }, 950);
}
function pressed(btn) { btn.parentElement.querySelectorAll('button').forEach((b) => b.setAttribute('aria-pressed', b === btn)); }
stops.forEach((x, k) => {
  x.querySelectorAll('.opt[data-key]').forEach((b, a) => b.addEventListener('click', () => {
    quiet(k, false); const y = placeOf(k, a); held[k] = false;
    if (y == null) pick(k, a); else { scrollTo({ top: y, behavior: 'instant' }); onScroll(); }
  }));
  x.querySelectorAll('input[type=range]').forEach((r) => r.addEventListener('input', () => { held[k] = true; sel[k].i = +r.value; say(r); put(k); caption(k); }));
});

/* ---------- scrolling plays each stop: it presses the buttons and moves the sliders, one after the other ---------- */
// n: how many steps the act has inside it; len: how long it lasts, in window heights.
const LOOKS = [['indigo', 'light', 0], ['green', 'light', 1], ['burgundy', 'dark', 5], ['teal', 'light', 2]];
const acts = stops.map((x, k) => {
  if (k === THEME) return LOOKS.map((look) => ({ look, key: `c-${look[0]}-${look[1]}`, n: 0, len: .5 }));
  if (k === SUN) return [{ key: 'home', ctl: x.querySelector('input'), n: LONG, len: 1.3 }];
  const o = [...x.querySelectorAll('.opt[data-key]')]; if (!o.length) return null;
  return o.map((b) => { const key = b.dataset.key, ctl = x.querySelector(`[data-ctl="${key}"] input`), n = ctl ? +ctl.max : key === 'count' ? 6 : key === 'listen' ? 4 : 0; return { b, key, ctl, n, len: n ? .8 : .5 }; });
});
const long = acts.map((a) => (a ? a.reduce((s, x) => s + x.len, 0) : 0)), WIDE = .55;   // WIDE: on an upright phone a stop first shows the whole phone
const on = stops.map(() => 0), held = stops.map(() => false);     // the act each stop is in; held: the visitor moved something, so scrolling leaves it alone
const lead = (k) => (root.classList.contains('open') ? WIDE / (WIDE + long[k]) : 0);
const caps = panels.map((p, k) => { if (!acts[k]) return null; const c = document.createElement('span'); c.className = 'cap'; c.setAttribute('aria-hidden', 'true'); p.append(c); return c; });
// What scrolling changes is not read out; what the visitor changes is.
const quiet = (k, q) => stops[k].querySelectorAll('[aria-live]').forEach((x) => x.setAttribute('aria-live', q ? 'off' : 'polite'));
function caption(k) {
  const c = caps[k]; if (!c) return; const a = acts[k][on[k]];
  c.textContent = k === THEME ? $('#cname').textContent : a.key === 'count' ? $('#tally').textContent : a.key === 'home' ? a.ctl.getAttribute('aria-valuetext') : a.b.textContent;
}
function pick(k, a, i) {
  const x = stops[k], t = acts[k][a]; on[k] = a;
  if (t.look) { [colour, mode, shape] = t.look; pressed($(`.sw[data-c="${colour}"]`)); pressed($(`[data-mode="${mode}"]`)); pressed($$('.shape')[shape]); wear(); return; }
  if (t.b) pressed(t.b);
  x.querySelectorAll('[data-for]').forEach((p) => p.classList.toggle('off', p.dataset.for !== t.key));
  x.querySelectorAll('[data-ctl]').forEach((c) => c.classList.toggle('on', c.dataset.ctl === t.key));
  if (i != null) step(k, t, i);
  choose(k, { key: t.key, i: t.ctl ? +t.ctl.value : t.key === 'count' ? tally : i || 0, y: t.b ? +t.b.dataset.y : sel[k].y, z: t.b ? +t.b.dataset.z : sel[k].z }); caption(k);
}
function step(k, t, i) { if (t.ctl) { t.ctl.value = i; say(t.ctl); } else if (t.key === 'count') { tally = i; sayTally(); } }
// where to scroll to for an act; null when the page flows without holding its stops
function placeOf(k, a) {
  if (root.classList.contains('tall')) return null;
  const w = lead(k), before = acts[k].slice(0, a).reduce((s, x) => s + x.len, 0) + acts[k][a].len * .06;
  return Math.ceil(tops[k] + holds[k] * (w + (1 - w) * before / long[k]));
}
function drive(k, u) {
  const list = acts[k]; if (!list || root.classList.contains('tall') || held[k] === 'kept') return;
  const w = lead(k); let t = near((u - w) / (1 - w), 0, 1) * long[k], a = 0; while (a < list.length - 1 && t >= list[a].len) t -= list[a++].len;
  const x = list[a], f = near(t / x.len, 0, 1), i = Math.round(x.n * near((f - .1) / .75, 0, 1));
  if (a !== on[k]) { held[k] = false; pick(k, a, i); } else if (x.n && !held[k] && i !== sel[k].i) { step(k, x, i); sel[k].i = i; put(k); caption(k); }
  x.b?.style.setProperty('--f', f);
}
const pad = (n) => String(n).padStart(2, '0');
function say(r) {   // what the slider means, in words
  const v = +r.value, en = lang === 'en', key = r.closest('.ctl').dataset.ctl, m = 310 + 34 * v, deg = 74 - 2 * v;
  r.setAttribute('aria-valuetext', key === 'home' ? pad(m / 60 | 0) + (en ? ':' : '.') + pad(m % 60)
    : key === 'recall' ? [30, 60, 100][v] + '%' : !deg ? (en ? 'Facing the qibla' : 'Menghadap kiblat') : en ? `Turn ${deg}° right` : `Putar ${deg}° ke kanan`);
  r.style.setProperty('--v', v / r.max);
}
let tally = 0;
const sayTally = () => { $('#tally').textContent = lang === 'en' ? `${27 + tally} of 33` : `${27 + tally} dari 33`; };
function count() { tally = tally === 6 ? 0 : tally + 1; sel[COUNT].i = tally; held[COUNT] = true; quiet(COUNT, false); sayTally(); put(COUNT); caption(COUNT); }
$('#tap').addEventListener('click', count);
const dress = () => { $('#cname').textContent = $('.sw[aria-pressed="true"]').getAttribute('aria-label') + ' · ' + $('.shape[aria-pressed="true"]').getAttribute('aria-label'); };
const hue = () => getComputedStyle($(`.sw[data-c="${colour}"]`)).getPropertyValue('--c').trim();
const wear = () => { dress(); scene?.world(hue(), mode, shape, true); choose(THEME, { key: `c-${colour}-${mode}`, i: shape }); caption(THEME); };
// a look the visitor chose stays: scrolling no longer changes the colours
const mine = () => { held[THEME] = 'kept'; quiet(THEME, false); wear(); };
$$('.shape').forEach((b, i) => b.addEventListener('click', () => { pressed(b); shape = i; mine(); }));
$$('.sw').forEach((b) => b.addEventListener('click', () => { pressed(b); colour = b.dataset.c; mine(); }));
$$('[data-mode]').forEach((b) => b.addEventListener('click', () => { pressed(b); mode = b.dataset.mode; mine(); }));
function sayAll() { $$('input[type=range]').forEach(say); sayTally(); dress(); caps.forEach((_, k) => caption(k)); }

/* ---------- stills: the hero as one picture; at the other stops the empty corridor with a flat phone ---------- */
const pics = {};
function still(name) {
  if (!pics[name]) {
    let p = name === 'id' ? $('.still') : null;
    if (!p) {
      p = document.createElement('picture'); p.className = 'still';
      const x = document.createElement('source'), im = document.createElement('img');
      x.media = tallMq; x.srcset = `still/p-${name}.webp`; im.alt = ''; im.src = `still/l-${name}.webp`;
      p.append(x, im); view.insertBefore(p, $('#gl'));
    }
    pics[name] = p;
  }
  return pics[name];
}
const PLACE = { 1: 'hall', [SUN]: 'gallery', [LAST]: 'court' };
const stillName = () => (now ? 'bg-' + (PLACE[now] || times[now]) : lang);
async function setStill() {
  if (scene) return;
  const name = stillName(), p = still(name); flat.classList.toggle('on', now > 0);
  try { await p.querySelector('img').decode(); } catch { /* shown when it arrives */ }
  if (name !== stillName()) return;
  Object.values(pics).forEach((q) => q.classList.toggle('on', q === p));
}

/* ---------- live or still? ---------- */
const canLive = (() => {
  try { const c = document.createElement('canvas'), g = c.getContext('webgl2', { failIfMajorPerformanceCaveat: !window.ADWAM_TEST }); if (!g) return false; g.getExtension('WEBGL_lose_context')?.loseContext(); return true; } catch { return false; }
})();
const weak = () => navigator.connection?.saveData || (navigator.deviceMemory && navigator.deviceMemory <= 2) || (navigator.hardwareConcurrency && navigator.hardwareConcurrency <= 2);
const wantLive = () => canLive && !calm.matches && !weak();
function showLive(on) {
  root.classList.toggle('live', on);
  if (!on) { root.classList.remove('sharp'); setStill(); }
}
async function start() {
  if (scene || starting) return; starting = true;
  try {
    const { createScene } = await import('./scene.js');
    const old = $('#gl'), c = old.cloneNode(); old.replaceWith(c);          // a fresh canvas after an earlier stop
    const phone = matchMedia('(pointer: coarse)').matches, cores = navigator.hardwareConcurrency || 4;
    const level = window.ADWAM_LEVEL ?? (phone && cores <= 6 ? 1 : 2);
    const s = await createScene(c, { level, stops: times, paint: (ctx, k, w, h) => show(ctx, k, w, h), at: { hall: 1, beads: COUNT, sun: SUN, theme: THEME, court: LAST } });
    if (!wantLive()) { s.destroy(); return; }
    scene = s; s.world(hue(), mode, shape); put(SUN); put(COUNT); size(); onScroll(); await ready(lang, sel[now].key, sel[now].i); put(now); prep(now, true); s.rest.then(() => stops.forEach((_, k) => s.focus(k, sel[k].y, sel[k].z)));
    c.addEventListener('webglcontextlost', (e) => { e.preventDefault(); stop(); });
    if (!window.ADWAM_TEST) scene.onSlow(() => { stop(); });               // too slow even at the lowest level
    root.classList.toggle('sharp', level === 2);
    requestAnimationFrame(() => requestAnimationFrame(() => showLive(true)));
    window.ADWAM = scene;
  } catch (e) { console.warn('3D off:', e); showLive(false); }
  finally { starting = false; }
}
function stop() { if (scene) { scene.destroy(); scene = null; } showLive(false); put(now); }
calm.addEventListener('change', () => { wantLive() ? start() : stop(); });

/* ---------- size, scroll, pointer ---------- */
const links = $$('#day a'), bar = $('#day');
let W = 0, H = 0, tops = [], holds = [];
function size() {
  const same = W === view.clientWidth && H === view.clientHeight;
  W = view.clientWidth; H = view.clientHeight; const ih = innerHeight, side = sideMq.matches;
  // the part of the window that each stop's text leaves for the phone
  const open = root.classList.contains('open');
  const free = panels.map((p, k) => {
    const h = p.offsetHeight, w = p.offsetWidth;
    if (!side) { const f = Math.max(150, ih - h - 72 - 64); return { cx: W / 2, cy: 64 + f / 2, w: W, h: f, t: open && acts[k] ? heads[k].offsetHeight : 0 }; }
    const x0 = k % 2 ? 0 : w + 32, fw = W - w - 32; return { cx: x0 + fw / 2, cy: ih / 2, w: fw, h: ih };
  });
  free.forEach((f, k) => { stops[k].style.setProperty('--cx', f.cx + 'px'); });
  const f = free[now]; flat.style.cssText += `;--cx:${f.cx}px;--cy:${f.cy}px;--fw:${f.w}px`;
  view.free = free; tops = stops.map((x) => x.offsetTop); holds = stops.map((x) => Math.max(1, x.offsetHeight - ih)); holds[0] = Math.min(holds[0], ih * .22);   // the rest of the opening is the way into the phone
  if (same && scene?.fits(W, H)) scene.room(free); else scene?.resize(W, H, side, free, open);
}
// With very large text a panel can be taller than the window: then the page flows normally.
function fit() {
  const play = () => stops.forEach((x, k) => { x.classList.toggle('plays', !!acts[k]); if (acts[k]) x.style.setProperty('--n', long[k] + (root.classList.contains('open') ? WIDE : 0)); });
  root.classList.remove('tall'); root.classList.toggle('open', openMq.matches); play();
  if (openMq.matches && panels.some((p, k) => p.offsetHeight + (acts[k] ? heads[k].offsetHeight : 0) > innerHeight * .62)) { root.classList.remove('open'); play(); }
  root.classList.toggle('tall', panels.some((p) => p.offsetHeight > innerHeight - 136));
}
let where = 0;
function onScroll() {
  const y = scrollY, vh = innerHeight; let k = 0; while (k < LAST && y >= tops[k + 1]) k++;
  const u = Math.min(1, (y - tops[k]) / holds[k]), q = k < LAST ? near((y - tops[k] - holds[k]) / Math.max(1, tops[k + 1] - tops[k] - holds[k]), 0, 1) : 0;
  const open = root.classList.contains('open'), w = acts[k] ? lead(k) : 0;
  where = k + q; scene?.scroll(where, open && acts[k] ? (u < w ? u / w / 2 : .5 + (u - w) / (1 - w) / 2) : u);   // open: the first half is the way in to the phone
  // text steps aside while the phone glides
  panels.forEach((p, j) => { const d = where - j; p.style.opacity = root.classList.contains('tall') || d === 0 ? '' : near(d > 0 ? 1 - d * 2.6 : 1 + (d + .04) * 2.6, 0, 1); });
  const first = [0, 1, 2, 3].map((t) => times.indexOf(t)); let a = 1;
  for (let t = 0; t < 3; t++) if (where < first[t + 1]) { a = (t + (where - first[t]) / (first[t + 1] - first[t])) / 3; break; }
  bar.style.setProperty('--at', a); root.classList.toggle('past', y > tops[LAST] + vh * .3);
  const i = Math.round(where);
  if (i !== now) {
    now = i; const t = times[i]; root.dataset.time = t; root.dataset.stop = i;
    links.forEach((x, j) => (j === t ? x.setAttribute('aria-current', 'true') : x.removeAttribute('aria-current')));
    const f = view.free[i]; flat.style.cssText += `;--cx:${f.cx}px;--cy:${f.cy}px;--fw:${f.w}px`;
    held.forEach((h, j) => { if (h === true && j !== i) held[j] = false; }); quiet(i, true);
    prep(i); put(i); setStill(); play(i);
  }
  drive(i, i === k ? u : 0);
  // without cards: the title leaves as the camera moves in, and the shade behind the text follows the text
  heads.forEach((h, j) => { h.style.opacity = open && acts[j] ? near(1.5 - (j < k ? 1 : j > k ? 0 : u / (w || 1)) * 3.5, 0, 1) : ''; });
  if (open) root.style.setProperty('--th', (panels[i].offsetHeight + view.free[i].t * heads[i].style.opacity) * (panels[i].style.opacity || 1) + 'px');
}
addEventListener('scroll', onScroll, { passive: true });
let sized; const again = () => { fit(); size(); onScroll(); };
let seen = innerHeight, seenW = innerWidth;
addEventListener('resize', () => {
  // an address bar came or went: the text glides to its new place instead of jumping
  const by = innerHeight - seen, bar = innerWidth === seenW && Math.abs(by) < 160; seen = innerHeight; seenW = innerWidth;
  if (by && bar && !sideMq.matches && !calm.matches && !root.classList.contains('tall')) panels[now].animate([{ translate: `0 ${-by}px` }, { translate: '0 0' }], { duration: 220, easing: 'cubic-bezier(.2, .8, .2, 1)' });
  clearTimeout(sized); sized = setTimeout(again, 80);
});
const settle = (k, smooth) => scrollTo({ top: tops[k] + (k ? 2 : 0), behavior: smooth && !calm.matches ? 'smooth' : 'instant' });
links.concat($('.brand'), $('.skip')).forEach((a) => a.addEventListener('click', (e) => {
  const k = stops.findIndex((x) => '#' + x.id === a.hash); if (k < 0) return;
  e.preventDefault(); settle(k, true); if (a.matches('.skip')) stops[k].querySelector('a,button').focus({ preventScroll: true });
}));
// keyboard: a control that gets focus brings its stop to rest, so its text is never half faded
panels.forEach((p, k) => p.addEventListener('focusin', (e) => { if (Math.abs(where - k) > .02 && !root.classList.contains('tall') && e.target.matches(':focus-visible')) settle(k); }));

const pt = (x, y) => [x / innerWidth * 2 - 1, 1 - y / innerHeight * 2];
addEventListener('pointermove', (e) => { if (e.pointerType === 'mouse') scene?.pointer(...pt(e.clientX, e.clientY), true); }, { passive: true });
root.addEventListener('pointerleave', () => scene?.pointer(0, 0, false));
['touchstart', 'touchmove'].forEach((n) => addEventListener(n, (e) => { const t = e.touches[0]; scene?.pointer(...pt(t.clientX, t.clientY), true); }, { passive: true }));
['touchend', 'touchcancel'].forEach((n) => addEventListener(n, () => scene?.pointer(0, 0, false), { passive: true }));
// drag sideways: moves the stop's slider where there is one, otherwise turns the phone
let drag = null;
view.addEventListener('pointerdown', (e) => {
  const r = stops[now].querySelector('.ctl.on input'); drag = { x: e.clientX, y: e.clientY, r, v: r ? +r.value : 0, moved: false };
  try { view.setPointerCapture(e.pointerId); } catch { /* already gone */ }
});
view.addEventListener('pointermove', (e) => {
  if (!drag) return; const dx = e.clientX - drag.x; if (!drag.moved && Math.abs(dx) < 6) return; drag.moved = true;
  if (drag.r) { const v = Math.round(near(drag.v + dx / Math.min(420, innerWidth * .8) * drag.r.max, 0, +drag.r.max)); if (v !== +drag.r.value) { drag.r.value = v; drag.r.dispatchEvent(new Event('input')); } } else scene?.turn(near(dx / 260, -1.1, 1.1));
});
const drop = (e) => {
  if (!drag) return; const d = drag; drag = null; scene?.turn(0);
  if (e.type !== 'pointerup' || d.moved || Math.abs(e.clientY - d.y) > 8) return;
  const p = pt(e.clientX, e.clientY), on = scene ? scene.onPhone(...p) : e.target.closest('#flat');
  if (now === COUNT && sel[now].key === 'count' && on) count(); else scene?.push(...p);
};
['pointerup', 'pointercancel'].forEach((n) => view.addEventListener(n, drop));

/* ---------- what's new, from the app's own notes ---------- */
let notes = null;
function news() {
  if (!notes) return; const box = $('#newslist'); box.textContent = '';
  notes.forEach((r) => { const h = document.createElement('h3'), ul = document.createElement('ul'); h.textContent = r.version; r[lang].forEach((x) => { const li = document.createElement('li'); li.textContent = x; ul.append(li); }); box.append(h, ul); });
  $('#news').hidden = false;
}
fetch('whatsnew.json').then((r) => r.json()).then((r) => { notes = r; news(); }).catch(() => {});

/* ---------- go ---------- */
if (store.get('adwam-lang') === 'en') setLang('en'); else { sayAll(); fit(); size(); }
langBtn.addEventListener('click', () => { const l = lang === 'id' ? 'en' : 'id'; store.set('adwam-lang', l); setLang(l); });
document.fonts?.ready.then(again);
onScroll(); setStill(); if (!wantLive()) prep(now);
if (wantLive()) (window.requestIdleCallback || setTimeout)(start, { timeout: 800 });

// Point the buttons straight at the latest APK; the releases page stays the fallback.
fetch('https://api.github.com/repos/hystericmoon/muslimdaily/releases/latest').then((r) => (r.ok ? r.json() : null)).then((r) => {
  const apk = r?.assets.find((a) => a.name.endsWith('.apk')); if (apk) $$('.apk').forEach((a) => { a.href = apk.browser_download_url; });
}).catch(() => {});

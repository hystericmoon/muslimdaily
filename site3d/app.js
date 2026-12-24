// The page around the scene: language, stills or live 3D, what the phone shows at each stop, the day line,
// and where scroll and pointer go. three.js (scene.js) is only fetched when the live scene will really be shown.
import { paint, ready, fill, steps } from './phone.js';
const root = document.documentElement, $ = (s) => document.querySelector(s), $$ = (s) => [...document.querySelectorAll(s)];
const view = $('#view'), langBtn = $('#lang');
const store = { get(k) { try { return localStorage.getItem(k); } catch { return null; } }, set(k, v) { try { localStorage.setItem(k, v); } catch { /* private mode */ } } };
const calm = matchMedia('(prefers-reduced-motion: reduce)');
const sideMq = matchMedia('(min-width: 768px) and (min-aspect-ratio: 1/1)');
const tallMq = '(max-width: 767px), (max-aspect-ratio: 1/1)';
let lang = 'id', scene = null, starting = false, now = 0;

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
  sayAll(); fit(); size(); onScroll(); news();
  prep(now, true);
}

/* ---------- the stops, and what the phone shows at each ---------- */
const stops = $$('main > section'), panels = $$('.panel'), times = stops.map((x) => +x.dataset.t), LAST = stops.length - 1;
const near = (v, lo, hi) => Math.min(hi, Math.max(lo, v));
const sel = stops.map((x) => { const o = x.querySelector('.opt[data-key]'); return { key: o?.dataset.key || 'salat', i: 0, y: +(o?.dataset.y || .5), z: +(o?.dataset.z || 1) }; });
const at = (id) => stops.findIndex((x) => x.id === id);
const COUNT = at('dzikir'), THEME = at('tema'), SUN = at('widget'), LONG = 25;
sel[0] = sel[1];   // the opening shows the first feature's screen
let colour = 'indigo', mode = 'light', shape = 0;
Object.assign(sel[at('widget')], { key: 'home', i: 6, y: .28, z: 1.04 });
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
// "Listen": the highlight runs through the phrases once
let playing = 0;
function play(k) {
  clearInterval(playing); if (sel[k].key !== 'listen' || calm.matches) return;
  sel[k].i = 0; playing = setInterval(() => { if (k !== now || sel[k].key !== 'listen' || sel[k].i >= steps(lang, 'listen') - 1) { clearInterval(playing); return; } sel[k].i++; put(k); }, 950);
}
function pressed(btn) { btn.parentElement.querySelectorAll('button').forEach((b) => b.setAttribute('aria-pressed', b === btn)); }
stops.forEach((x, k) => {
  x.querySelectorAll('.opt[data-key]').forEach((b) => b.addEventListener('click', () => {
    const key = b.dataset.key, ctl = x.querySelector(`[data-ctl="${key}"] input`); pressed(b);
    x.querySelectorAll('[data-for]').forEach((p) => p.classList.toggle('off', p.dataset.for !== key));
    x.querySelectorAll('[data-ctl]').forEach((c) => c.classList.toggle('on', c.dataset.ctl === key));
    choose(k, { key, i: ctl ? +ctl.value : key === 'count' ? tally : 0, y: +b.dataset.y, z: +b.dataset.z });
  }));
  x.querySelectorAll('input[type=range]').forEach((r) => r.addEventListener('input', () => { sel[k].i = +r.value; say(r); put(k); }));
});
const pad = (n) => String(n).padStart(2, '0');
function say(r) {   // what the slider means, in words
  const v = +r.value, en = lang === 'en', key = r.closest('.ctl').dataset.ctl, m = 310 + 34 * v, deg = 74 - 2 * v;
  r.setAttribute('aria-valuetext', key === 'home' ? pad(m / 60 | 0) + (en ? ':' : '.') + pad(m % 60)
    : key === 'recall' ? [30, 60, 100][v] + '%' : !deg ? (en ? 'Facing the qibla' : 'Menghadap kiblat') : en ? `Turn ${deg}° right` : `Putar ${deg}° ke kanan`);
  r.style.setProperty('--v', v / r.max);
}
let tally = 0;
const sayTally = () => { $('#tally').textContent = lang === 'en' ? `${27 + tally} of 33` : `${27 + tally} dari 33`; };
function count() { tally = tally === 6 ? 0 : tally + 1; sel[COUNT].i = tally; sayTally(); put(COUNT); }
$('#tap').addEventListener('click', count);
const dress = () => { $('#cname').textContent = $('.sw[aria-pressed="true"]').getAttribute('aria-label') + ' · ' + $('.shape[aria-pressed="true"]').getAttribute('aria-label'); };
const hue = () => getComputedStyle($(`.sw[data-c="${colour}"]`)).getPropertyValue('--c').trim();
const wear = () => { dress(); scene?.world(hue(), mode, shape, true); choose(THEME, { key: `c-${colour}-${mode}`, i: shape }); };
$$('.shape').forEach((b, i) => b.addEventListener('click', () => { pressed(b); shape = i; wear(); }));
$$('.sw').forEach((b) => b.addEventListener('click', () => { pressed(b); colour = b.dataset.c; wear(); }));
$$('[data-mode]').forEach((b) => b.addEventListener('click', () => { pressed(b); mode = b.dataset.mode; wear(); }));
// the light starts at the visitor's own time of day
if (!window.ADWAM_TEST) { const d = new Date(), r = $('#widget input'); r.value = near(Math.round((d.getHours() * 60 + d.getMinutes() - 310) / 34), 0, LONG); sel[SUN].i = +r.value; }
function sayAll() { $$('input[type=range]').forEach(say); sayTally(); dress(); }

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
  const free = panels.map((p, k) => {
    const h = p.offsetHeight, w = p.offsetWidth;
    if (!side) { const f = Math.max(150, ih - h - 72 - 64); return { cx: W / 2, cy: 64 + f / 2, w: W, h: f }; }
    const x0 = k % 2 ? 0 : w + 32, fw = W - w - 32; return { cx: x0 + fw / 2, cy: ih / 2, w: fw, h: ih };
  });
  free.forEach((f, k) => { stops[k].style.setProperty('--cx', f.cx + 'px'); });
  const f = free[now]; flat.style.cssText += `;--cx:${f.cx}px;--cy:${f.cy}px;--fw:${f.w}px`;
  view.free = free; tops = stops.map((x) => x.offsetTop); holds = stops.map((x) => Math.max(1, x.offsetHeight - ih)); holds[0] = Math.min(holds[0], ih * .22);   // the rest of the opening is the way into the phone
  if (same && scene?.fits(W, H)) scene.room(free); else scene?.resize(W, H, side, free);
}
// With very large text a panel can be taller than the window: then the page flows normally.
function fit() {
  root.classList.remove('tall');
  root.classList.toggle('tall', panels.some((p) => p.offsetHeight > innerHeight - 136));
}
let where = 0;
function onScroll() {
  const y = scrollY, vh = innerHeight; let k = 0; while (k < LAST && y >= tops[k + 1]) k++;
  const u = Math.min(1, (y - tops[k]) / holds[k]), q = k < LAST ? near((y - tops[k] - holds[k]) / Math.max(1, tops[k + 1] - tops[k] - holds[k]), 0, 1) : 0;
  where = k + q; scene?.scroll(where, u);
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
    prep(i); put(i); setStill(); play(i);
  }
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

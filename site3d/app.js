// The page around the scene: language, stills or live 3D, the day line, and where scroll and pointer go.
// three.js (scene.js) is only fetched when the live scene will really be shown.
const root = document.documentElement, $ = (s) => document.querySelector(s), $$ = (s) => [...document.querySelectorAll(s)];
const view = $('#view'), liveBtn = $('#live'), langBtn = $('#lang');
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
  fit();
  if (scene) { scene.lang(l); size(); } else stills();
}

/* ---------- stills ---------- */
const pics = {};
function still(i) {
  const key = lang + i;
  if (!pics[key]) {
    let p = key === 'id0' ? $('.still') : null;
    if (!p) {
      p = document.createElement('picture'); p.className = 'still';
      const s = document.createElement('source'), im = document.createElement('img');
      s.media = tallMq; s.srcset = `still/p-${lang}-${i + 1}.webp`; im.alt = ''; im.src = `still/l-${lang}-${i + 1}.webp`;
      p.append(s, im); view.insertBefore(p, $('#gl'));
    }
    pics[key] = p;
  }
  return pics[key];
}
async function stills() {
  const p = still(now), key = lang + now;
  try { await p.querySelector('img').decode(); } catch { /* shown when it arrives */ }
  if (key !== lang + now) return;
  Object.values(pics).forEach((q) => q.classList.toggle('on', q === p));
}

/* ---------- live or still? ---------- */
const canLive = (() => {
  try { const c = document.createElement('canvas'), g = c.getContext('webgl2', { failIfMajorPerformanceCaveat: !window.ADWAM_TEST }); if (!g) return false; g.getExtension('WEBGL_lose_context')?.loseContext(); return true; } catch { return false; }
})();
const weak = () => navigator.connection?.saveData || (navigator.deviceMemory && navigator.deviceMemory <= 2) || (navigator.hardwareConcurrency && navigator.hardwareConcurrency <= 2);
function wantLive() {
  const said = store.get('adwam-3d');
  if (!canLive) return false;
  if (said) return said === 'on';
  return !calm.matches && !weak();
}
function paint(on) {
  root.classList.toggle('live', on); liveBtn.setAttribute('aria-pressed', on);
  if (!on) { root.classList.remove('sharp'); stills(); }
}
async function start() {
  if (scene || starting) return; starting = true;
  try {
    const { createScene } = await import('./scene.js');
    const old = $('#gl'), c = old.cloneNode(); old.replaceWith(c);          // a fresh canvas after an earlier stop
    const phone = matchMedia('(pointer: coarse)').matches, cores = navigator.hardwareConcurrency || 4;
    const level = window.ADWAM_LEVEL ?? (phone && cores <= 6 ? 1 : 2);
    const s = await createScene(c, { lang, level });
    if (!wantLive()) { s.destroy(); return; }
    scene = s; size(); scene.scroll(progress());
    c.addEventListener('webglcontextlost', (e) => { e.preventDefault(); stop(); });
    if (!window.ADWAM_TEST) scene.onSlow(() => { stop(); });               // too slow even at the lowest level
    root.classList.toggle('sharp', level === 2);
    requestAnimationFrame(() => requestAnimationFrame(() => paint(true)));
    window.ADWAM = scene;
  } catch (e) { console.warn('3D off:', e); paint(false); }
  finally { starting = false; }
}
function stop() { if (scene) { scene.destroy(); scene = null; } paint(false); }
liveBtn.addEventListener('click', () => {
  const on = liveBtn.getAttribute('aria-pressed') !== 'true';
  store.set('adwam-3d', on ? 'on' : 'off'); on ? start() : stop();
});
calm.addEventListener('change', () => { store.set('adwam-3d', ''); wantLive() ? start() : stop(); });

/* ---------- size, scroll, pointer ---------- */
const stops = $$('main > section'), links = $$('#day a'), bar = $('#day');
let W = 0, H = 0;
function size() {
  W = view.clientWidth; H = view.clientHeight;
  // on a tall screen the picture sits between the header and the text of each stop
  const mid = $$('.panel').map((p) => Math.max(150, (64 + innerHeight - p.offsetHeight - 84) / 2));
  scene?.resize(W, H, sideMq.matches, mid);
}
// With very large text a panel can be taller than the window: then the page flows normally.
function fit() {
  root.classList.remove('tall');
  root.classList.toggle('tall', $$('.panel').some((p) => p.offsetHeight > innerHeight - 140));
}
const progress = () => { const end = root.scrollHeight - innerHeight; return end > 0 ? Math.min(1, Math.max(0, scrollY / end)) : 0; };
function onScroll() {
  const p = progress(), i = Math.round(p * 3);
  scene?.scroll(p); bar.style.setProperty('--at', p);
  if (i !== now) {
    now = i; root.dataset.time = i;
    links.forEach((a, k) => (k === i ? a.setAttribute('aria-current', 'true') : a.removeAttribute('aria-current')));
    if (!scene) stills();
  }
}
addEventListener('scroll', onScroll, { passive: true });
let sized; addEventListener('resize', () => {
  clearTimeout(sized); sized = setTimeout(() => { fit(); if (view.clientWidth !== W || view.clientHeight !== H) size(); onScroll(); }, 80);
});
links.concat($('.brand')).forEach((a) => a.addEventListener('click', (e) => {
  const i = stops.findIndex((s) => '#' + s.id === a.hash); if (i < 0 || root.classList.contains('tall')) return;
  e.preventDefault(); scrollTo({ top: (root.scrollHeight - innerHeight) * i / 3 });
}));
const at = (x, y) => [x / innerWidth * 2 - 1, 1 - y / innerHeight * 2];
let from = null;
addEventListener('pointermove', (e) => { if (e.pointerType === 'mouse') scene?.pointer(...at(e.clientX, e.clientY), true); }, { passive: true });
root.addEventListener('pointerleave', () => scene?.pointer(0, 0, false));
addEventListener('touchstart', (e) => { const t = e.touches[0]; from = [t.clientX, t.clientY]; scene?.pointer(...at(...from), true); }, { passive: true });
addEventListener('touchmove', (e) => { const t = e.touches[0]; scene?.pointer(...at(t.clientX, t.clientY), true); }, { passive: true });
['touchend', 'touchcancel'].forEach((n) => addEventListener(n, () => scene?.pointer(0, 0, false), { passive: true }));
addEventListener('click', (e) => { if (!e.target.closest('a,button,.panel')) scene?.push(...at(e.clientX, e.clientY)); });

/* ---------- go ---------- */
liveBtn.hidden = !canLive;
if (store.get('adwam-lang') === 'en') setLang('en'); else fit();
langBtn.addEventListener('click', () => { const l = lang === 'id' ? 'en' : 'id'; store.set('adwam-lang', l); setLang(l); });
document.fonts?.ready.then(fit);
onScroll(); stills();
if (wantLive()) (window.requestIdleCallback || setTimeout)(start, { timeout: 800 });

// Point the buttons straight at the latest APK; the releases page stays the fallback.
fetch('https://api.github.com/repos/hystericmoon/muslimdaily/releases/latest').then((r) => (r.ok ? r.json() : null)).then((r) => {
  const apk = r?.assets.find((a) => a.name.endsWith('.apk')); if (apk) $$('.apk').forEach((a) => { a.href = apk.browser_download_url; });
}).catch(() => {});

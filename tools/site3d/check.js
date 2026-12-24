// Contrast, touch targets, keyboard and layout checks on the page. node tools/site3d/check.js
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), path = require('path');
const ROOT = path.resolve(__dirname, '../../site3d');
const TYPE = { html: 'text/html', js: 'text/javascript', css: 'text/css', svg: 'image/svg+xml', webp: 'image/webp', woff2: 'font/woff2' };
const srv = http.createServer((q, r) => { const f = path.join(ROOT, q.url.split('?')[0].replace(/\/$/, '/index.html')); fs.readFile(f, (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': TYPE[f.split('.').pop()] || 'text/plain' }); r.end(d || ''); }); });
let bad = 0; const ok = (c, m) => { if (!c) { bad++; console.log('FAIL', m); } };
const lum = (c) => { const [r, g, b] = c.map((v) => { v /= 255; return v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; }); return .2126 * r + .7152 * g + .0722 * b; };
const ratio = (a, b) => { const [x, y] = [lum(a), lum(b)].sort((p, q) => q - p); return (x + .05) / (y + .05); };
(async () => {
  await new Promise((r) => srv.listen(0, r)); const url = `http://localhost:${srv.address().port}/`, br = await chromium.launch();
  let worst = 99, shade = 99;
  await Promise.all([[390, 844], [360, 640], [320, 568], [844, 390], [820, 1180], [1440, 900]].flatMap((s) => ['id', 'en'].map(async (l) => {
    const pg = await (await br.newContext({ viewport: { width: s[0], height: s[1] }, reducedMotion: 'reduce' })).newPage(), n = `${s.join('x')} ${l}`;
    let js3d = false; pg.on('request', (q) => { if (/three\.js|scene\.js/.test(q.url())) js3d = true; });
    pg.on('pageerror', (e) => ok(false, `${n} script error ${e.message}`));
    await pg.route('https://**', (r) => r.abort()); await pg.addInitScript((l) => localStorage.setItem('adwam-lang', l), l);
    await pg.goto(url); await pg.waitForTimeout(300);
    ok(!js3d, `${n}: reduced motion still fetched three.js`);
    for (let i = 0; i < 10; i++) {
      await pg.evaluate((i) => { const x = document.querySelectorAll('main > section')[i]; scrollTo({ top: x.offsetTop + (x.offsetHeight - innerHeight) / 2, behavior: 'instant' }); }, i); await pg.waitForTimeout(120);
      const r = await pg.evaluate((i) => {
        const out = { txt: [], hit: [], wide: document.documentElement.scrollWidth > innerWidth, tall: document.documentElement.classList.contains('tall') };
        const num = (c) => c.match(/[\d.]+/g).map(Number);
        for (const e of document.querySelectorAll('header *, nav *, main > section:nth-of-type(' + (i + 1) + ') *' + (i === 9 ? ',#paper *' : ''))) {
          if (document.documentElement.classList.contains('open') && e.closest('.panel,#day')) continue;   // measured below, on the shade
          if (![...e.childNodes].some((c) => c.nodeType === 3 && c.textContent.trim()) || !e.offsetWidth || getComputedStyle(e).visibility === 'hidden') continue;
          let b = e; while (b && num(getComputedStyle(b).backgroundColor)[3] === 0) b = b.parentElement;
          const bg = num(getComputedStyle(b).backgroundColor); out.txt.push([e.textContent.trim().slice(0, 30), num(getComputedStyle(e).color).slice(0, 3), bg.slice(0, 3), bg[3] ?? 1]);
        }
        const p = document.querySelectorAll('.panel')[i].getBoundingClientRect(), d = document.querySelector('#day').getBoundingClientRect(), h = document.querySelector('header .chip').getBoundingClientRect();
        out.clash = !out.tall && (p.bottom > d.top || p.top < h.bottom); out.p = [p.top, p.bottom, d.top, h.bottom].map(Math.round);
        for (const e of document.querySelectorAll('header a,header button,nav a,#paper a,.panel :is(a,button,input)')) { const q = e.getBoundingClientRect(); if (q.width && !(document.documentElement.classList.contains('open') && e.closest('.ctl,.shapes,.mode'))) out.hit.push([e.textContent.trim(), q.width, q.height]); }
        return out;
      }, i);
      for (const [t, fg, bg, a] of r.txt) for (const under of [0, 255]) { const k = ratio(fg, bg.map((v) => v * a + under * (1 - a))); worst = Math.min(worst, k); ok(k >= 4.5, `${n} stop ${i}: "${t}" ${k.toFixed(2)}:1`); }
      for (const [t, w, h] of r.hit) ok(w >= 48 && h >= 48, `${n}: "${t}" is ${w.toFixed(0)}x${h.toFixed(0)}`);
      ok(!r.wide, `${n}: scrolls sideways`); ok(!r.tall, `${n}: a panel is too tall for the screen`); ok(!r.clash, `${n} stop ${i}: panel overlaps the bars ${r.p}`);
    }
    // upright phones: white text on the shade, with a white page behind it as the worst case
    if (await pg.evaluate(() => document.documentElement.classList.contains('open'))) {
      const css = await pg.addStyleTag({ content: '#view{background:#fff}#view>*:not(#shade){visibility:hidden!important}main,header,#day{opacity:0}html{transition:none!important}' });
      for (let i = 0; i < 10; i++) {
        const box = await pg.evaluate((i) => { const x = document.querySelectorAll('main > section')[i]; scrollTo({ top: x.offsetTop + 1, behavior: 'instant' }); return new Promise((r) => setTimeout(() => { const a = x.querySelector('h1,h2').getBoundingClientRect(); r([a.top, document.querySelector('#day').getBoundingClientRect().bottom]); }, 60)); }, i);
        const shot = (await pg.screenshot({ clip: { x: 20, y: box[0], width: 1, height: box[1] - box[0] } })).toString('base64');
        const px = await pg.evaluate(async (b) => { const im = new Image(); im.src = 'data:image/png;base64,' + b; await im.decode(); const c = document.createElement('canvas'); c.width = 1; c.height = im.height; const g = c.getContext('2d'); g.drawImage(im, 0, 0); return [...g.getImageData(0, 0, 1, 1).data].slice(0, 3); }, shot);
        const k = ratio([255, 255, 255], px); shade = Math.min(shade, k); ok(k >= 4.5, `${n} stop ${i}: title on the shade ${k.toFixed(2)}:1`);
      }
      await css.evaluate((e) => e.remove());
    } else if (s[0] < 768 && s[0] < s[1]) ok(false, `${n}: cards on an upright phone`);
    // keyboard: every control is reached, has a name and shows focus
    await pg.evaluate(() => { scrollTo(0, 0); document.activeElement.blur(); });
    const seen = [], total = await pg.evaluate(() => [...document.querySelectorAll('a,button,input')].filter((e) => e.offsetWidth && getComputedStyle(e).visibility !== 'hidden').length);
    for (let k = 0; k < total + 2; k++) { await pg.keyboard.press('Tab'); seen.push(await pg.evaluate(() => { const e = document.activeElement; return e === document.body ? '' : (e.getAttribute('aria-label') || e.textContent.trim() || 'NONAME') + (getComputedStyle(e).outlineStyle === 'none' ? ' NOFOCUS' : ''); })); }
    const got = seen.filter(Boolean), all = await pg.evaluate(() => [...document.querySelectorAll('a,button,input')].filter((e) => e.offsetWidth && getComputedStyle(e).visibility !== 'hidden').length);
    ok(got.length >= all, `${n}: keyboard reached ${got.length} of ${all}`); ok(!got.some((x) => /NOFOCUS|NONAME/.test(x)), `${n}: no visible focus or no name`);
    if (n === '390x844 id') console.log('Tab order:', got.join(' > '));
    // 200% text
    await pg.addStyleTag({ content: 'html{font-size:200%}' }); await pg.evaluate(() => dispatchEvent(new Event('resize'))); await pg.waitForTimeout(250);
    ok(!(await pg.evaluate(() => document.documentElement.scrollWidth > innerWidth)), `${n}: 200% text scrolls sideways`);
  })));
  console.log(`Lowest text contrast, over black or white behind the panel: ${worst.toFixed(2)}:1; on the phone shade over white: ${shade.toFixed(2)}:1`); console.log(bad ? `${bad} failed` : 'All checks passed');
  await br.close(); srv.close(); process.exit(bad ? 1 : 0);
})();

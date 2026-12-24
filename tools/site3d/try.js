// Uses the page the way a person does: scroll, pointer, touch, the switches. node tools/site3d/try.js
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), path = require('path');
const ROOT = path.resolve(__dirname, '../../site3d'), TYPE = { html: 'text/html', js: 'text/javascript', css: 'text/css', svg: 'image/svg+xml', webp: 'image/webp', woff2: 'font/woff2' };
let bytes = 0; const srv = http.createServer((q, r) => { const f = path.join(ROOT, q.url.split('?')[0].replace(/\/$/, '/index.html')); fs.readFile(f, (e, d) => { bytes += d ? d.length : 0; r.writeHead(e ? 404 : 200, { 'content-type': TYPE[f.split('.').pop()] || 'text/plain' }); r.end(d || ''); }); });
let bad = 0; const ok = (c, m) => { if (!c) bad++; console.log(c ? 'ok  ' : 'FAIL', m); };
(async () => {
  await new Promise((r) => srv.listen(0, r)); const url = `http://localhost:${srv.address().port}/`;
  const br = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const ctx = await br.newContext({ viewport: { width: 360, height: 640 }, hasTouch: true, isMobile: true, deviceScaleFactor: 1 }), pg = await ctx.newPage();
  pg.setDefaultTimeout(6000);
  pg.on('pageerror', (e) => ok(false, 'script error ' + e.message)); await pg.route('https://**', (r) => r.abort());
  await pg.addInitScript(() => { window.ADWAM_TEST = true; window.ADWAM_LEVEL = 0; });
  await pg.goto(url); await pg.waitForFunction(() => document.documentElement.classList.contains('live'), null, { timeout: 30000 }); ok(true, 'live scene starts by itself');
  await pg.evaluate(() => ADWAM.rest); console.log('     everything loaded: ' + (bytes / 1e6).toFixed(2) + ' MB before compression');
  const s = () => pg.evaluate(() => ADWAM.state()); const settle = async () => { for (let i = 0; i < 60; i++) { if (!(await s()).running) return true; await pg.waitForTimeout(150); } return false; };
  ok(await settle(), 'stops drawing when nothing moves (battery)');
  await pg.waitForFunction(() => ADWAM.state().dressed); await pg.evaluate(() => ADWAM.rest); await settle();
  await pg.evaluate(() => { document.documentElement.style.scrollBehavior = 'auto'; });
  const go = async (id, at = .02) => { await pg.evaluate(([id, at]) => { const x = document.getElementById(id); scrollTo({ top: x.offsetTop + (x.offsetHeight - innerHeight) * at, behavior: 'instant' }); }, [id, at]); await pg.waitForTimeout(400); await settle(); };
  await pg.tap('#day a:nth-of-type(3)'); await pg.waitForTimeout(1500); await settle(); let a = await s();
  ok(Math.abs(a.s - 5) < .02, 'tapping Maghrib walks there: stop ' + a.s.toFixed(2)); ok(await pg.getAttribute('#day a:nth-of-type(3)', 'aria-current') === 'true', 'Maghrib is marked as current');
  // scrolling plays the stops
  const shown = () => pg.evaluate(() => { const x = document.querySelectorAll('main > section')[document.documentElement.dataset.stop]; return [x.querySelector('.opt[data-key][aria-pressed="true"]')?.dataset.key, x.querySelector('.cap').textContent]; });
  ok(await pg.evaluate(() => document.documentElement.classList.contains('open')), 'an upright phone has no cards');
  await go('jadwal'); const p0 = (await s()).box; ok((await shown())[0] === 'salat', 'prayer times start with today'); await go('jadwal', .55); ok((await shown())[0] === 'month' && (await s()).box[3] > p0[3] * 1.2, 'scrolling moves in and turns to the month'); await go('jadwal', .95); ok((await shown())[0] === 'remind', 'then to the reminders'); await go('jadwal', .4); ok((await shown())[0] === 'salat', 'and back again');
  await pg.tap('#jadwal [data-key="remind"]'); await pg.waitForTimeout(500); await settle(); const y1 = await pg.evaluate(() => scrollY); ok((await shown())[0] === 'remind', 'a tap on a step goes to its screen'); await pg.evaluate(() => scrollBy({ top: 12, behavior: 'instant' })); await pg.waitForTimeout(200); ok((await shown())[0] === 'remind' && y1 > 0, 'and a little scrolling keeps it');
  await go('dzikir', .48); ok((await s()).beads > 32.9, 'scrolling fills the beads to 33'); await go('kiblat', .7); ok(await pg.getAttribute('#kiblat input', 'aria-valuetext') === 'Menghadap kiblat', 'scrolling turns the phone to the qibla'); await go('widget', .97); ok((await s()).sun > .99, 'scrolling carries the sun across the day');
  await go('tema', .5); ok(/^Hijau/.test((await shown())[1]), 'scrolling changes the colour: ' + (await shown())[1]); await go('tema');
  await go('dzikir'); const tally = () => pg.textContent('#tally'); ok(/27/.test(await tally()), 'counter starts at 27'); await pg.evaluate(() => document.querySelector('#tap').click()); ok(/28/.test(await tally()), 'the button counts'); await pg.touchscreen.tap(180, 190); await pg.waitForTimeout(150); ok(/29/.test(await tally()), 'a tap on the phone counts: ' + await tally());
  await pg.tap('#dzikir [data-key="listen"]'); await pg.waitForTimeout(500); ok(await pg.evaluate(() => getComputedStyle(document.querySelector('#tap')).visibility === 'hidden' && !document.querySelector('#dzikir [data-for="listen"]').classList.contains('off')), 'another screen brings its own text');
  a = await s(); ok(Math.abs(a.beads - 29) < .1, 'the ring follows the counter: ' + a.beads.toFixed(1) + ' gold beads');
  await go('kiblat'); await pg.focus('#kiblat input'); await pg.keyboard.press('End'); ok(await pg.getAttribute('#kiblat input', 'aria-valuetext') === 'Menghadap kiblat', 'the compass turns by keyboard to the qibla, in words');
  await go('widget'); a = await s(); ok(a.place === 'gallery', 'the widget stands in the gallery'); await pg.focus('#widget input'); await pg.keyboard.press('End'); await pg.waitForTimeout(300); await settle(); a = await s(); ok(a.sun > .99, 'the slider moves the sun by keyboard: ' + a.sun.toFixed(2)); ok(/^19/.test(await pg.getAttribute('#widget input', 'aria-valuetext')), 'and says the time');
  await go('tema'); await pg.tap('.sw[data-c="green"]'); await pg.waitForTimeout(700); ok(await pg.textContent('#cname') === 'Hijau · Lengkung bertingkat', 'a colour can be chosen'); await pg.evaluate(() => document.querySelector('.shape:nth-child(6)').click()); await pg.waitForTimeout(700); ok(await pg.textContent('#cname') === 'Hijau · Gerbang Makkah', 'and a masjid shape'); await settle(); a = await s(); ok(a.dressed[2] === 5 && !a.changing, 'the corridor wears the same colour and shape');
  for (const c of ['red', 'blue', 'green']) await pg.evaluate((c) => document.querySelector(`.sw[data-c="${c}"]`).click(), c); await settle(); a = await s(); ok(!a.changing && a.dressed[0].toLowerCase() === await pg.evaluate(() => getComputedStyle(document.querySelector('.sw[data-c="green"]')).getPropertyValue('--c').trim().toLowerCase()), 'fast taps end on the last colour');
  await go('tema', .9); ok(/^Hijau/.test((await shown())[1]), 'a colour the visitor chose stays while scrolling');
  await go('pasang'); a = await s(); ok(a.place === 'court', 'the walk ends in the courtyard');
  await go('jadwal'); a = await s(); ok(a.place === 'hall' && !a.dive, 'the first feature stands in the masjid inside the phone');
  await pg.evaluate(() => { const m = document.getElementById('mulai'); scrollTo({ top: innerHeight * .22 + .45 * (m.offsetHeight - innerHeight * .22), behavior: 'instant' }); }); await pg.waitForTimeout(300); await settle(); a = await s(); ok(a.dive > .3 && !a.running, 'halfway in, the dive stops with the finger: ' + a.dive.toFixed(2));
  await pg.evaluate(() => scrollTo({ top: 0, behavior: 'instant' })); await pg.waitForTimeout(300); await settle(); a = await s(); ok(a.z > 44, 'scrolling back returns the camera');
  const cdp = await ctx.newCDPSession(pg), t = (type, x, y) => cdp.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x, y }] });
  const rest = (await s()).tilt; await t('touchStart', 60, 250); await t('touchMove', 70, 240); await pg.waitForTimeout(700); const held = (await s()).tilt; await t('touchEnd'); await settle(); const back = (await s()).tilt;
  const d = (p, q) => Math.max(...p.map((v, i) => Math.abs(v - q[i]))); ok(d(rest, held) > .05, 'glass leans under a finger: ' + (d(rest, held) * 57.3).toFixed(0) + ' degrees'); ok(d(rest, back) < .01, 'and springs back');
  await pg.tap('#lang'); await pg.waitForTimeout(600); ok(await pg.getAttribute('html', 'lang') === 'en' && /Prayer/.test(await pg.textContent('h1')), 'English switch'); ok(await pg.evaluate(() => performance.getEntriesByType('resource').some((x) => /screens\/en\//.test(x.name))), 'English app screens');
  await pg.emulateMedia({ reducedMotion: 'reduce' }); await pg.waitForTimeout(500); ok(!(await pg.evaluate(() => document.documentElement.classList.contains('live'))) && await pg.evaluate(() => !!document.querySelector('.still.on')), 'reduced motion shows a still');
  await go2(); async function go2() { await pg.evaluate(() => { const x = document.getElementById('dzikir'); scrollTo({ top: x.offsetTop + 60, behavior: 'instant' }); }); await pg.waitForTimeout(500); ok(await pg.evaluate(() => document.querySelector('#flat').classList.contains('on')), 'stills: the flat phone shows the screens'); await pg.tap('#dzikir [data-key="count"]'); await pg.waitForTimeout(200); const v = await tally(); await pg.evaluate(() => document.querySelector('#tap').click()); ok(v !== await tally(), 'stills: still interactive'); await pg.evaluate(() => scrollTo({ top: 0, behavior: 'instant' })); await pg.waitForTimeout(300); }
  await pg.reload(); await pg.waitForTimeout(1200); ok(!(await pg.evaluate(() => window.ADWAM)) && await pg.getAttribute('html', 'lang') === 'en', 'still after a reload, and the language is remembered');
  await pg.emulateMedia({ reducedMotion: 'no-preference' }); await pg.waitForFunction(() => document.documentElement.classList.contains('live'), null, { timeout: 30000 }); ok(true, '3D on again');
  await pg.evaluate(() => document.querySelector('#gl').getContext('webgl2').getExtension('WEBGL_lose_context').loseContext()); await pg.waitForTimeout(500); ok(!(await pg.evaluate(() => document.documentElement.classList.contains('live'))), 'a lost graphics context falls back to the still');
  // no WebGL at all
  const p2 = await (await br.newContext({ viewport: { width: 390, height: 844 } })).newPage(); await p2.route('https://**', (r) => r.abort()); await p2.addInitScript(() => { HTMLCanvasElement.prototype.getContext = () => null; });
  await p2.goto(url); await p2.waitForTimeout(500); ok(await p2.evaluate(() => !document.querySelector('html.live') && !!document.querySelector('.still.on')), 'no WebGL: stills');
  // an address bar that slides away: small and large heights are fixed, the window grows, as on a real phone
  const [small, large] = [734, 844], p3 = await (await br.newContext({ viewport: { width: 390, height: small }, isMobile: true, hasTouch: true })).newPage(); await p3.route('https://**', (r) => r.abort());
  await p3.route('**/style.css', async (r) => r.fulfill({ contentType: 'text/css', body: fs.readFileSync(path.join(ROOT, 'style.css'), 'utf8').replace(/([\d.]+)svh/g, (_, n) => n * small / 100 + 'px').replace(/([\d.]+)lvh/g, (_, n) => n * large / 100 + 'px') }));
  await p3.goto(url); await p3.waitForTimeout(500); await p3.evaluate(() => { const x = document.getElementById('kiblat'); scrollTo({ top: x.offsetTop + 100, behavior: 'instant' }); }); await p3.waitForTimeout(300);
  const gap = () => p3.evaluate(() => Math.round(document.querySelector('#day').getBoundingClientRect().top - document.querySelector('#kiblat .panel').getBoundingClientRect().bottom));
  const g1 = await gap(); await p3.setViewportSize({ width: 390, height: large }); await p3.waitForTimeout(700); const g2 = await gap(); ok(g1 === 8 && g2 === 8, `no gap over the day line when the address bar hides: ${g1} px, then ${g2} px`);
  await br.close(); srv.close(); process.exit(bad ? 1 : 0);
})().catch((e) => { console.error(e.message); process.exit(1); });

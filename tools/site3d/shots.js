// Pictures of the live scene. node tools/site3d/shots.js look <out folder> [p,l,...] [moments]  (checks, with the page)
//                             node tools/site3d/shots.js stills   (writes site3d/still/*.webp, the scene alone)
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), path = require('path');
const ROOT = path.resolve(__dirname, '../../site3d'), [, , mode, a, b, c, lang = 'id'] = process.argv;
const TYPE = { html: 'text/html', js: 'text/javascript', css: 'text/css', svg: 'image/svg+xml', webp: 'image/webp', woff2: 'font/woff2' };
const srv = http.createServer((q, r) => { const f = path.join(ROOT, decodeURI(q.url.split('?')[0]).replace(/\/$/, '/index.html')); fs.readFile(f, (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': TYPE[f.split('.').pop()] || 'text/plain' }); r.end(d || ''); }); });
const SIZE = { p: [390, 844, 2], l: [1440, 900, 1], t: [820, 1180, 1], w: [1920, 900, 1], s: [844, 390, 1], x: [320, 568, 2] };
(async () => {
  await new Promise((r) => srv.listen(0, r)); const url = `http://localhost:${srv.address().port}/`;
  const br = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
  const open = async (w, h, d, l) => {
    const pg = await (await br.newContext({ viewport: { width: w, height: h }, deviceScaleFactor: d, reducedMotion: 'no-preference' })).newPage();
    pg.on('console', (m) => /error|warn/.test(m.type()) && !/GPU stall|api\.github|ERR_/.test(m.text()) && console.log(m.type(), m.text().slice(0, 1500))); pg.on('pageerror', (e) => console.log('PAGE', e.message));
    await pg.route('https://**', (r) => r.abort());
    await pg.addInitScript((l) => { window.ADWAM_TEST = true; window.ADWAM_LEVEL = 2; localStorage.setItem('adwam-lang', l); localStorage.setItem('adwam-3d', 'on'); }, l);
    await pg.goto(url); await pg.waitForFunction(() => window.ADWAM, null, { timeout: 60000 }); await pg.evaluate(() => ADWAM.rest); return pg;
  };
  if (mode === 'look') await Promise.all((b || 'p,l').split(',').map(async (k) => {
    const pg = await open(...SIZE[k], lang);
    for (const m of (c || '0,1,2,3').split(',')) {
      await pg.evaluate((m) => { document.documentElement.style.scrollBehavior = 'auto'; scrollTo(0, (document.documentElement.scrollHeight - innerHeight) * m / 3); }, +m);
      await pg.waitForTimeout(250); await pg.evaluate((m) => ADWAM.snap(m / 3), +m); await pg.waitForTimeout(700);
      await pg.evaluate((m) => ADWAM.snap(m / 3), +m); await pg.screenshot({ path: `${a}/${k}-${lang}-${m}.png` });
    }
  }));
  if (mode === 'stills') {
    const { execFileSync } = require('child_process');
    for (const l of ['id', 'en']) await Promise.all([['p', 430, 932, 2], ['l', 1600, 1000, 1.2]].map(async ([k, w, h, d]) => {
      const pg = await open(w, h, d, l); await pg.addStyleTag({ content: 'header,main,nav{opacity:0!important}' });
      for (let m = 0; m < 4; m++) {
        await pg.evaluate((m) => { ADWAM.snap(m / 3); }, m); await pg.waitForTimeout(400); await pg.evaluate((m) => ADWAM.snap(m / 3), m);
        const f = `${ROOT}/still/${k}-${l}-${m + 1}`; await pg.screenshot({ path: f + '.png' });
        execFileSync('python3', ['-c', `from PIL import Image;Image.open('${f}.png').convert('RGB').save('${f}.webp',quality=82,method=6)`]); fs.unlinkSync(f + '.png');
      }
    }));
  }
  await br.close(); srv.close();
})().catch((e) => { console.error(e); process.exit(1); });

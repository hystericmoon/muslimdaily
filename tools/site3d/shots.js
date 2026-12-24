// Pictures of the live scene. node tools/site3d/shots.js look <out folder> [p,l,...] [stops, 2.5 is halfway to the next, 2@.8 is far into stop 2's own scroll] [id|en]
//                             (with the page; TAP='button selector' presses something first, F=.5 shows its change halfway, SUN=0..1 moves the sun)
//                             node tools/site3d/shots.js stills   (writes site3d/still/*.webp, the scene alone)
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), path = require('path');
const ROOT = path.resolve(__dirname, '../../site3d'), [, , mode, a, b, c, lang = 'id'] = process.argv;
const TYPE = { html: 'text/html', js: 'text/javascript', css: 'text/css', svg: 'image/svg+xml', webp: 'image/webp', woff2: 'font/woff2' };
const srv = http.createServer((q, r) => { const f = path.join(ROOT, decodeURI(q.url.split('?')[0]).replace(/\/$/, '/index.html')); fs.readFile(f, (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': TYPE[f.split('.').pop()] || 'text/plain' }); r.end(d || ''); }); });
const SIZE = { a: [384, 700, 2], p: [390, 844, 2], l: [1440, 900, 1], t: [820, 1180, 1], w: [1920, 900, 1], s: [844, 390, 1], x: [320, 568, 2] };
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
  // scroll to stop m; a fraction is the way to the next one
  const go = async (pg, m, at = .5) => {
    await pg.evaluate(([m, at]) => { const x = document.querySelectorAll('main > section')[Math.floor(m)], hold = x.offsetHeight - innerHeight, q = m % 1; scrollTo({ top: m < 1 ? (q ? innerHeight * .22 + q * (hold + innerHeight * .78) : 0) : x.offsetTop + (q ? hold + q * innerHeight : hold * at), behavior: 'instant' }); }, [m, at]);
    await pg.waitForTimeout(500);
  };
  if (mode === 'look') await Promise.all((b || 'p,l').split(',').map(async (k) => {
    const pg = await open(...SIZE[k], lang);
    for (let m of (c || '0,1,2,3,4,5,6,7,8,9').split(',')) {
      const [stop, at] = m.split('@'); m = stop; await go(pg, +m, +(at || .5)); if (process.env.TAP) { await pg.waitForTimeout(1500); await pg.evaluate((q) => document.querySelector(q).click(), process.env.TAP); await pg.waitForTimeout(+process.env.WAIT || 500); }
      await pg.evaluate(([m, f, sun]) => { if (sun) { const r = document.querySelector('#widget input'); r.value = sun * r.max; r.dispatchEvent(new Event('input')); } ADWAM.snap(m, m % 1 ? 0 : null, false, +(f || 1)); }, [+m, process.env.F, process.env.SUN]); await pg.screenshot({ path: `${a}/${k}-${lang}-${m}${at ? '@' + at : ''}.jpg`, type: 'jpeg', quality: 90 });
    }
    await pg.context().close();
  }));
  if (mode === 'stills') {
    const { execFileSync } = require('child_process');
    // the opening in both languages, and the empty corridor at the four times
    await Promise.all([['p', 430, 932, 2], ['l', 1600, 1000, 1.2]].flatMap(([k, w, h, d]) => ['id', 'en'].map(async (l) => {
      const pg = await open(w, h, d, l); await pg.addStyleTag({ content: 'header,main,nav,#paper,#shade{opacity:0!important}' });
      const list = [[l, 0, false], ...(l === 'id' ? [['bg-0', 1.5, true], ['bg-1', 3.5, true]] : [['bg-2', 5.5, true], ['bg-3', 8, true]]), ...(l === 'id' ? [['bg-hall', 1, 'place'], ['bg-gallery', 4, 'place'], ['bg-court', 9, 'place']] : [])];
      for (const [n, m, bare] of list) {
        await go(pg, Math.round(m)); await pg.evaluate(([m, b]) => ADWAM.snap(m, 0, b), [m, bare]);
        const f = `${ROOT}/still/${k}-${n}`; await pg.screenshot({ path: f + '.png' });
        execFileSync('python3', ['-c', `from PIL import Image;Image.open('${f}.png').convert('RGB').save('${f}.webp',quality=82,method=6)`]); fs.unlinkSync(f + '.png');
      }
    })));
  }
  await br.close(); srv.close();
})().catch((e) => { console.error(e); process.exit(1); });

// The lock on /promo, with a throwaway key and page: node --test tools/promo_page/lock.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { createCipheriv, randomBytes } from 'node:crypto'
import { mkdirSync, mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { GET, POST } from '../../site3d/api/promo.mjs'

const dir = mkdtempSync(join(tmpdir(), 'promo-')), key = randomBytes(32), PASS = 'correct horse battery'
mkdirSync(join(dir, 'promo-locked')); process.chdir(dir)
for (const [n, t] of [['index.html', 'SECRET PAGE'], ['a-1.webp', 'SECRET PICTURE']]) {
  const nonce = randomBytes(12), c = createCipheriv('aes-256-gcm', key, nonce).setAAD(Buffer.from(n)), b = Buffer.concat([c.update(t), c.final()])
  writeFileSync(join(dir, 'promo-locked', n + '.enc'), Buffer.concat([nonce, c.getAuthTag(), b]))
}
const U = 'https://x.test/promo'
const env = (p = PASS, k = key.toString('hex')) => { process.env.PROMO_PASSWORD = p; process.env.PROMO_KEY = k }
const get = (cookie, path = '') => GET(new Request(U + path, { headers: cookie ? { cookie } : {} }))
const post = password => POST(new Request(U, { method: 'POST', body: new URLSearchParams({ password }) }))
const login = async () => (await post(PASS)).headers.get('set-cookie').split(';')[0]

test('no password, no content', async () => {
  env(); const r = await get(), t = await r.text()
  assert.match(t, /type="password"/); assert.doesNotMatch(t, /SECRET/)
  for (const p of ['/large/a-1.webp', '?file=a-1.webp', '?file=index.html']) assert.equal((await get('', p)).status, 401)
})
test('a wrong or missing password is refused', async () => {
  env(); for (const p of ['', 'wrong', PASS + ' ', PASS.toUpperCase()]) { const r = await post(p); assert.equal(r.status, 401); assert.equal(r.headers.get('set-cookie'), null) }
  assert.equal((await POST(new Request(U, { method: 'POST', body: 'x' }))).status, 401)
})
test('the right password opens the page and its pictures', async () => {
  env(); const r = await post(PASS); assert.equal(r.status, 303)
  for (const f of ['HttpOnly', 'Secure', 'SameSite=Lax', 'Path=/promo']) assert.ok(r.headers.get('set-cookie').includes(f))
  const c = await login(), p = await get(c); assert.equal(await p.text(), 'SECRET PAGE'); assert.match(p.headers.get('cache-control'), /no-store/)
  for (const u of ['/large/a-1.webp', '?file=a-1.webp']) assert.equal(await (await get(c, u)).text(), 'SECRET PICTURE')
  for (const u of ['?file=../vercel.json', '?file=index.html', '?file=no-1.webp']) assert.equal((await get(c, u)).status, 404)
})
test('a forged, changed or expired session is refused', async () => {
  env(); const c = await login(), [until, sig] = c.slice(6).split('.')
  for (const bad of [`promo=${Number(until) + 1}.${sig}`, `promo=${until}.${'0'.repeat(64)}`, `promo=1.${sig}`]) assert.match(await (await get(bad)).text(), /type="password"/)
  const now = Date.now; Date.now = () => now() + 31 * 864e5; assert.match(await (await get(c)).text(), /type="password"/); Date.now = now
})
test('a new password signs everyone out', async () => { env(); const c = await login(); env('another long password'); assert.match(await (await get(c)).text(), /type="password"/) })
test('closed until it is set up, and with a short password', async () => {
  for (const a of [['', key.toString('hex')], ['short', key.toString('hex')], [PASS, ''], [PASS, 'zz']]) { env(...a); assert.equal((await get()).status, 503); assert.equal((await post(a[0])).status, 503) }
})

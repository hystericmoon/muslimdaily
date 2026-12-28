// The Google sign-in on /promo, with a throwaway key and page and a stand-in for Google: node --test tools/promo_page/lock.test.mjs
import test from 'node:test'
import assert from 'node:assert/strict'
import { createCipheriv, createHash, randomBytes } from 'node:crypto'
import { copyFileSync, mkdirSync, mkdtempSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'

const dir = mkdtempSync(join(tmpdir(), 'promo-')), key = randomBytes(32), ME = 'me@example.com', CLIENT = '1-a.apps.googleusercontent.com', U = 'https://adwam.hahostudio.id/promo'
// Laid out as on Vercel: the function runs from the folder above site3d.
for (const d of ['api', 'promo-locked']) mkdirSync(join(dir, 'site3d', d), { recursive: true })
copyFileSync(fileURLToPath(new URL('../../site3d/api/promo.mjs', import.meta.url)), join(dir, 'site3d/api/promo.mjs')); process.chdir(dir)
const api = await import(pathToFileURL(join(dir, 'site3d/api/promo.mjs'))); console.error = () => {}
for (const [n, t] of [['index.html', 'SECRET PAGE'], ['a-1.webp', 'SECRET PICTURE']]) {
  const nonce = randomBytes(12), c = createCipheriv('aes-256-gcm', key, nonce).setAAD(Buffer.from(n)), b = Buffer.concat([c.update(t), c.final()])
  writeFileSync(join(dir, 'site3d/promo-locked', n + '.enc'), Buffer.concat([nonce, c.getAuthTag(), b]))
}
const env = (o = {}) => Object.assign(process.env, { GOOGLE_CLIENT_ID: CLIENT, GOOGLE_CLIENT_SECRET: 'secret', PROMO_EMAILS: `${ME}, Other@Example.com`, PROMO_KEY: key.toString('hex') }, o)
const get = (cookie, path = '') => api.GET(new Request(U + path, { headers: cookie ? { cookie } : {} }))
const cookieOf = (r, name) => r.headers.getSetCookie().find(c => c.startsWith(name + '='))?.split(';')[0]
const isGate = async r => { const t = await r.text(); assert.match(t, /Continue with Google/); assert.doesNotMatch(t, /SECRET/); return t }

// Signs in as `claims`; Google's answer is made here. `use` changes the way back from Google.
async function signIn(claims = {}, use = {}) {
  const start = await get('', '/login'), to = new URL(start.headers.get('location')), trying = cookieOf(start, 'promo_try')
  let asked
  globalThis.fetch = async (url, o) => {
    asked = { url, ...Object.fromEntries(o.body) }
    if (use.refused) return Response.json({ error: 'invalid_client' }, { status: 401 })
    const body = { iss: 'https://accounts.google.com', aud: CLIENT, exp: Date.now() / 1000 + 3600, nonce: to.searchParams.get('nonce'), email: ME, email_verified: true, ...claims }
    return Response.json({ id_token: `x.${Buffer.from(JSON.stringify(body)).toString('base64url')}.x` })
  }
  const back = new URLSearchParams(use.query ?? { code: 'abc', state: to.searchParams.get('state') })
  return { to, asked: () => asked, r: await get(use.cookie ?? trying, '/callback?' + back) }
}

test('signed out: no content', async () => {
  env(); await isGate(await get())
  for (const p of ['/large/a-1.webp', '?file=a-1.webp', '?file=index.html']) assert.equal((await get('', p)).status, 401)
})
test('an account on the list gets the page and its pictures', async () => {
  env(); const { to, asked, r } = await signIn({ email: 'ME@Example.com' })
  assert.equal(to.origin, 'https://accounts.google.com'); assert.equal(to.searchParams.get('scope'), 'openid email'); assert.equal(to.searchParams.get('redirect_uri'), U + '/callback')
  assert.equal(asked().url, 'https://oauth2.googleapis.com/token')
  assert.equal(createHash('sha256').update(asked().code_verifier).digest('base64url'), to.searchParams.get('code_challenge'))
  assert.equal(r.status, 303); assert.equal(r.headers.get('location'), '/promo')
  for (const c of r.headers.getSetCookie()) for (const f of ['HttpOnly', 'Secure', 'SameSite=Lax', 'Path=/promo']) assert.ok(c.includes(f))
  const c = cookieOf(r, 'promo'), p = await get(c); assert.equal(await p.text(), 'SECRET PAGE'); assert.match(p.headers.get('cache-control'), /no-store/)
  for (const u of ['/large/a-1.webp', '?file=a-1.webp']) assert.equal(await (await get(c, u)).text(), 'SECRET PICTURE')
  for (const u of ['?file=../vercel.json', '?file=index.html', '?file=no-1.webp']) assert.equal((await get(c, u)).status, 404)
})
test('the rewritten address works too', async () => { env(); assert.equal((await get('', '?step=login')).status, 303); assert.equal((await get('', '?step=callback')).status, 400) })
test('an account off the list, or not verified, is refused', async () => {
  env(); for (const c of [{ email: 'x@example.com' }, { email: undefined }, { email_verified: false }, { email_verified: undefined }]) {
    const { r } = await signIn(c); assert.equal(r.status, 403); assert.equal(cookieOf(r, 'promo'), undefined); assert.match(await isGate(r), /not on the list/)
  }
  assert.doesNotMatch(await (await signIn({ email: '<img src=x>@x' })).r.text(), /<img/)
})
test("a token that is not this sign-in's is refused", async () => {
  env(); for (const c of [{ aud: 'other' }, { iss: 'https://evil.test' }, { nonce: 'old' }, { exp: 1 }, { exp: undefined }]) assert.equal((await signIn(c)).r.status, 502)
  assert.equal((await signIn({}, { refused: true })).r.status, 502)
})
test('a way back without its own start is refused before Google is asked', async () => {
  env(); for (const use of [{ cookie: 'x=1' }, { cookie: `promo_try=${'0'.repeat(64)}` }, { query: { code: 'abc' } }, { query: { code: 'abc', state: 'no' } }]) {
    const { r, asked } = await signIn({}, use); assert.equal(r.status, 400); assert.equal(asked(), undefined); await isGate(r)
  }
})
test('cancelling at Google says so', async () => {
  env(); const start = await get('', '/login'), state = new URL(start.headers.get('location')).searchParams.get('state')
  assert.match(await isGate(await get(cookieOf(start, 'promo_try'), `/callback?error=access_denied&state=${state}`)), /cancelled/)
})
test('a forged, changed or expired session is refused', async () => {
  env(); const c = cookieOf((await signIn()).r, 'promo'), [until, mail, sig] = c.slice(6).split('.'), other = Buffer.from('other@example.com').toString('base64url')
  for (const bad of [`${Number(until) + 1}.${mail}.${sig}`, `${until}.${other}.${sig}`, `${until}.${mail}.${'0'.repeat(64)}`, `1.${mail}.${sig}`]) await isGate(await get('promo=' + bad))
  const now = Date.now; Date.now = () => now() + 31 * 864e5; await isGate(await get(c)); Date.now = now
})
test('off the list means out, and so does signing out', async () => {
  env(); const c = cookieOf((await signIn()).r, 'promo'); env({ PROMO_EMAILS: 'other@example.com' }); await isGate(await get(c))
  env(); assert.match((await get(c, '/logout')).headers.get('set-cookie'), /^promo=; .*Max-Age=0/)
})
test('closed until every setting is there', async () => {
  for (const n of ['GOOGLE_CLIENT_ID', 'GOOGLE_CLIENT_SECRET', 'PROMO_EMAILS', 'PROMO_KEY']) for (const p of ['', '/login', '/callback', '?file=a-1.webp']) { env({ [n]: '' }); assert.equal((await get('', p)).status, 503) }
})
test('it names the setting that is wrong, never its value', async () => {
  const says = async o => { env(o); return (await (await get()).text()).match(/<li>.*?<\/li>/g).join() }
  assert.equal(await says({ PROMO_KEY: '' }), '<li>PROMO_KEY is missing</li>')
  for (const [n, v] of [['PROMO_KEY', 'hunter2'], ['PROMO_EMAILS', 'hunter2'], ['GOOGLE_CLIENT_ID', 'hunter2']]) { const t = await says({ [n]: v }); assert.match(t, new RegExp(`^<li>${n} (is not|has no|does not)`)); assert.doesNotMatch(t, /hunter2/) }
})
test('quotes, spaces and NAME= around a pasted value are fine', async () => {
  env({ PROMO_KEY: ` PROMO_KEY="${key.toString('hex').toUpperCase()}"\n`, PROMO_EMAILS: `"${ME}"`, GOOGLE_CLIENT_ID: `GOOGLE_CLIENT_ID=${CLIENT} ` })
  assert.equal(await (await get(cookieOf((await signIn()).r, 'promo'))).text(), 'SECRET PAGE')
})

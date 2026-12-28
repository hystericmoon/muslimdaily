// The promo downloads page at /promo, for the Google accounts on a list. Its files are in ../promo-locked, encrypted by
// tools/promo_page/lock.mjs, because this repository is public. Set in Vercel, never here: GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET,
// PROMO_EMAILS (who may enter) and PROMO_KEY (from lock.mjs). Setup: tools/promo_page/README.md.
import { createDecipheriv, createHash, createHmac, randomBytes, timingSafeEqual } from 'node:crypto'
import { readFile } from 'node:fs/promises'

const DAYS = 30, BACK = 'https://adwam.hahostudio.id/promo/callback'
const PRIVATE = { 'Cache-Control': 'private, no-store', 'X-Robots-Tag': 'noindex, nofollow' }
const mac = (key, text) => createHmac('sha256', key).update(text).digest()
const hex = (key, text) => mac(key, text).toString('hex')
function setup() {   // forgiving about how a value was pasted: quotes, spaces and NAME= in front are dropped
  const get = n => (process.env[n] || '').trim().replace(new RegExp(`^${n}\\s*=\\s*`), '').replace(/^["']|["']$/g, '').trim()
  const key = get('PROMO_KEY').toLowerCase(), id = get('GOOGLE_CLIENT_ID'), secret = get('GOOGLE_CLIENT_SECRET')
  const emails = get('PROMO_EMAILS').toLowerCase().split(/[\s,;]+/).filter(e => /^[^@]+@[^@]+$/.test(e))
  const wrong = Object.entries({
    GOOGLE_CLIENT_ID: [id, /^[\w.-]+\.apps\.googleusercontent\.com$/.test(id), 'does not end in .apps.googleusercontent.com'],
    GOOGLE_CLIENT_SECRET: [secret, true],
    PROMO_EMAILS: [get('PROMO_EMAILS'), emails.length, 'has no email address in it'],
    PROMO_KEY: [key, /^[0-9a-f]{64}$/.test(key), 'is not the 64 characters from PROMO_KEY.txt'],
  }).filter(([, [value, ok]]) => !value || !ok).map(([n, [value, , why]]) => `${n} ${value ? why : 'is missing'}`)
  return { id, secret, emails, wrong, key: Buffer.from(key, 'hex') }
}
const same = (s, a, b) => timingSafeEqual(mac(s.key, a), mac(s.key, b))   // equal lengths, so the time tells nothing
const cookie = (request, name) => (request.headers.get('cookie') || '').split(/;\s*/).find(c => c.startsWith(name + '='))?.slice(name.length + 1) || ''
const keep = (name, value, seconds) => `${name}=${value}; Path=/promo; Max-Age=${seconds}; HttpOnly; Secure; SameSite=Lax`

// Session: until.email.signature. The list is checked on every request: an account taken off it is out from the next deployment.
const session = (s, until, email) => `${until}.${Buffer.from(email).toString('base64url')}.${hex(s.key, `session:${until}:${email}`)}`
function signedIn(request, s) {
  const m = cookie(request, 'promo').match(/^(\d{1,15})\.([\w-]{1,400})\.[0-9a-f]{64}$/); if (!m || Number(m[1]) <= Date.now()) return false
  const email = Buffer.from(m[2], 'base64url').toString()
  return s.emails.includes(email) && same(s, m[0], session(s, m[1], email))
}
async function open(name, s) {
  const b = await readFile(new URL(`../promo-locked/${name}.enc`, import.meta.url))   // not from the working folder: Vercel starts one level up
  const d = createDecipheriv('aes-256-gcm', s.key, b.subarray(0, 12)).setAAD(Buffer.from(name)).setAuthTag(b.subarray(12, 28))
  return Buffer.concat([d.update(b.subarray(28)), d.final()])
}
const html = (body, status = 200, headers = {}) => new Response(body, { status, headers: { 'Content-Type': 'text/html; charset=utf-8', ...PRIVATE, ...headers } })
function go(to, ...cookies) {
  const h = new Headers({ ...PRIVATE, Location: to }); for (const c of cookies) h.append('Set-Cookie', c)
  return new Response(null, { status: 303, headers: h })
}

const page = (title, body) => `<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="robots" content="noindex,nofollow">
<title>${title}</title><link rel="icon" href="/mark.svg">
<style>
@font-face{font-family:"Plus Jakarta Sans";src:url(/fonts/plus-jakarta-sans.woff2) format("woff2");font-weight:200 800;font-display:swap}
:root{color-scheme:light dark;--bg:light-dark(#d3e6e4,#143331);--ink:light-dark(#12211f,#eaf3f1);--btn:light-dark(#175e5b,#8fd3cd);--bad:light-dark(#8f2414,#ffb09c)}
*{box-sizing:border-box;min-width:0}body{margin:0;min-height:100svh;display:grid;align-content:center;justify-content:center;grid-template-columns:minmax(0,400px);padding:32px 20px;background:var(--bg);color:var(--ink);font:16px/1.5 "Plus Jakarta Sans",system-ui,sans-serif}
.home{display:inline-flex;align-items:center;min-height:44px;margin-bottom:12px;color:inherit;font-weight:600;text-underline-offset:5px}
h1{margin:0 0 24px;font-size:clamp(32px,8vw,44px);line-height:1.05;letter-spacing:-.03em}p{margin:0}
a{color:inherit}p+p,:is(p,div)+.google{margin-top:16px}.who,li{overflow-wrap:anywhere;font-weight:700}ul{margin:12px 0 0;padding-left:20px}
.google{display:inline-flex;align-items:center;justify-content:center;gap:12px;width:100%;min-height:48px;padding:8px 20px;border:1px solid light-dark(#747775,#8e918f);border-radius:24px;background:light-dark(#fff,#131314);color:light-dark(#1f1f1f,#e3e3e3);font-weight:600;text-decoration:none}
.google svg{width:20px;height:20px;flex:none}.google:hover{text-decoration:underline}:focus-visible{outline:3px solid var(--btn);outline-offset:3px}.bad{color:var(--bad);font-weight:600}
</style></head><body><main><a class="home" href="/">Adwam website</a><h1>Promo downloads</h1>${body}</main></body></html>`

const G = '<svg viewBox="0 0 48 48" aria-hidden="true"><path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"/><path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"/><path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"/><path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"/></svg>'
const safe = t => t.replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`)
const gate = (problem = '', status = 200) => html(page(problem ? 'Not signed in, Adwam promo downloads' : 'Adwam promo downloads',
  `${problem ? `<div role="alert">${problem}</div>` : '<p>For invited Google accounts.</p>'}<a class="google" href="/promo/login">${G}Continue with Google</a>`), status, problem ? { 'Set-Cookie': keep('promo_try', '', 0) } : {})
const failed = (text, status = 400) => gate(`<p class="bad">${text}</p>`, status)
// Says which setting is wrong, never its value; the names are public in this repo.
const notReady = s => html(page('Adwam promo downloads', `<p>This page is not set up yet. Fix this in Vercel for Production, then redeploy:</p><ul>${s.wrong.map(w => `<li>${w}</li>`).join('')}</ul>`), 503)

function login(s) {   // one random value in a cookie; the state, nonce and PKCE verifier are made from it
  const r = randomBytes(32).toString('hex')
  const to = 'https://accounts.google.com/o/oauth2/v2/auth?' + new URLSearchParams({
    client_id: s.id, redirect_uri: BACK, response_type: 'code', scope: 'openid email', prompt: 'select_account',
    state: hex(s.key, 'state:' + r), nonce: hex(s.key, 'nonce:' + r), code_challenge_method: 'S256',
    code_challenge: createHash('sha256').update(hex(s.key, 'pkce:' + r)).digest('base64url'),
  })
  return go(to, keep('promo_try', r, 600))
}
async function callback(request, s, q) {
  const r = cookie(request, 'promo_try')
  if (!/^[0-9a-f]{64}$/.test(r) || !same(s, q.get('state') || '', hex(s.key, 'state:' + r))) return failed('That sign-in ran out of time. Try again.')
  if (q.get('error') === 'access_denied') return failed('The sign-in was cancelled. Try again.')
  let who
  try {
    const answer = await fetch('https://oauth2.googleapis.com/token', { method: 'POST', signal: AbortSignal.timeout(8000), body: new URLSearchParams({
      code: q.get('code') || '', client_id: s.id, client_secret: s.secret, redirect_uri: BACK, grant_type: 'authorization_code', code_verifier: hex(s.key, 'pkce:' + r) }) })
    const data = await answer.json(); if (!answer.ok) throw new Error(String(data.error))
    // Straight from Google over HTTPS, so its signature need not be checked (OpenID Connect Core 3.1.3.7); the rest must be.
    who = JSON.parse(Buffer.from(data.id_token.split('.')[1], 'base64url'))
    if (!['https://accounts.google.com', 'accounts.google.com'].includes(who.iss) || who.aud !== s.id || !(who.exp * 1000 > Date.now()) || who.nonce !== hex(s.key, 'nonce:' + r)) throw new Error('unexpected token')
  } catch (e) { console.error('promo sign-in:', e.message); return failed('Google could not finish the sign-in. Try again in a minute.', 502) }
  const email = String(who.email || '').toLowerCase()
  if (who.email_verified !== true || !s.emails.includes(email)) return gate(`<p class="who">${safe(email)}</p><p class="bad">This account is not on the list.</p><p>Choose another account, or ask for access at <a href="mailto:mail@hahostudio.id">mail@hahostudio.id</a>.</p>`, 403)
  return go('/promo', keep('promo', session(s, Date.now() + DAYS * 864e5, email), DAYS * 86400), keep('promo_try', '', 0))
}

export async function GET(request) {
  const s = setup(); if (s.wrong.length) return notReady(s)
  const url = new URL(request.url, BACK), q = url.searchParams, step = q.get('step') || url.pathname.match(/^\/promo\/(login|callback|logout)$/)?.[1]
  if (step === 'login') return login(s)
  if (step === 'callback') return callback(request, s, q)
  if (step === 'logout') return go('/promo', keep('promo', '', 0))
  const file = q.get('file') || url.pathname.match(/^\/promo\/large\/(.+)$/)?.[1]
  if (!signedIn(request, s)) return file ? new Response('Sign in first', { status: 401, headers: PRIVATE }) : gate()
  if (!file) return html(await open('index.html', s))
  if (!/^[a-z0-9-]+\.webp$/.test(file)) return new Response('Not found', { status: 404, headers: PRIVATE })
  try { return new Response(await open(file, s), { headers: { ...PRIVATE, 'Content-Type': 'image/webp', 'Cache-Control': 'private, max-age=86400' } }) }
  catch (e) { if (e.code !== 'ENOENT') throw e; return new Response('Not found', { status: 404, headers: PRIVATE }) }
}
